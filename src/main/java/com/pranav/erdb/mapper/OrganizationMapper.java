package com.pranav.erdb.mapper;

import com.pranav.erdb.dto.organization.OrganizationDTO;
import com.pranav.erdb.dto.organization.OrganizationWithRoleDTO;
import com.pranav.erdb.entity.Organization;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface OrganizationMapper {

    OrganizationDTO toDTO(Organization entity);

    Organization toEntity(OrganizationDTO dto);

    Organization toEntity(OrganizationWithRoleDTO dto);
}