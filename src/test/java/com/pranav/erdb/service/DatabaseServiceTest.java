package com.pranav.erdb.service;

import com.pranav.erdb.dto.database.DatabaseDTO;
import com.pranav.erdb.dto.database.SaveDatabaseDTO;
import com.pranav.erdb.entity.Database;
import com.pranav.erdb.entity.Organization;
import com.pranav.erdb.entity.enums.DatabaseType;
import com.pranav.erdb.errors.ValidationException;
import com.pranav.erdb.model.UserContext;
import com.pranav.erdb.repositories.DatabaseRepository;
import com.pranav.erdb.validator.DataValidatorFactory;
import com.pranav.erdb.validator.database.SaveDatabaseDataValidator;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DatabaseServiceTest {

    private static final String ORG_ID = "org-1";
    private final UserContext userContext = UserContext.builder().userId("user-1").build();

    @Mock
    private DatabaseRepository databaseRepository;
    @Mock
    private OrganizationAccessService organizationAccessService;
    @Mock
    private DataValidatorFactory dataValidatorFactory;

    @InjectMocks
    private DatabaseService databaseService;

    private void givenMemberAndValidator(Organization organization) {
        when(organizationAccessService.getOrganizationForMember(ORG_ID, userContext)).thenReturn(organization);
        when(dataValidatorFactory.getDataValidator(SaveDatabaseDTO.class)).thenReturn(new SaveDatabaseDataValidator());
    }

    @Test
    void create_trimsFieldsAndDefaultsToPostgres() throws Exception {
        Organization organization = Organization.builder().id(ORG_ID).build();
        givenMemberAndValidator(organization);
        when(databaseRepository.saveAndFlush(any(Database.class))).thenAnswer(invocation -> {
            Database database = invocation.getArgument(0);
            database.setId("db-1");
            return database;
        });

        DatabaseDTO result = databaseService.createDatabase(ORG_ID,
                SaveDatabaseDTO.builder().name("  Main DB ").environment(" Production ").build(), userContext);

        assertEquals("db-1", result.getId());
        assertEquals("Main DB", result.getName());
        assertEquals("Production", result.getEnvironment());
        assertEquals(DatabaseType.POSTGRES, result.getType());
        assertEquals(0, result.getEntityCount());
        ArgumentCaptor<Database> saved = ArgumentCaptor.forClass(Database.class);
        verify(databaseRepository).saveAndFlush(saved.capture());
        assertSame(organization, saved.getValue().getOrganization());
    }

    @Test
    void create_rejectsASecondDatabaseForAnEnvironment() {
        givenMemberAndValidator(Organization.builder().id(ORG_ID).build());
        when(databaseRepository.existsByOrganization_IdAndEnvironmentIgnoreCase(ORG_ID, "production")).thenReturn(true);

        ValidationException e = assertThrows(ValidationException.class, () -> databaseService.createDatabase(ORG_ID,
                SaveDatabaseDTO.builder().name("Other").environment("production").build(), userContext));
        assertEquals("production already has a database", e.getMessage());
        verify(databaseRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_requiresNameAndEnvironment() {
        givenMemberAndValidator(Organization.builder().id(ORG_ID).build());

        assertThrows(ValidationException.class, () -> databaseService.createDatabase(ORG_ID,
                SaveDatabaseDTO.builder().name(" ").environment("").build(), userContext));
        verify(databaseRepository, never()).saveAndFlush(any());
    }

    @Test
    void nonMembersCantListOrCreate() {
        when(organizationAccessService.getOrganizationForMember(ORG_ID, userContext))
                .thenThrow(new EntityNotFoundException("Organization not found"));

        assertThrows(EntityNotFoundException.class, () -> databaseService.getDatabases(ORG_ID, userContext));
        assertThrows(EntityNotFoundException.class, () -> databaseService.createDatabase(ORG_ID,
                SaveDatabaseDTO.builder().name("Main").environment("Production").build(), userContext));
        verifyNoInteractions(databaseRepository);
    }
}
