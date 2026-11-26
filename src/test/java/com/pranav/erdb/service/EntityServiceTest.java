package com.pranav.erdb.service;

import com.pranav.erdb.dto.entity.EntityDTO;
import com.pranav.erdb.dto.entity.EntitySort;
import com.pranav.erdb.entity.Database;
import com.pranav.erdb.entity.DbEntity;
import com.pranav.erdb.entity.DbEntityColumn;
import com.pranav.erdb.entity.enums.EntityOrigin;
import com.pranav.erdb.model.UserContext;
import com.pranav.erdb.repositories.DatabaseRepository;
import com.pranav.erdb.repositories.DbEntityColumnRepository;
import com.pranav.erdb.repositories.DbEntityRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EntityServiceTest {

    private static final String ORG_ID = "org-1";
    private final UserContext userContext = UserContext.builder().userId("user-1").build();

    @Mock
    private DbEntityRepository dbEntityRepository;
    @Mock
    private DbEntityColumnRepository dbEntityColumnRepository;
    @Mock
    private DatabaseRepository databaseRepository;
    @Mock
    private OrganizationAccessService organizationAccessService;

    @InjectMocks
    private EntityService entityService;

    @Test
    void list_passesFiltersSearchPatternAndSort() {
        when(databaseRepository.findByIdAndOrganization_Id("db-1", ORG_ID))
                .thenReturn(Optional.of(Database.builder().id("db-1").build()));
        when(dbEntityRepository.findSummaries(any(), any(), any(), any(), any(Pageable.class))).thenReturn(Page.empty());

        entityService.getEntities(ORG_ID, "db-1", EntityOrigin.EXISTING, " Ord_ ", EntitySort.NAME, -1, 500, userContext);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(dbEntityRepository).findSummaries(eq(ORG_ID), eq("db-1"), eq(EntityOrigin.EXISTING), eq("%ord\\_%"),
                pageable.capture());
        assertEquals(0, pageable.getValue().getPageNumber());
        assertEquals(EntityService.MAX_PAGE_SIZE, pageable.getValue().getPageSize());
        assertEquals(Sort.Direction.ASC, pageable.getValue().getSort().getOrderFor("name").getDirection());
    }

    @Test
    void list_withoutFiltersCoversEveryDatabase() {
        when(dbEntityRepository.findSummaries(any(), any(), any(), any(), any(Pageable.class))).thenReturn(Page.empty());

        entityService.getEntities(ORG_ID, null, null, null, null, 0, 20, userContext);

        verify(dbEntityRepository).findSummaries(eq(ORG_ID), isNull(), isNull(), eq("%"), any(Pageable.class));
        verifyNoInteractions(databaseRepository);
    }

    @Test
    void list_rejectsADatabaseOfAnotherOrganization() {
        when(databaseRepository.findByIdAndOrganization_Id("other-db", ORG_ID)).thenReturn(Optional.empty());

        EntityNotFoundException e = assertThrows(EntityNotFoundException.class, () ->
                entityService.getEntities(ORG_ID, "other-db", null, null, null, 0, 20, userContext));
        assertEquals("Database not found", e.getMessage());
        verifyNoInteractions(dbEntityRepository);
    }

    @Test
    void get_returnsEntityWithColumnsInOrder() {
        Database database = Database.builder().id("db-1").name("Main DB").environment("Production").build();
        DbEntity entity = DbEntity.builder().id("e-1").database(database).schemaName("public").name("orders")
                .origin(EntityOrigin.CREATED).build();
        when(dbEntityRepository.findByIdAndDatabase_Organization_Id("e-1", ORG_ID)).thenReturn(Optional.of(entity));
        when(dbEntityColumnRepository.findAllByEntity_IdOrderByPosition("e-1")).thenReturn(List.of(
                DbEntityColumn.builder().name("id").dataType("bigint").primaryKey(true).position(1).build(),
                DbEntityColumn.builder().name("status").dataType("varchar(20)").nullable(true).position(2).build()));

        EntityDTO result = entityService.getEntity(ORG_ID, "e-1", userContext);

        assertEquals("orders", result.getName());
        assertEquals("Main DB", result.getDatabaseName());
        assertEquals("Production", result.getEnvironment());
        assertEquals(EntityOrigin.CREATED, result.getOrigin());
        assertEquals(List.of("id", "status"), result.getColumns().stream().map(c -> c.name()).toList());
        assertTrue(result.getColumns().get(0).primaryKey());
        assertTrue(result.getColumns().get(1).nullable());
    }

    @Test
    void get_rejectsAnEntityOfAnotherOrganization() {
        when(dbEntityRepository.findByIdAndDatabase_Organization_Id("e-x", ORG_ID)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> entityService.getEntity(ORG_ID, "e-x", userContext));
        verifyNoInteractions(dbEntityColumnRepository);
    }

    @Test
    void nonMembersAreRejectedFirst() {
        when(organizationAccessService.getOrganizationForMember(ORG_ID, userContext))
                .thenThrow(new EntityNotFoundException("Organization not found"));

        assertThrows(EntityNotFoundException.class, () ->
                entityService.getEntities(ORG_ID, null, null, null, null, 0, 20, userContext));
        assertThrows(EntityNotFoundException.class, () -> entityService.getEntity(ORG_ID, "e-1", userContext));
        verifyNoInteractions(dbEntityRepository, databaseRepository);
    }

    @Test
    void catalog_listsEntitiesBySchemaAndNameWithColumnsInOrder() {
        Database database = Database.builder().id("db-1").name("Main DB").environment("Production").build();
        DbEntity orders = DbEntity.builder().id("e1").database(database).schemaName("public").name("orders")
                .origin(EntityOrigin.EXISTING).build();
        DbEntity audit = DbEntity.builder().id("e2").database(database).schemaName("audit").name("log")
                .origin(EntityOrigin.EXISTING).build();
        when(databaseRepository.findByIdAndOrganization_Id("db-1", ORG_ID)).thenReturn(Optional.of(database));
        when(dbEntityRepository.findAllByDatabase_Id("db-1")).thenReturn(List.of(orders, audit));
        when(dbEntityColumnRepository.findAllByEntity_Database_Id("db-1")).thenReturn(List.of(
                DbEntityColumn.builder().entity(orders).name("total").dataType("numeric").position(2).build(),
                DbEntityColumn.builder().entity(orders).name("id").dataType("integer").position(1).build()));

        List<EntityDTO> catalog = entityService.getDatabaseCatalog(ORG_ID, "db-1", userContext);

        assertEquals(List.of("log", "orders"), catalog.stream().map(EntityDTO::getName).toList());
        assertEquals(List.of(), catalog.get(0).getColumns());
        assertEquals(List.of("id", "total"), catalog.get(1).getColumns().stream().map(c -> c.name()).toList());
    }

    @Test
    void catalog_databaseOfAnotherOrganizationIsNotFound() {
        when(databaseRepository.findByIdAndOrganization_Id("db-x", ORG_ID)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> entityService.getDatabaseCatalog(ORG_ID, "db-x", userContext));
        verifyNoInteractions(dbEntityRepository);
    }
}
