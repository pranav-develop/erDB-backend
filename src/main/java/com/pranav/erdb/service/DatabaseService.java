package com.pranav.erdb.service;

import com.pranav.erdb.dto.auth.ValidationResponse;
import com.pranav.erdb.dto.database.ConnectionStatus;
import com.pranav.erdb.dto.database.DatabaseDTO;
import com.pranav.erdb.dto.database.SaveDatabaseDTO;
import com.pranav.erdb.entity.Database;
import com.pranav.erdb.entity.enums.DatabaseType;
import com.pranav.erdb.errors.ValidationException;
import com.pranav.erdb.model.UserContext;
import com.pranav.erdb.repositories.DatabaseRepository;
import com.pranav.erdb.utils.GeneralUtils;
import com.pranav.erdb.validator.DataValidatorFactory;
import com.pranav.erdb.validator.Validator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * An organization's databases, one per environment.
 */
@Service
public class DatabaseService {

    @Autowired
    private DatabaseRepository databaseRepository;
    @Autowired
    private OrganizationAccessService organizationAccessService;
    @Autowired
    private DataValidatorFactory dataValidatorFactory;

    @Transactional(readOnly = true)
    public List<DatabaseDTO> getDatabases(String organizationId, UserContext userContext) {
        organizationAccessService.getOrganizationForMember(organizationId, userContext);
        return databaseRepository.findAllWithEntityCount(organizationId);
    }

    @Transactional
    public DatabaseDTO createDatabase(String organizationId, SaveDatabaseDTO saveDatabaseDTO, UserContext userContext)
            throws ValidationException {
        var organization = organizationAccessService.getOrganizationForMember(organizationId, userContext);

        Validator<SaveDatabaseDTO> validator = dataValidatorFactory.getDataValidator(SaveDatabaseDTO.class);
        ValidationResponse validationResponse = validator.validate(saveDatabaseDTO);
        if (!GeneralUtils.isEmpty(validationResponse.getMessages())) {
            throw new ValidationException("Validation Error while adding database", validationResponse);
        }

        String environment = saveDatabaseDTO.getEnvironment().trim();
        // One database per environment; compared ignoring case so "production" can't sit beside "Production"
        if (databaseRepository.existsByOrganization_IdAndEnvironmentIgnoreCase(organizationId, environment)) {
            String message = environment + " already has a database";
            throw new ValidationException(message, ValidationResponse.builder()
                    .messages(List.of(ValidationResponse.ValidationMessage.builder()
                            .key("environment")
                            .message(message)
                            .build()))
                    .build());
        }

        Database database = databaseRepository.saveAndFlush(Database.builder()
                .name(saveDatabaseDTO.getName().trim())
                .environment(environment)
                .type(saveDatabaseDTO.getType() == null ? DatabaseType.POSTGRES : saveDatabaseDTO.getType())
                .organization(organization)
                .build());
        return DatabaseDTO.builder()
                .id(database.getId())
                .name(database.getName())
                .environment(database.getEnvironment())
                .type(database.getType())
                .entityCount(0)
                .createdAt(database.getCreatedAt())
                .connectionStatus(ConnectionStatus.NOT_SET)
                .build();
    }
}
