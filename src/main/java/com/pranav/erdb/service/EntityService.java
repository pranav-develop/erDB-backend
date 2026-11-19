package com.pranav.erdb.service;

import com.pranav.erdb.dto.entity.EntityColumnDTO;
import com.pranav.erdb.dto.entity.EntityDTO;
import com.pranav.erdb.dto.entity.EntitySort;
import com.pranav.erdb.dto.entity.EntitySummaryDTO;
import com.pranav.erdb.entity.Database;
import com.pranav.erdb.entity.DbEntity;
import com.pranav.erdb.entity.enums.EntityOrigin;
import com.pranav.erdb.model.UserContext;
import com.pranav.erdb.repositories.DatabaseRepository;
import com.pranav.erdb.repositories.DbEntityColumnRepository;
import com.pranav.erdb.repositories.DbEntityRepository;
import com.pranav.erdb.utils.GeneralUtils;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Read access to the entities (tables) of an organization's databases.
 */
@Service
public class EntityService {

    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;
    public static final int MAX_QUERY_LENGTH = 100;

    @Autowired
    private DbEntityRepository dbEntityRepository;
    @Autowired
    private DbEntityColumnRepository dbEntityColumnRepository;
    @Autowired
    private DatabaseRepository databaseRepository;
    @Autowired
    private OrganizationAccessService organizationAccessService;

    /**
     * @param databaseId null = every database of the organization; a database of another
     *                   organization is a 404, like a missing one
     * @param origin     null = both origins
     */
    @Transactional(readOnly = true)
    public Page<EntitySummaryDTO> getEntities(String organizationId, String databaseId, EntityOrigin origin, String query,
                                              EntitySort sort, int page, int size, UserContext userContext) {
        organizationAccessService.getOrganizationForMember(organizationId, userContext);
        if (databaseId != null) {
            databaseRepository.findByIdAndOrganization_Id(databaseId, organizationId)
                    .orElseThrow(() -> new EntityNotFoundException("Database not found"));
        }
        PageRequest pageRequest = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                (sort == null ? EntitySort.UPDATED : sort).toSort());
        return dbEntityRepository.findSummaries(organizationId, databaseId, origin,
                GeneralUtils.toContainsPattern(query, MAX_QUERY_LENGTH), pageRequest);
    }

    @Transactional(readOnly = true)
    public EntityDTO getEntity(String organizationId, String entityId, UserContext userContext) {
        organizationAccessService.getOrganizationForMember(organizationId, userContext);
        DbEntity entity = dbEntityRepository.findByIdAndDatabase_Organization_Id(entityId, organizationId)
                .orElseThrow(() -> new EntityNotFoundException("Entity not found"));
        Database database = entity.getDatabase();

        return EntityDTO.builder()
                .id(entity.getId())
                .schemaName(entity.getSchemaName())
                .name(entity.getName())
                .databaseId(database.getId())
                .databaseName(database.getName())
                .environment(database.getEnvironment())
                .origin(entity.getOrigin())
                .missingSince(entity.getMissingSince())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .columns(dbEntityColumnRepository.findAllByEntity_IdOrderByPosition(entityId).stream()
                        .map(column -> new EntityColumnDTO(column.getName(), column.getDataType(),
                                column.isNullable(), column.isPrimaryKey(), column.getPosition()))
                        .toList())
                .build();
    }
}
