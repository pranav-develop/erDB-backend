package com.pranav.erdb.controller.v1;

import com.pranav.erdb.configs.ResolveUserContext;
import com.pranav.erdb.controller.ControllerRoutes;
import com.pranav.erdb.dto.entity.EntityDTO;
import com.pranav.erdb.dto.entity.EntitySort;
import com.pranav.erdb.dto.entity.EntitySummaryDTO;
import com.pranav.erdb.dto.response.APIResponse;
import com.pranav.erdb.dto.response.PaginatedAPIResponse;
import com.pranav.erdb.entity.enums.EntityOrigin;
import com.pranav.erdb.model.UserContext;
import com.pranav.erdb.service.EntityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(ControllerRoutes.PRIVATE_ROUTE_V1 + "/organization/{organizationId}/entity")
public class EntityController {

    @Autowired
    private EntityService entityService;

    @GetMapping
    public ResponseEntity<PaginatedAPIResponse<EntitySummaryDTO>> getEntities(@PathVariable String organizationId,
                                                                           @RequestParam(required = false) String databaseId,
                                                                           @RequestParam(required = false) EntityOrigin origin,
                                                                           @RequestParam(required = false) String q,
                                                                           @RequestParam(defaultValue = "UPDATED") EntitySort sort,
                                                                           @RequestParam(defaultValue = "0") int page,
                                                                           @RequestParam(defaultValue = "" + EntityService.DEFAULT_PAGE_SIZE) int size,
                                                                           @ResolveUserContext UserContext userContext) {
        Page<EntitySummaryDTO> entities = entityService.getEntities(organizationId, databaseId, origin, q, sort,
                page, size, userContext);
        return new ResponseEntity<>(PaginatedAPIResponse.build(entities.getContent(), false, "Entities fetched successfully",
                entities.getNumber(), (int) entities.getTotalElements(), entities.getSize()), HttpStatus.OK);
    }

    @GetMapping("/{entityId}")
    public ResponseEntity<APIResponse<EntityDTO>> getEntity(@PathVariable String organizationId,
                                                            @PathVariable String entityId,
                                                            @ResolveUserContext UserContext userContext) {
        EntityDTO entity = entityService.getEntity(organizationId, entityId, userContext);
        return new ResponseEntity<>(APIResponse.build(entity, false, "Entity fetched successfully"), HttpStatus.OK);
    }
}
