package com.pranav.erdb.controller.v1;

import com.pranav.erdb.configs.ResolveUserContext;
import com.pranav.erdb.controller.ControllerRoutes;
import com.pranav.erdb.dto.database.DatabaseDTO;
import com.pranav.erdb.dto.database.SaveDatabaseDTO;
import com.pranav.erdb.dto.response.APIResponse;
import com.pranav.erdb.errors.ValidationException;
import com.pranav.erdb.model.UserContext;
import com.pranav.erdb.service.DatabaseService;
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
}
