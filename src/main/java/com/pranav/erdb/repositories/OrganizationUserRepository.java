package com.pranav.erdb.repositories;

import com.pranav.erdb.entity.OrganizationUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrganizationUserRepository extends JpaRepository<OrganizationUser, String> {
    List<OrganizationUser> findAllByUser_Id(String userId);

    boolean existsByUser_IdAndOrganization_Id(String userId, String organizationId);
}
