package com.pranav.erdb.service;

import com.pranav.erdb.connection.ColumnInfo;
import com.pranav.erdb.connection.ConnectionDetails;
import com.pranav.erdb.connection.SchemaReadException;
import com.pranav.erdb.connection.SchemaReaderFactory;
import com.pranav.erdb.connection.TableInfo;
import com.pranav.erdb.dto.auth.ValidationResponse;
import com.pranav.erdb.dto.sync.DatabaseSyncDTO;
import com.pranav.erdb.dto.sync.SaveSyncSchemasDTO;
import com.pranav.erdb.dto.sync.SchemaDTO;
import com.pranav.erdb.entity.Database;
import com.pranav.erdb.entity.DatabaseSync;
import com.pranav.erdb.entity.DbEntity;
import com.pranav.erdb.entity.DbEntityColumn;
import com.pranav.erdb.entity.enums.EntityOrigin;
import com.pranav.erdb.entity.enums.SyncStatus;
import com.pranav.erdb.errors.ConflictException;
import com.pranav.erdb.errors.RemoteDatabaseException;
import com.pranav.erdb.errors.ValidationException;
import com.pranav.erdb.model.UserContext;
import com.pranav.erdb.repositories.DatabaseConnectionRepository;
import com.pranav.erdb.repositories.DatabaseRepository;
import com.pranav.erdb.repositories.DatabaseSyncRepository;
import com.pranav.erdb.repositories.DbEntityColumnRepository;
import com.pranav.erdb.repositories.DbEntityRepository;
import com.pranav.erdb.sync.SyncPlan;
import com.pranav.erdb.sync.SyncPlanner;
import com.pranav.erdb.utils.GeneralUtils;
import com.pranav.erdb.validator.DataValidatorFactory;
import com.pranav.erdb.validator.Validator;
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Timestamp;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Brings entities in from a database's chosen schemas, on request. See {@link SyncPlanner} for the rules.
 */
@Slf4j
@Service
public class DatabaseSyncService {

    /** A run still marked running after this long is treated as abandoned */
    static final Duration STALE_AFTER = Duration.ofMinutes(15);
    private static final int MAX_MESSAGE_LENGTH = 500;

    @Autowired
    private DatabaseRepository databaseRepository;
    @Autowired
    private DatabaseConnectionRepository databaseConnectionRepository;
    @Autowired
    private DatabaseSyncRepository databaseSyncRepository;
    @Autowired
    private DbEntityRepository dbEntityRepository;
    @Autowired
    private DbEntityColumnRepository dbEntityColumnRepository;
    @Autowired
    private OrganizationAccessService organizationAccessService;
    @Autowired
    private DataValidatorFactory dataValidatorFactory;
    @Autowired
    private DatabaseConnectionService databaseConnectionService;
    @Autowired
    private SchemaReaderFactory schemaReaderFactory;
    @Autowired
    private TransactionTemplate transactionTemplate;

    /**
     * The database's schemas, read live, for choosing which to sync.
     */
    public List<SchemaDTO> getSchemas(String organizationId, String databaseId, UserContext userContext) {
        Database database = getDatabase(organizationId, databaseId, userContext);
        ConnectionDetails details = databaseConnectionService.getUsableDetails(databaseId);
        try {
            return schemaReaderFactory.getReader(database.getType()).listSchemas(details).stream()
                    .map(schema -> new SchemaDTO(schema.name(), schema.tableCount()))
                    .toList();
        } catch (SchemaReadException e) {
            throw new RemoteDatabaseException(e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public DatabaseSyncDTO getSync(String organizationId, String databaseId, UserContext userContext) {
        getDatabase(organizationId, databaseId, userContext);
        return toDTO(databaseSyncRepository.findById(databaseId).orElse(null));
    }

    @Transactional
    public DatabaseSyncDTO saveSchemas(String organizationId, String databaseId, SaveSyncSchemasDTO saveSyncSchemasDTO,
                                       UserContext userContext) throws ValidationException {
        Database database = getDatabase(organizationId, databaseId, userContext);
        Validator<SaveSyncSchemasDTO> validator = dataValidatorFactory.getDataValidator(SaveSyncSchemasDTO.class);
        ValidationResponse validationResponse = validator.validate(saveSyncSchemasDTO);
        if (!GeneralUtils.isEmpty(validationResponse.getMessages())) {
            throw new ValidationException("Validation Error while saving sync schemas", validationResponse);
        }

        DatabaseSync sync = databaseSyncRepository.findById(databaseId)
                .orElseGet(() -> DatabaseSync.builder().database(database).build());
        sync.getSchemas().clear();
        sync.getSchemas().addAll(new LinkedHashSet<>(saveSyncSchemasDTO.getSchemas()));
        return toDTO(databaseSyncRepository.saveAndFlush(sync));
    }

    /**
     * Reads the chosen schemas and updates the entities to match. A failure to read the database
     * is recorded as a failed run, not an error response; nothing changes in that case.
     * <p>
     * Not transactional: reading can take a while and shouldn't hold a connection to erDB's
     * database; the changes are then applied in one transaction.
     *
     * @throws ConflictException if a sync of this database is already running
     */
    public DatabaseSyncDTO sync(String organizationId, String databaseId, UserContext userContext)
            throws ValidationException {
        Database database = getDatabase(organizationId, databaseId, userContext);
        List<String> schemas = databaseSyncRepository.findSchemas(databaseId);
        if (schemas.isEmpty()) {
            throw new ValidationException("Validation Error while syncing", ValidationResponse.builder()
                    .messages(List.of(ValidationResponse.ValidationMessage.builder()
                            .key("schemas")
                            .message("Choose at least one schema to sync")
                            .build()))
                    .build());
        }
        if (!databaseConnectionRepository.existsById(databaseId)) {
            throw new EntityNotFoundException("Connection not set up");
        }

        Timestamp startedAt = now();
        Timestamp staleBefore = new Timestamp(startedAt.getTime() - STALE_AFTER.toMillis());
        if (databaseSyncRepository.claim(databaseId, SyncStatus.RUNNING, startedAt, staleBefore) == 0) {
            throw new ConflictException("A sync of this database is already running");
        }

        try {
            ConnectionDetails details = databaseConnectionService.getUsableDetails(databaseId);
            List<TableInfo> tables = schemaReaderFactory.getReader(database.getType()).readTables(details, schemas);
            transactionTemplate.executeWithoutResult(status -> apply(databaseId, startedAt, schemas, tables));
        } catch (SchemaReadException | RemoteDatabaseException e) {
            recordFailure(databaseId, startedAt, e.getMessage());
        } catch (RuntimeException e) {
            log.error("Sync of database {} failed", databaseId, e);
            recordFailure(databaseId, startedAt, "Something went wrong while saving the sync");
            throw e;
        }
        return transactionTemplate.execute(status -> toDTO(databaseSyncRepository.findById(databaseId).orElse(null)));
    }

    private void apply(String databaseId, Timestamp startedAt, List<String> schemas, List<TableInfo> tables) {
        DatabaseSync sync = databaseSyncRepository.findForUpdate(databaseId)
                .orElseThrow(() -> new EntityNotFoundException("Database not found"));
        if (sync.getStatus() != SyncStatus.RUNNING || !startedAt.equals(sync.getStartedAt())) {
            throw new ConflictException("A newer sync of this database took over");
        }

        List<DbEntity> entities = dbEntityRepository.findAllByDatabase_Id(databaseId);
        Map<String, List<DbEntityColumn>> columnsByEntityId = dbEntityColumnRepository
                .findAllByEntity_Database_Id(databaseId).stream()
                .collect(Collectors.groupingBy(column -> column.getEntity().getId()));
        SyncPlan plan = SyncPlanner.plan(schemas, entities, columnsByEntityId, tables);
        Timestamp now = now();

        for (TableInfo table : plan.added()) {
            DbEntity entity = dbEntityRepository.save(DbEntity.builder()
                    .database(sync.getDatabase())
                    .schemaName(table.schemaName())
                    .name(table.name())
                    .origin(EntityOrigin.EXISTING)
                    .build());
            dbEntityColumnRepository.saveAll(table.columns().stream()
                    .map(column -> toColumn(entity, column))
                    .toList());
        }
        for (SyncPlan.EntityRefresh refresh : plan.refreshed()) {
            refresh.entity().setOrigin(EntityOrigin.EXISTING);
            refresh.entity().setMissingSince(null);
            refreshColumns(refresh.entity(), columnsByEntityId.getOrDefault(refresh.entity().getId(), List.of()),
                    refresh.table().columns());
        }
        for (DbEntity entity : plan.newlyMissing()) {
            entity.setMissingSince(now);
        }

        sync.setStatus(SyncStatus.SUCCEEDED);
        sync.setFinishedAt(now);
        sync.setMessage(null);
        sync.setAddedCount(plan.added().size());
        sync.setUpdatedCount(plan.refreshed().size());
        sync.setMissingCount(plan.missingCount());
        sync.setConflicts(plan.conflicts());
    }

    /**
     * Updates columns in place by name rather than replacing them all: inserts are flushed before
     * deletes, so re-adding a name in the same transaction would break the (entity, name) unique key.
     */
    private void refreshColumns(DbEntity entity, List<DbEntityColumn> current, List<ColumnInfo> tableColumns) {
        Map<String, DbEntityColumn> currentByName = current.stream()
                .collect(Collectors.toMap(DbEntityColumn::getName, Function.identity()));
        List<DbEntityColumn> added = new ArrayList<>();
        for (ColumnInfo tableColumn : tableColumns) {
            DbEntityColumn column = currentByName.remove(tableColumn.name());
            if (column == null) {
                added.add(toColumn(entity, tableColumn));
            } else {
                column.setDataType(tableColumn.dataType());
                column.setNullable(tableColumn.nullable());
                column.setPrimaryKey(tableColumn.primaryKey());
                column.setPosition(tableColumn.position());
            }
        }
        dbEntityColumnRepository.deleteAll(currentByName.values());
        dbEntityColumnRepository.saveAll(added);
    }

    private void recordFailure(String databaseId, Timestamp startedAt, String message) {
        String truncated = message == null || message.length() <= MAX_MESSAGE_LENGTH
                ? message : message.substring(0, MAX_MESSAGE_LENGTH);
        databaseSyncRepository.recordFailure(databaseId, SyncStatus.FAILED, startedAt, now(), truncated);
    }

    private Database getDatabase(String organizationId, String databaseId, UserContext userContext) {
        organizationAccessService.getOrganizationForMember(organizationId, userContext);
        return databaseRepository.findByIdAndOrganization_Id(databaseId, organizationId)
                .orElseThrow(() -> new EntityNotFoundException("Database not found"));
    }

    private static DbEntityColumn toColumn(DbEntity entity, ColumnInfo column) {
        return DbEntityColumn.builder()
                .entity(entity)
                .name(column.name())
                .dataType(column.dataType())
                .nullable(column.nullable())
                .primaryKey(column.primaryKey())
                .position(column.position())
                .build();
    }

    private static Timestamp now() {
        return new Timestamp(System.currentTimeMillis());
    }

    private static DatabaseSyncDTO toDTO(DatabaseSync sync) {
        if (sync == null) {
            return DatabaseSyncDTO.builder().schemas(List.of()).conflicts(List.of()).build();
        }
        DatabaseSyncDTO.LastRun lastRun = sync.getStatus() == null ? null : DatabaseSyncDTO.LastRun.builder()
                .status(sync.getStatus())
                .startedAt(sync.getStartedAt())
                .finishedAt(sync.getFinishedAt())
                .message(sync.getMessage())
                .added(sync.getAddedCount())
                .updated(sync.getUpdatedCount())
                .missing(sync.getMissingCount())
                .build();
        return DatabaseSyncDTO.builder()
                .schemas(List.copyOf(sync.getSchemas()))
                .lastRun(lastRun)
                .conflicts(sync.getConflicts() == null ? List.of() : sync.getConflicts())
                .build();
    }
}
