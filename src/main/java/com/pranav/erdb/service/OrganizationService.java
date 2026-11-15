package com.pranav.erdb.service;

import com.pranav.erdb.dto.auth.ValidationResponse;
import com.pranav.erdb.dto.organization.CreateOrganizationDTO;
import com.pranav.erdb.dto.organization.OrganizationWithRoleDTO;
import com.pranav.erdb.entity.Organization;
import com.pranav.erdb.entity.OrganizationUser;
import com.pranav.erdb.entity.User;
import com.pranav.erdb.entity.enums.UserRole;
import com.pranav.erdb.errors.ValidationException;
import com.pranav.erdb.mapper.OrganizationMapper;
import com.pranav.erdb.model.UserContext;
import com.pranav.erdb.repositories.OrganizationRepository;
import com.pranav.erdb.repositories.OrganizationUserRepository;
import com.pranav.erdb.utils.GeneralUtils;
import com.pranav.erdb.validator.DataValidatorFactory;
import com.pranav.erdb.validator.Validator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class OrganizationService {

    @Autowired
    private OrganizationRepository organizationRepository;

    @Autowired
    private OrganizationUserRepository organizationUserRepository;

    @Autowired
    private OrganizationMapper organizationMapper;
    @Autowired
    private UserService userService;
    @Autowired
    private DataValidatorFactory dataValidatorFactory;

    public List<OrganizationWithRoleDTO> getOrganizationsForUserId(UserContext userContext) {
        List<OrganizationUser> organizationUsersList = organizationUserRepository.findAllByUser_Id(userContext.getUserId());
        List<OrganizationWithRoleDTO> organizationDTOList = new ArrayList<>();
        for (OrganizationUser organizationUser : organizationUsersList) {
            organizationDTOList.add(OrganizationWithRoleDTO.builder()
                    .role(organizationUser.getRole())
                    .id(organizationUser.getOrganization().getId())
                    .name(organizationUser.getOrganization().getName())
                    .logo(organizationUser.getOrganization().getLogo())
                    .build());
        }
        return organizationDTOList;
    }

    @Transactional
    public OrganizationWithRoleDTO createOrganization(CreateOrganizationDTO createOrganizationDTO, UserContext userContext) throws ValidationException {
        Validator<CreateOrganizationDTO> validator = dataValidatorFactory.getDataValidator(CreateOrganizationDTO.class);
        ValidationResponse validationResponse = validator.validate(createOrganizationDTO);
        if (!GeneralUtils.isEmpty(validationResponse.getMessages())) {
            throw new ValidationException("Validation Error while creating organization", validationResponse);
        }
        createOrganizationDTO.setName(createOrganizationDTO.getName().trim());
        createOrganizationDTO.setLogo(GeneralUtils.isEmpty(createOrganizationDTO.getLogo()) || createOrganizationDTO.getLogo().isBlank()
                ? null : createOrganizationDTO.getLogo().trim());

        User user = userService.getUserById(userContext.getUserId());
        Organization organization = organizationMapper.toEntity(createOrganizationDTO);
        organization = organizationRepository.save(organization);
        OrganizationUser organizationUser = OrganizationUser.builder()
                .role(UserRole.SUPER_ADMIN).organization(organization).user(user).build();
        organizationUserRepository.save(organizationUser);
        return OrganizationWithRoleDTO.builder()
                .id(organization.getId())
                .name(organization.getName())
                .logo(organization.getLogo())
                .role(organizationUser.getRole())
                .build();
    }
}
