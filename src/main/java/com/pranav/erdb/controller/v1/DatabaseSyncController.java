package com.pranav.erdb.controller.v1;

import com.pranav.erdb.configs.ResolveUserContext;
import com.pranav.erdb.controller.ControllerRoutes;
import com.pranav.erdb.dto.response.APIResponse;
import com.pranav.erdb.dto.sync.DatabaseSyncDTO;
import com.pranav.erdb.dto.sync.SaveSyncSchemasDTO;
import com.pranav.erdb.dto.sync.SchemaDTO;
import com.pranav.erdb.errors.ValidationException;
import com.pranav.erdb.model.UserContext;
import com.pranav.erdb.service.DatabaseSyncService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(ControllerRoutes.PRIVATE_ROUTE_V1 + "/organization/{organizationId}/database/{databaseId}")
public class DatabaseSyncController {

    @Autowired
    private DatabaseSyncService databaseSyncService;

    /**
     * Read live from the database; a 502 says why it couldn't be read.
     */
    @GetMapping("/schemas")
    public ResponseEntity<APIResponse<List<SchemaDTO>>> getSchemas(@PathVariable String organizationId,
                                                                   @PathVariable String databaseId,
                                                                   @ResolveUserContext UserContext userContext) {
        List<SchemaDTO> schemas = databaseSyncService.getSchemas(organizationId, databaseId, userContext);
        return new ResponseEntity<>(APIResponse.build(schemas, false, "Schemas fetched successfully"), HttpStatus.OK);
    }

    @GetMapping("/sync")
    public ResponseEntity<APIResponse<DatabaseSyncDTO>> getSync(@PathVariable String organizationId,
                                                                @PathVariable String databaseId,
                                                                @ResolveUserContext UserContext userContext) {
        DatabaseSyncDTO sync = databaseSyncService.getSync(organizationId, databaseId, userContext);
        return new ResponseEntity<>(APIResponse.build(sync, false, "Sync fetched successfully"), HttpStatus.OK);
    }

    @PutMapping("/sync/schemas")
    public ResponseEntity<APIResponse<DatabaseSyncDTO>> saveSchemas(@PathVariable String organizationId,
                                                                    @PathVariable String databaseId,
                                                                    @RequestBody SaveSyncSchemasDTO saveSyncSchemasDTO,
                                                                    @ResolveUserContext UserContext userContext)
            throws ValidationException {
        DatabaseSyncDTO sync = databaseSyncService.saveSchemas(organizationId, databaseId, saveSyncSchemasDTO,
                userContext);
        return new ResponseEntity<>(APIResponse.build(sync, false, "Sync schemas saved successfully"), HttpStatus.OK);
    }

    /**
     * Runs a sync now. A database that couldn't be read is still a 200; the last run says why.
     */
    @PostMapping("/sync")
    public ResponseEntity<APIResponse<DatabaseSyncDTO>> sync(@PathVariable String organizationId,
                                                             @PathVariable String databaseId,
                                                             @ResolveUserContext UserContext userContext)
            throws ValidationException {
        DatabaseSyncDTO sync = databaseSyncService.sync(organizationId, databaseId, userContext);
        return new ResponseEntity<>(APIResponse.build(sync, false, "Sync finished"), HttpStatus.OK);
    }
}
