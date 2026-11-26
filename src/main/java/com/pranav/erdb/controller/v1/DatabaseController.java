package com.pranav.erdb.controller.v1;

import com.pranav.erdb.configs.ResolveUserContext;
import com.pranav.erdb.controller.ControllerRoutes;
import com.pranav.erdb.dto.database.DatabaseDTO;
import com.pranav.erdb.dto.database.SaveDatabaseDTO;
import com.pranav.erdb.dto.entity.EntityDTO;
import com.pranav.erdb.dto.response.APIResponse;
import com.pranav.erdb.errors.ValidationException;
import com.pranav.erdb.model.UserContext;
import com.pranav.erdb.service.DatabaseService;
import com.pranav.erdb.service.EntityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(ControllerRoutes.PRIVATE_ROUTE_V1 + "/organization/{organizationId}/database")
public class DatabaseController {

    @Autowired
    private DatabaseService databaseService;
    @Autowired
    private EntityService entityService;

    @GetMapping
    public ResponseEntity<APIResponse<List<DatabaseDTO>>> getDatabases(@PathVariable String organizationId,
                                                                      @ResolveUserContext UserContext userContext) {
        List<DatabaseDTO> databases = databaseService.getDatabases(organizationId, userContext);
        return new ResponseEntity<>(APIResponse.build(databases, false, "Databases fetched successfully"), HttpStatus.OK);
    }

    @PostMapping
    public ResponseEntity<APIResponse<DatabaseDTO>> createDatabase(@PathVariable String organizationId,
                                                                   @RequestBody SaveDatabaseDTO saveDatabaseDTO,
                                                                   @ResolveUserContext UserContext userContext) throws ValidationException {
        DatabaseDTO database = databaseService.createDatabase(organizationId, saveDatabaseDTO, userContext);
        return new ResponseEntity<>(APIResponse.build(database, false, "Database added successfully"), HttpStatus.CREATED);
    }

    /**
     * Every entity of the database with its columns, for diagrams.
     */
    @GetMapping("/{databaseId}/catalog")
    public ResponseEntity<APIResponse<List<EntityDTO>>> getCatalog(@PathVariable String organizationId,
                                                                  @PathVariable String databaseId,
                                                                  @ResolveUserContext UserContext userContext) {
        List<EntityDTO> entities = entityService.getDatabaseCatalog(organizationId, databaseId, userContext);
        return new ResponseEntity<>(APIResponse.build(entities, false, "Entities fetched successfully"), HttpStatus.OK);
    }
}
