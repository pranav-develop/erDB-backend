package com.pranav.erdb.service;

import com.pranav.erdb.connection.ColumnInfo;
import com.pranav.erdb.connection.ConnectionDetails;
import com.pranav.erdb.connection.SchemaInfo;
import com.pranav.erdb.connection.SchemaReadException;
import com.pranav.erdb.connection.SchemaReader;
import com.pranav.erdb.connection.SchemaReaderFactory;
import com.pranav.erdb.connection.TableInfo;
import com.pranav.erdb.dto.sync.DatabaseSyncDTO;
import com.pranav.erdb.dto.sync.SaveSyncSchemasDTO;
import com.pranav.erdb.entity.Database;
import com.pranav.erdb.entity.DatabaseSync;
import com.pranav.erdb.entity.DbEntity;
import com.pranav.erdb.entity.DbEntityColumn;
import com.pranav.erdb.entity.enums.DatabaseType;
import com.pranav.erdb.entity.enums.EntityOrigin;
import com.pranav.erdb.entity.enums.SslMode;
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
import com.pranav.erdb.sync.SyncConflict;
import com.pranav.erdb.validator.DataValidatorFactory;
import com.pranav.erdb.validator.sync.SaveSyncSchemasDataValidator;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DatabaseSyncServiceTest {

    private static final String ORG_ID = "org-1";
    private static final String DB_ID = "db-1";
    private final UserContext userContext = UserContext.builder().userId("user-1").build();
    private final Database database = Database.builder().id(DB_ID).type(DatabaseType.POSTGRES).build();
    private final ConnectionDetails details =
            new ConnectionDetails("db.example.com", 5432, "app", "reader", "pw", SslMode.REQUIRE);

    @Mock
    private DatabaseRepository databaseRepository;
    @Mock
    private DatabaseConnectionRepository databaseConnectionRepository;
    @Mock
    private DatabaseSyncRepository databaseSyncRepository;
    @Mock
    private DbEntityRepository dbEntityRepository;
    @Mock
    private DbEntityColumnRepository dbEntityColumnRepository;
    @Mock
    private OrganizationAccessService organizationAccessService;
    @Mock
    private DataValidatorFactory dataValidatorFactory;
    @Mock
    private DatabaseConnectionService databaseConnectionService;
    @Mock
    private SchemaReaderFactory schemaReaderFactory;
    @Mock
    private SchemaReader schemaReader;
    @Spy
    private TransactionTemplate transactionTemplate = new TransactionTemplate(mock(PlatformTransactionManager.class));

    @InjectMocks
    private DatabaseSyncService service;

    /** The sync row as the claim leaves it */
    private DatabaseSync runningSync;

    @BeforeEach
    void givenMemberDatabaseAndConnection() {
        lenient().when(databaseRepository.findByIdAndOrganization_Id(DB_ID, ORG_ID)).thenReturn(Optional.of(database));
        lenient().when(dataValidatorFactory.getDataValidator(SaveSyncSchemasDTO.class))
                .thenReturn(new SaveSyncSchemasDataValidator());
        lenient().when(schemaReaderFactory.getReader(DatabaseType.POSTGRES)).thenReturn(schemaReader);
        lenient().when(databaseConnectionService.getUsableDetails(DB_ID)).thenReturn(details);
        lenient().when(databaseConnectionRepository.existsById(DB_ID)).thenReturn(true);
        lenient().when(databaseSyncRepository.findSchemas(DB_ID)).thenReturn(List.of("public"));

        runningSync = DatabaseSync.builder().databaseId(DB_ID).database(database)
                .schemas(new ArrayList<>(List.of("public"))).build();
        lenient().when(databaseSyncRepository.claim(eq(DB_ID), eq(SyncStatus.RUNNING), any(), any()))
                .thenAnswer(invocation -> {
                    runningSync.setStatus(SyncStatus.RUNNING);
                    runningSync.setStartedAt(invocation.getArgument(2));
                    return 1;
                });
        lenient().when(databaseSyncRepository.findForUpdate(DB_ID)).thenAnswer(invocation -> Optional.of(runningSync));
        lenient().when(databaseSyncRepository.findById(DB_ID)).thenAnswer(invocation -> Optional.of(runningSync));
        lenient().when(dbEntityRepository.save(any())).thenAnswer(invocation -> {
            DbEntity entity = invocation.getArgument(0);
            entity.setId("new-" + entity.getName());
            return entity;
        });
    }

    private void givenTables(TableInfo... tables) throws SchemaReadException {
        when(schemaReader.readTables(eq(details), any())).thenReturn(List.of(tables));
    }

    private void givenEntities(List<DbEntity> entities, List<DbEntityColumn> columns) {
        when(dbEntityRepository.findAllByDatabase_Id(DB_ID)).thenReturn(entities);
        when(dbEntityColumnRepository.findAllByEntity_Database_Id(DB_ID)).thenReturn(columns);
    }

    private static DbEntityColumn column(DbEntity entity, String name, String type, int position) {
        return DbEntityColumn.builder().id(entity.getId() + "-" + name).entity(entity).name(name)
                .dataType(type).nullable(true).primaryKey(false).position(position).build();
    }

    @Test
    void sync_addsNewTablesWithTheirColumnsAndRecordsTheRun() throws Exception {
        givenEntities(List.of(), List.of());
        givenTables(new TableInfo("public", "orders", List.of(new ColumnInfo("id", "integer", false, true, 1))));

        DatabaseSyncDTO result = service.sync(ORG_ID, DB_ID, userContext);

        ArgumentCaptor<DbEntity> saved = ArgumentCaptor.forClass(DbEntity.class);
        verify(dbEntityRepository).save(saved.capture());
        assertEquals("orders", saved.getValue().getName());
        assertEquals(EntityOrigin.EXISTING, saved.getValue().getOrigin());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<DbEntityColumn>> columns = ArgumentCaptor.forClass(List.class);
        verify(dbEntityColumnRepository).saveAll(columns.capture());
        assertEquals("id", columns.getValue().get(0).getName());
        assertSame(saved.getValue(), columns.getValue().get(0).getEntity());

        assertEquals(SyncStatus.SUCCEEDED, result.getLastRun().getStatus());
        assertEquals(1, result.getLastRun().getAdded());
        assertEquals(0, result.getLastRun().getUpdated());
        assertEquals(0, result.getLastRun().getMissing());
        assertNotNull(result.getLastRun().getFinishedAt());
    }

    @Test
    void sync_updatesColumnsInPlaceByName() throws Exception {
        DbEntity orders = DbEntity.builder().id("e1").schemaName("public").name("orders")
                .origin(EntityOrigin.EXISTING).build();
        DbEntityColumn id = column(orders, "id", "integer", 1);
        DbEntityColumn dropped = column(orders, "note", "text", 2);
        givenEntities(List.of(orders), List.of(id, dropped));
        givenTables(new TableInfo("public", "orders", List.of(
                new ColumnInfo("id", "bigint", false, true, 1),
                new ColumnInfo("total", "numeric", true, false, 2))));

        DatabaseSyncDTO result = service.sync(ORG_ID, DB_ID, userContext);

        assertEquals("bigint", id.getDataType());
        assertTrue(id.isPrimaryKey());
        verify(dbEntityColumnRepository).deleteAll(argThat(deleted -> containsOnly(deleted, dropped)));
        verify(dbEntityColumnRepository).saveAll(argThat(added -> added instanceof List<?> list && list.size() == 1
                && ((DbEntityColumn) list.get(0)).getName().equals("total")));
        assertEquals(1, result.getLastRun().getUpdated());
    }

    @Test
    void sync_marksMissingTablesAndRecordsConflicts() throws Exception {
        DbEntity gone = DbEntity.builder().id("e1").schemaName("public").name("gone")
                .origin(EntityOrigin.EXISTING).build();
        DbEntity draft = DbEntity.builder().id("e2").schemaName("public").name("orders")
                .origin(EntityOrigin.CREATED).build();
        givenEntities(List.of(gone, draft), List.of(column(draft, "id", "int", 1)));
        givenTables(new TableInfo("public", "orders", List.of(new ColumnInfo("id", "integer", true, false, 1))));

        DatabaseSyncDTO result = service.sync(ORG_ID, DB_ID, userContext);

        assertNotNull(gone.getMissingSince());
        assertEquals(EntityOrigin.CREATED, draft.getOrigin());
        verify(dbEntityRepository, never()).save(any());
        assertEquals(1, result.getLastRun().getMissing());
        assertEquals(List.of("orders"), result.getConflicts().stream().map(SyncConflict::tableName).toList());
    }

    @Test
    void sync_readFailureIsRecordedAndChangesNothing() throws Exception {
        when(schemaReader.readTables(eq(details), any())).thenThrow(new SchemaReadException("Couldn't reach db"));

        service.sync(ORG_ID, DB_ID, userContext);

        verify(databaseSyncRepository).recordFailure(eq(DB_ID), eq(SyncStatus.FAILED), eq(runningSync.getStartedAt()),
                any(), eq("Couldn't reach db"));
        verify(dbEntityRepository, never()).findAllByDatabase_Id(any());
        verify(dbEntityRepository, never()).save(any());
    }

    @Test
    void sync_unusableSavedDetailsAreRecordedAsAFailedRun() throws Exception {
        when(databaseConnectionService.getUsableDetails(DB_ID))
                .thenThrow(new RemoteDatabaseException("localhost is a private or local address, which isn't allowed"));

        service.sync(ORG_ID, DB_ID, userContext);

        verify(databaseSyncRepository).recordFailure(eq(DB_ID), eq(SyncStatus.FAILED), any(), any(),
                eq("localhost is a private or local address, which isn't allowed"));
        verify(schemaReader, never()).readTables(any(), any());
    }

    @Test
    void sync_whileAnotherIsRunningIsAConflict() throws Exception {
        when(databaseSyncRepository.claim(eq(DB_ID), eq(SyncStatus.RUNNING), any(), any())).thenReturn(0);

        ConflictException e = assertThrows(ConflictException.class, () -> service.sync(ORG_ID, DB_ID, userContext));
        assertEquals("A sync of this database is already running", e.getMessage());
        verify(schemaReader, never()).readTables(any(), any());
    }

    @Test
    void sync_staleClaimThreshold() throws Exception {
        givenEntities(List.of(), List.of());
        givenTables();

        service.sync(ORG_ID, DB_ID, userContext);

        ArgumentCaptor<Timestamp> startedAt = ArgumentCaptor.forClass(Timestamp.class);
        ArgumentCaptor<Timestamp> staleBefore = ArgumentCaptor.forClass(Timestamp.class);
        verify(databaseSyncRepository).claim(eq(DB_ID), eq(SyncStatus.RUNNING), startedAt.capture(),
                staleBefore.capture());
        assertEquals(DatabaseSyncService.STALE_AFTER.toMillis(),
                startedAt.getValue().getTime() - staleBefore.getValue().getTime());
    }

    @Test
    void sync_supersededRunSavesNothing() throws Exception {
        givenTables();
        when(databaseSyncRepository.findForUpdate(DB_ID)).thenReturn(Optional.of(DatabaseSync.builder()
                .databaseId(DB_ID).status(SyncStatus.RUNNING).startedAt(new Timestamp(1)).build()));

        assertThrows(ConflictException.class, () -> service.sync(ORG_ID, DB_ID, userContext));
        verify(dbEntityRepository, never()).findAllByDatabase_Id(any());
    }

    @Test
    void sync_withoutChosenSchemasIsAValidationError() {
        when(databaseSyncRepository.findSchemas(DB_ID)).thenReturn(List.of());

        assertThrows(ValidationException.class, () -> service.sync(ORG_ID, DB_ID, userContext));
        verify(databaseSyncRepository, never()).claim(any(), any(), any(), any());
    }

    @Test
    void sync_databaseOfAnotherOrganizationIsNotFound() {
        when(databaseRepository.findByIdAndOrganization_Id(DB_ID, "other-org")).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> service.sync("other-org", DB_ID, userContext));
        verify(databaseSyncRepository, never()).claim(any(), any(), any(), any());
    }

    @Test
    void saveSchemas_createsTheRowAndDropsDuplicates() throws Exception {
        when(databaseSyncRepository.findById(DB_ID)).thenReturn(Optional.empty());
        when(databaseSyncRepository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));

        DatabaseSyncDTO result = service.saveSchemas(ORG_ID, DB_ID,
                SaveSyncSchemasDTO.builder().schemas(List.of("public", "sales", "public")).build(), userContext);

        assertEquals(List.of("public", "sales"), result.getSchemas());
        assertNull(result.getLastRun());
    }

    @Test
    void saveSchemas_requiresAtLeastOne() {
        assertThrows(ValidationException.class, () -> service.saveSchemas(ORG_ID, DB_ID,
                SaveSyncSchemasDTO.builder().schemas(List.of()).build(), userContext));
        verify(databaseSyncRepository, never()).saveAndFlush(any());
    }

    @Test
    void getSchemas_readFailureIsARemoteDatabaseError() throws Exception {
        when(schemaReader.listSchemas(details)).thenThrow(new SchemaReadException("Wrong username or password"));

        RemoteDatabaseException e = assertThrows(RemoteDatabaseException.class,
                () -> service.getSchemas(ORG_ID, DB_ID, userContext));
        assertEquals("Wrong username or password", e.getMessage());
    }

    @Test
    void getSchemas_returnsWhatTheDatabaseHas() throws Exception {
        when(schemaReader.listSchemas(details)).thenReturn(List.of(new SchemaInfo("public", 3)));

        assertEquals("public", service.getSchemas(ORG_ID, DB_ID, userContext).get(0).name());
    }

    private static boolean containsOnly(Iterable<?> items, Object item) {
        List<Object> list = new ArrayList<>();
        items.forEach(list::add);
        return list.equals(List.of(item));
    }
}
