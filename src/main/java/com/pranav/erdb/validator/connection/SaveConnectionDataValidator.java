package com.pranav.erdb.validator.connection;

import com.pranav.erdb.dto.auth.ValidationResponse;
import com.pranav.erdb.dto.connection.SaveConnectionDTO;
import com.pranav.erdb.validator.Validator;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Checks the shape of connection details. Whether a stored password exists, and whether the
 * host is allowed, are checked by the service.
 */
@Component
public class SaveConnectionDataValidator extends Validator<SaveConnectionDTO> {

    private static final int MAX_HOST_LENGTH = 255;
    /** Postgres identifiers are at most 63 bytes */
    private static final int MAX_IDENTIFIER_LENGTH = 63;
    private static final int MAX_PASSWORD_LENGTH = 1000;
    /**
     * A hostname, IPv4 address, or IPv6 address without brackets. Also keeps characters such as
     * '/', '?' and '&' out of the JDBC URL.
     */
    private static final Pattern HOST_PATTERN = Pattern.compile("[A-Za-z0-9.-]+|[0-9A-Fa-f:.]+");

    @Override
    public ValidationResponse validate(SaveConnectionDTO data) {
        List<ValidationResponse.ValidationMessage> messages = new ArrayList<>();

        String host = data.getHost() == null ? "" : data.getHost().trim();
        if (host.isEmpty() || host.length() > MAX_HOST_LENGTH || !HOST_PATTERN.matcher(host).matches()) {
            messages.add(message("host", "Enter a hostname or IP address, such as db.example.com"));
        }

        if (data.getPort() != null && (data.getPort() < 1 || data.getPort() > 65535)) {
            messages.add(message("port", "Port should be between 1 and 65535"));
        }

        String databaseName = data.getDatabaseName() == null ? "" : data.getDatabaseName().trim();
        if (databaseName.isEmpty() || databaseName.length() > MAX_IDENTIFIER_LENGTH) {
            messages.add(message("databaseName",
                    "Database name should be between 1 and " + MAX_IDENTIFIER_LENGTH + " characters"));
        }

        String username = data.getUsername() == null ? "" : data.getUsername().trim();
        if (username.isEmpty() || username.length() > MAX_IDENTIFIER_LENGTH) {
            messages.add(message("username",
                    "Username should be between 1 and " + MAX_IDENTIFIER_LENGTH + " characters"));
        }

        if (data.getPassword() != null && data.getPassword().length() > MAX_PASSWORD_LENGTH) {
            messages.add(message("password", "Password should be at most " + MAX_PASSWORD_LENGTH + " characters"));
        }

        return ValidationResponse.builder()
                .messages(messages).build();
    }

    @Override
    public Class<SaveConnectionDTO> getSupportedClass() {
        return SaveConnectionDTO.class;
    }

    private static ValidationResponse.ValidationMessage message(String key, String message) {
        return ValidationResponse.ValidationMessage.builder()
                .key(key)
                .message(message)
                .build();
    }
}
