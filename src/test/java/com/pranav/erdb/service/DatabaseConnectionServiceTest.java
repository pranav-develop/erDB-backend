package com.pranav.erdb.service;

import com.pranav.erdb.connection.ConnectionDetails;
import com.pranav.erdb.connection.ConnectionTestResult;
import com.pranav.erdb.connection.ConnectionTester;
import com.pranav.erdb.connection.ConnectionTesterFactory;
import com.pranav.erdb.connection.HostGuard;
import com.pranav.erdb.dto.connection.ConnectionDTO;
import com.pranav.erdb.dto.connection.ConnectionTestResultDTO;
import com.pranav.erdb.dto.connection.SaveConnectionDTO;
import com.pranav.erdb.entity.Database;
import com.pranav.erdb.entity.DatabaseConnection;
import com.pranav.erdb.entity.enums.DatabaseType;
import com.pranav.erdb.entity.enums.SslMode;
import com.pranav.erdb.errors.ValidationException;
import com.pranav.erdb.model.UserContext;
import com.pranav.erdb.repositories.DatabaseConnectionRepository;
import com.pranav.erdb.repositories.DatabaseRepository;
import com.pranav.erdb.security.CredentialCipher;
import com.pranav.erdb.validator.DataValidatorFactory;
import com.pranav.erdb.validator.connection.SaveConnectionDataValidator;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.sql.Timestamp;
import java.util.Base64;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DatabaseConnectionServiceTest {

    private static final String ORG_ID = "org-1";
    private static final String DB_ID = "db-1";
    private final UserContext userContext = UserContext.builder().userId("user-1").build();
    private final Database database = Database.builder().id(DB_ID).type(DatabaseType.POSTGRES).build();

    @Mock
    private DatabaseRepository databaseRepository;
    @Mock
    private DatabaseConnectionRepository databaseConnectionRepository;
    @Mock
    private OrganizationAccessService organizationAccessService;
    @Mock
    private DataValidatorFactory dataValidatorFactory;
    @Spy
    private CredentialCipher credentialCipher = new CredentialCipher(Base64.getEncoder().encodeToString(new byte[32]));
    @Mock
    private HostGuard hostGuard;
    @Mock
    private ConnectionTesterFactory connectionTesterFactory;
    @Mock
    private ConnectionTester connectionTester;

    @InjectMocks
    private DatabaseConnectionService service;

    @BeforeEach
    void givenMemberAndDatabase() {
        lenient().when(databaseRepository.findByIdAndOrganization_Id(DB_ID, ORG_ID)).thenReturn(Optional.of(database));
        lenient().when(dataValidatorFactory.getDataValidator(SaveConnectionDTO.class))
                .thenReturn(new SaveConnectionDataValidator());
        lenient().when(databaseConnectionRepository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
        lenient().when(hostGuard.check(anyString())).thenReturn(Optional.empty());
        lenient().when(connectionTesterFactory.getTester(DatabaseType.POSTGRES)).thenReturn(connectionTester);
    }

    private SaveConnectionDTO.SaveConnectionDTOBuilder form() {
        return SaveConnectionDTO.builder().host(" db.example.com ").databaseName("app").username("reader");
    }

    private DatabaseConnection savedConnection() {
        return DatabaseConnection.builder()
                .databaseId(DB_ID).database(database)
                .host("db.example.com").port(5432).databaseName("app").username("reader")
                .passwordEncrypted(credentialCipher.encrypt("old-password")).sslMode(SslMode.REQUIRE)
                .lastTestOk(true).lastTestMessage("Connected").lastTestedAt(new Timestamp(1))
                .updatedAt(new Timestamp(1000))
                .build();
    }

    @Test
    void save_firstTimeEncryptsPasswordAndAppliesDefaults() throws Exception {
        when(databaseConnectionRepository.findById(DB_ID)).thenReturn(Optional.empty());

        ConnectionDTO result = service.saveConnection(ORG_ID, DB_ID, form().password("pw").build(), userContext);

        ArgumentCaptor<DatabaseConnection> saved = ArgumentCaptor.forClass(DatabaseConnection.class);
        verify(databaseConnectionRepository).saveAndFlush(saved.capture());
        assertSame(database, saved.getValue().getDatabase());
        assertEquals("db.example.com", saved.getValue().getHost());
        assertEquals(5432, saved.getValue().getPort());
        assertEquals(SslMode.REQUIRE, saved.getValue().getSslMode());
        assertNotEquals("pw", saved.getValue().getPasswordEncrypted());
        assertEquals("pw", credentialCipher.decrypt(saved.getValue().getPasswordEncrypted()));
        assertTrue(result.isHasPassword());
        assertNull(result.getLastTest());
    }

    @Test
    void save_firstTimeRequiresAPassword() {
        when(databaseConnectionRepository.findById(DB_ID)).thenReturn(Optional.empty());

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.saveConnection(ORG_ID, DB_ID, form().password("").build(), userContext));
        assertEquals("Validation Error while saving connection", e.getMessage());
        verify(databaseConnectionRepository, never()).saveAndFlush(any());
    }

    @Test
    void save_emptyPasswordKeepsTheStoredOneAndClearsTheLastTest() throws Exception {
        DatabaseConnection existing = savedConnection();
        String storedPassword = existing.getPasswordEncrypted();
        when(databaseConnectionRepository.findById(DB_ID)).thenReturn(Optional.of(existing));

        ConnectionDTO result = service.saveConnection(ORG_ID, DB_ID,
                form().port(6543).sslMode(SslMode.DISABLE).build(), userContext);

        assertEquals(storedPassword, existing.getPasswordEncrypted());
        assertEquals(6543, existing.getPort());
        assertNull(existing.getLastTestOk());
        assertNull(existing.getLastTestedAt());
        assertNull(result.getLastTest());
    }

    @Test
    void save_rejectsHostsThatCouldAlterTheUrl() {
        ValidationException e = assertThrows(ValidationException.class, () -> service.saveConnection(ORG_ID, DB_ID,
                form().host("db.example.com/app?socketFactory=x").password("pw").build(), userContext));
        assertEquals("Validation Error while saving connection", e.getMessage());
    }

    @Test
    void anotherOrganizationsDatabaseIsNotFound() {
        when(databaseRepository.findByIdAndOrganization_Id(DB_ID, ORG_ID)).thenReturn(Optional.empty());

        EntityNotFoundException e = assertThrows(EntityNotFoundException.class,
                () -> service.getConnection(ORG_ID, DB_ID, userContext));
        assertEquals("Database not found", e.getMessage());
    }

    @Test
    void get_neverReturnsThePassword() {
        DatabaseConnection existing = savedConnection();
        when(databaseConnectionRepository.findById(DB_ID)).thenReturn(Optional.of(existing));

        ConnectionDTO result = service.getConnection(ORG_ID, DB_ID, userContext);

        assertTrue(result.isHasPassword());
        assertTrue(result.getLastTest().isOk());
        assertFalse(result.toString().contains("old-password"));
    }

    @Test
    void test_savedDetailsUsesStoredPasswordAndRecordsTheResult() throws Exception {
        DatabaseConnection existing = savedConnection();
        when(databaseConnectionRepository.findById(DB_ID)).thenReturn(Optional.of(existing));
        when(connectionTester.test(any())).thenReturn(new ConnectionTestResult(true, "Connected", "PostgreSQL 16", 12));

        ConnectionTestResultDTO result = service.testConnection(ORG_ID, DB_ID, null, userContext);

        assertTrue(result.isOk());
        ArgumentCaptor<ConnectionDetails> details = ArgumentCaptor.forClass(ConnectionDetails.class);
        verify(connectionTester).test(details.capture());
        assertEquals("old-password", details.getValue().password());
        verify(databaseConnectionRepository).recordTestResult(eq(DB_ID), eq(existing.getUpdatedAt()), any(),
                eq(true), eq("Connected"), eq("PostgreSQL 16"));
    }

    @Test
    void test_unsavedDetailsAreNotRecordedAndCanReuseTheStoredPassword() throws Exception {
        DatabaseConnection existing = savedConnection();
        when(databaseConnectionRepository.findById(DB_ID)).thenReturn(Optional.of(existing));
        when(connectionTester.test(any())).thenReturn(ConnectionTestResult.failed("Wrong username or password", 5));

        ConnectionTestResultDTO result = service.testConnection(ORG_ID, DB_ID,
                form().username("other").build(), userContext);

        assertFalse(result.isOk());
        assertEquals("Wrong username or password", result.getMessage());
        ArgumentCaptor<ConnectionDetails> details = ArgumentCaptor.forClass(ConnectionDetails.class);
        verify(connectionTester).test(details.capture());
        assertEquals("other", details.getValue().username());
        assertEquals("old-password", details.getValue().password());
        verify(databaseConnectionRepository, never()).recordTestResult(any(), any(), any(), anyBoolean(), any(), any());
    }

    @Test
    void test_blockedHostFailsWithoutConnecting() throws Exception {
        when(databaseConnectionRepository.findById(DB_ID)).thenReturn(Optional.empty());
        when(hostGuard.check("db.example.com")).thenReturn(Optional.of("db.example.com is a private or local address, which isn't allowed"));

        ConnectionTestResultDTO result = service.testConnection(ORG_ID, DB_ID,
                form().password("pw").build(), userContext);

        assertFalse(result.isOk());
        assertTrue(result.getMessage().contains("private or local"));
        verifyNoInteractions(connectionTester);
    }

    @Test
    void test_unreadableStoredPasswordIsReportedNotThrown() throws Exception {
        DatabaseConnection existing = savedConnection();
        existing.setPasswordEncrypted("v1:garbage");
        when(databaseConnectionRepository.findById(DB_ID)).thenReturn(Optional.of(existing));

        ConnectionTestResultDTO result = service.testConnection(ORG_ID, DB_ID, null, userContext);

        assertFalse(result.isOk());
        assertEquals("The saved password can't be read; enter it again and save", result.getMessage());
        verifyNoInteractions(connectionTester);
    }

    @Test
    void test_savedDetailsWhenNoneAreSavedIsNotFound() {
        when(databaseConnectionRepository.findById(DB_ID)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> service.testConnection(ORG_ID, DB_ID, null, userContext));
    }
}
