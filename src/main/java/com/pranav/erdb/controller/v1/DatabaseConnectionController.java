package com.pranav.erdb.controller.v1;

import com.pranav.erdb.configs.ResolveUserContext;
import com.pranav.erdb.controller.ControllerRoutes;
import com.pranav.erdb.dto.connection.ConnectionDTO;
import com.pranav.erdb.dto.connection.ConnectionTestResultDTO;
import com.pranav.erdb.dto.connection.SaveConnectionDTO;
import com.pranav.erdb.dto.response.APIResponse;
import com.pranav.erdb.errors.ValidationException;
import com.pranav.erdb.model.UserContext;
import com.pranav.erdb.service.DatabaseConnectionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(ControllerRoutes.PRIVATE_ROUTE_V1 + "/organization/{organizationId}/database/{databaseId}/connection")
public class DatabaseConnectionController {

    @Autowired
    private DatabaseConnectionService databaseConnectionService;

    @GetMapping
    public ResponseEntity<APIResponse<ConnectionDTO>> getConnection(@PathVariable String organizationId,
                                                                    @PathVariable String databaseId,
                                                                    @ResolveUserContext UserContext userContext) {
        ConnectionDTO connection = databaseConnectionService.getConnection(organizationId, databaseId, userContext);
        return new ResponseEntity<>(APIResponse.build(connection, false, "Connection fetched successfully"), HttpStatus.OK);
    }

    @PutMapping
    public ResponseEntity<APIResponse<ConnectionDTO>> saveConnection(@PathVariable String organizationId,
                                                                     @PathVariable String databaseId,
                                                                     @RequestBody SaveConnectionDTO saveConnectionDTO,
                                                                     @ResolveUserContext UserContext userContext)
            throws ValidationException {
        ConnectionDTO connection = databaseConnectionService.saveConnection(organizationId, databaseId,
                saveConnectionDTO, userContext);
        return new ResponseEntity<>(APIResponse.build(connection, false, "Connection saved successfully"), HttpStatus.OK);
    }

    /**
     * Without a body, tests the saved details and records the result; with one, tests those details only.
     * A failed connection is still a 200; the result says what went wrong.
     */
    @PostMapping("/test")
    public ResponseEntity<APIResponse<ConnectionTestResultDTO>> testConnection(
            @PathVariable String organizationId,
            @PathVariable String databaseId,
            @RequestBody(required = false) SaveConnectionDTO unsavedDetails,
            @ResolveUserContext UserContext userContext) throws ValidationException {
        ConnectionTestResultDTO result = databaseConnectionService.testConnection(organizationId, databaseId,
                unsavedDetails, userContext);
        return new ResponseEntity<>(APIResponse.build(result, false, "Connection tested"), HttpStatus.OK);
    }
}
