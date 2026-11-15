package com.pranav.erdb.controller.v1;

import com.pranav.erdb.controller.ControllerRoutes;
import com.pranav.erdb.dto.organization.OrganizationDTO;
import com.pranav.erdb.dto.organization.OrganizationWithRoleDTO;
import com.pranav.erdb.dto.response.APIResponse;
import com.pranav.erdb.model.UserContext;
import com.pranav.erdb.service.OrganizationService;
import com.pranav.erdb.utils.Constants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(ControllerRoutes.PRIVATE_ROUTE_V1 + "/organization")
public class OrganizationController {

    @Autowired
    private OrganizationService organizationService;

    @GetMapping("/user")
    public ResponseEntity<APIResponse<List<OrganizationWithRoleDTO>>> getOrganizationsForUser( @RequestAttribute(Constants.USER_CONTEXT_HEADER) UserContext userContext) {
        List<OrganizationWithRoleDTO> userOrganizationsWithRole = organizationService.getOrganizationsForUserId(userContext);
        return new ResponseEntity<>(APIResponse.build(userOrganizationsWithRole,false, "Organizations Fetched successfully"), HttpStatus.OK);
    }

    @PostMapping
    public ResponseEntity<APIResponse<OrganizationDTO>> createOrganization(@RequestBody OrganizationWithRoleDTO organizationWithRoleDTO,
                                                                                         @RequestAttribute(Constants.USER_CONTEXT_HEADER) UserContext userContext) {
        OrganizationDTO organization = organizationService.createOrganization(organizationWithRoleDTO, userContext);
        return new ResponseEntity<>(APIResponse.build(organization, false, "Organization Created successfully"), HttpStatus.OK);
    }
}
