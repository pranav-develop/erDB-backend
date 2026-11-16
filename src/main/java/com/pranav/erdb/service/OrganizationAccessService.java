package com.pranav.erdb.service;

import com.pranav.erdb.entity.Organization;
import com.pranav.erdb.model.UserContext;
import com.pranav.erdb.repositories.OrganizationRepository;
import com.pranav.erdb.repositories.OrganizationUserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Membership check for organization-scoped resources.
 */
@Service
public class OrganizationAccessService {

    @Autowired
    private OrganizationRepository organizationRepository;
    @Autowired
    private OrganizationUserRepository organizationUserRepository;

    /**
     * Non-members get the same 404 as a missing organization, so they cannot probe which ids exist.
     *
     * @return a reference to the organization (not loaded)
     */
    public Organization getOrganizationForMember(String organizationId, UserContext userContext) {
        if (!organizationUserRepository.existsByUser_IdAndOrganization_Id(userContext.getUserId(), organizationId)) {
            throw new EntityNotFoundException("Organization not found");
        }
        return organizationRepository.getReferenceById(organizationId);
    }
}
