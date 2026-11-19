package com.pranav.erdb.service;

import com.pranav.erdb.connection.ConnectionDetails;
import com.pranav.erdb.connection.ConnectionTestResult;
import com.pranav.erdb.connection.ConnectionTesterFactory;
import com.pranav.erdb.connection.HostGuard;
import com.pranav.erdb.dto.auth.ValidationResponse;
import com.pranav.erdb.dto.connection.ConnectionDTO;
import com.pranav.erdb.dto.connection.ConnectionTestResultDTO;
import com.pranav.erdb.dto.connection.SaveConnectionDTO;
import com.pranav.erdb.entity.Database;
import com.pranav.erdb.entity.DatabaseConnection;
import com.pranav.erdb.entity.enums.SslMode;
import com.pranav.erdb.errors.RemoteDatabaseException;
import com.pranav.erdb.errors.ValidationException;
import com.pranav.erdb.model.UserContext;
import com.pranav.erdb.repositories.DatabaseConnectionRepository;
import com.pranav.erdb.repositories.DatabaseRepository;
import com.pranav.erdb.security.CredentialCipher;
import com.pranav.erdb.utils.GeneralUtils;
import com.pranav.erdb.validator.DataValidatorFactory;
import com.pranav.erdb.validator.Validator;
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

/**
 * Connection details for an organization's databases: saving them (password encrypted) and
 * checking erDB can log in.
 */
@Slf4j
@Service
public class DatabaseConnectionService {

    private static final int DEFAULT_PORT = 5432;
    private static final SslMode DEFAULT_SSL_MODE = SslMode.REQUIRE;
    private static final int MAX_TEST_MESSAGE_LENGTH = 500;
    private static final String UNREADABLE_PASSWORD = "The saved password can't be read; enter it again and save";

    @Autowired
    private DatabaseRepository databaseRepository;
    @Autowired
    private DatabaseConnectionRepository databaseConnectionRepository;
    @Autowired
    private OrganizationAccessService organizationAccessService;
    @Autowired
    private DataValidatorFactory dataValidatorFactory;
    @Autowired
    private CredentialCipher credentialCipher;
    @Autowired
    private HostGuard hostGuard;
    @Autowired
    private ConnectionTesterFactory connectionTesterFactory;

    @Transactional(readOnly = true)
    public ConnectionDTO getConnection(String organizationId, String databaseId, UserContext userContext) {
        getDatabase(organizationId, databaseId, userContext);
        return toDTO(databaseConnectionRepository.findById(databaseId)
                .orElseThrow(() -> new EntityNotFoundException("Connection not set up")));
    }

    /**
     * Creates or replaces the details. Saving clears the last test result, since it was for the old details.
     */
    @Transactional
    public ConnectionDTO saveConnection(String organizationId, String databaseId, SaveConnectionDTO saveConnectionDTO,
                                        UserContext userContext) throws ValidationException {
        Database database = getDatabase(organizationId, databaseId, userContext);
        validate(saveConnectionDTO, "Validation Error while saving connection");

        DatabaseConnection connection = databaseConnectionRepository.findById(databaseId).orElse(null);
        String newPassword = saveConnectionDTO.getPassword();
        if (isKeepPassword(newPassword) && connection == null) {
            throw passwordRequired("Validation Error while saving connection");
        }
        if (connection == null) {
            connection = DatabaseConnection.builder().database(database).build();
        }

        connection.setHost(saveConnectionDTO.getHost().trim());
        connection.setPort(portOrDefault(saveConnectionDTO));
        connection.setDatabaseName(saveConnectionDTO.getDatabaseName().trim());
        connection.setUsername(saveConnectionDTO.getUsername().trim());
        connection.setSslMode(sslModeOrDefault(saveConnectionDTO));
        if (!isKeepPassword(newPassword)) {
            connection.setPasswordEncrypted(credentialCipher.encrypt(newPassword));
        }
        connection.setLastTestedAt(null);
        connection.setLastTestOk(null);
        connection.setLastTestMessage(null);
        connection.setServerVersion(null);

        return toDTO(databaseConnectionRepository.saveAndFlush(connection));
    }

    /**
     * Tests the saved details and records the result, or, given {@code unsavedDetails}, tests those
     * without recording anything (an empty password there means the stored one).
     * <p>
     * Not transactional: a test can take several seconds and shouldn't hold a database connection.
     */
    public ConnectionTestResultDTO testConnection(String organizationId, String databaseId,
                                                  SaveConnectionDTO unsavedDetails, UserContext userContext)
            throws ValidationException {
        Database database = getDatabase(organizationId, databaseId, userContext);
        Optional<DatabaseConnection> saved = databaseConnectionRepository.findById(databaseId);

        if (unsavedDetails != null) {
            validate(unsavedDetails, "Validation Error while testing connection");
            String password = unsavedDetails.getPassword();
            if (isKeepPassword(password)) {
                if (saved.isEmpty()) {
                    throw passwordRequired("Validation Error while testing connection");
                }
                Optional<String> storedPassword = decryptPassword(saved.get());
                if (storedPassword.isEmpty()) {
                    return toDTO(ConnectionTestResult.failed(UNREADABLE_PASSWORD, 0));
                }
                password = storedPassword.get();
            }
            return toDTO(runTest(database, new ConnectionDetails(unsavedDetails.getHost().trim(),
                    portOrDefault(unsavedDetails), unsavedDetails.getDatabaseName().trim(),
                    unsavedDetails.getUsername().trim(), password, sslModeOrDefault(unsavedDetails))));
        }

        DatabaseConnection connection = saved.orElseThrow(() -> new EntityNotFoundException("Connection not set up"));
        Optional<String> storedPassword = decryptPassword(connection);
        ConnectionTestResult result = storedPassword.isEmpty()
                ? ConnectionTestResult.failed(UNREADABLE_PASSWORD, 0)
                : runTest(database, new ConnectionDetails(connection.getHost(), connection.getPort(),
                connection.getDatabaseName(), connection.getUsername(), storedPassword.get(), connection.getSslMode()));

        int recorded = databaseConnectionRepository.recordTestResult(databaseId, connection.getUpdatedAt(),
                new Timestamp(System.currentTimeMillis()), result.ok(),
                truncate(result.message(), MAX_TEST_MESSAGE_LENGTH), result.serverVersion());
        if (recorded == 0) {
            log.info("Connection details for database {} changed during a test; result not recorded", databaseId);
        }
        return toDTO(result);
    }

    /**
     * The saved details with the password decrypted, for reading the database's structure.
     *
     * @throws EntityNotFoundException  if no details are saved
     * @throws RemoteDatabaseException if the password can't be read or the host isn't allowed
     */
    public ConnectionDetails getUsableDetails(String databaseId) {
        DatabaseConnection connection = databaseConnectionRepository.findById(databaseId)
                .orElseThrow(() -> new EntityNotFoundException("Connection not set up"));
        String password = decryptPassword(connection)
                .orElseThrow(() -> new RemoteDatabaseException(UNREADABLE_PASSWORD));
        Optional<String> hostProblem = hostGuard.check(connection.getHost());
        if (hostProblem.isPresent()) {
            throw new RemoteDatabaseException(hostProblem.get());
        }
        return new ConnectionDetails(connection.getHost(), connection.getPort(), connection.getDatabaseName(),
                connection.getUsername(), password, connection.getSslMode());
    }

    private ConnectionTestResult runTest(Database database, ConnectionDetails details) {
        Optional<String> hostProblem = hostGuard.check(details.host());
        if (hostProblem.isPresent()) {
            return ConnectionTestResult.failed(hostProblem.get(), 0);
        }
        return connectionTesterFactory.getTester(database.getType()).test(details);
    }

    private Optional<String> decryptPassword(DatabaseConnection connection) {
        try {
            return Optional.of(credentialCipher.decrypt(connection.getPasswordEncrypted()));
        } catch (IllegalStateException e) {
            log.warn("Stored password for database {} can't be decrypted", connection.getDatabaseId(), e);
            return Optional.empty();
        }
    }

    private Database getDatabase(String organizationId, String databaseId, UserContext userContext) {
        organizationAccessService.getOrganizationForMember(organizationId, userContext);
        return databaseRepository.findByIdAndOrganization_Id(databaseId, organizationId)
                .orElseThrow(() -> new EntityNotFoundException("Database not found"));
    }

    private void validate(SaveConnectionDTO saveConnectionDTO, String errorMessage) throws ValidationException {
        Validator<SaveConnectionDTO> validator = dataValidatorFactory.getDataValidator(SaveConnectionDTO.class);
        ValidationResponse validationResponse = validator.validate(saveConnectionDTO);
        if (!GeneralUtils.isEmpty(validationResponse.getMessages())) {
            throw new ValidationException(errorMessage, validationResponse);
        }
    }

    private static ValidationException passwordRequired(String errorMessage) {
        return new ValidationException(errorMessage, ValidationResponse.builder()
                .messages(List.of(ValidationResponse.ValidationMessage.builder()
                        .key("password")
                        .message("Password is required")
                        .build()))
                .build());
    }

    /** Passwords aren't trimmed; only an empty value means "keep the stored one" */
    private static boolean isKeepPassword(String password) {
        return password == null || password.isEmpty();
    }

    private static int portOrDefault(SaveConnectionDTO saveConnectionDTO) {
        return saveConnectionDTO.getPort() == null ? DEFAULT_PORT : saveConnectionDTO.getPort();
    }

    private static SslMode sslModeOrDefault(SaveConnectionDTO saveConnectionDTO) {
        return saveConnectionDTO.getSslMode() == null ? DEFAULT_SSL_MODE : saveConnectionDTO.getSslMode();
    }

    private static String truncate(String value, int maxLength) {
        return value == null || value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private static ConnectionDTO toDTO(DatabaseConnection connection) {
        ConnectionDTO.LastTest lastTest = connection.getLastTestOk() == null ? null : ConnectionDTO.LastTest.builder()
                .ok(connection.getLastTestOk())
                .message(connection.getLastTestMessage())
                .serverVersion(connection.getServerVersion())
                .testedAt(connection.getLastTestedAt())
                .build();
        return ConnectionDTO.builder()
                .host(connection.getHost())
                .port(connection.getPort())
                .databaseName(connection.getDatabaseName())
                .username(connection.getUsername())
                .sslMode(connection.getSslMode())
                .hasPassword(connection.getPasswordEncrypted() != null)
                .lastTest(lastTest)
                .build();
    }

    private static ConnectionTestResultDTO toDTO(ConnectionTestResult result) {
        return ConnectionTestResultDTO.builder()
                .ok(result.ok())
                .message(result.message())
                .serverVersion(result.serverVersion())
                .latencyMs(result.latencyMs())
                .build();
    }
}
