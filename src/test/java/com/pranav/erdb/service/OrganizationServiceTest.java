package com.pranav.erdb.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pranav.erdb.dto.organization.CreateOrganizationDTO;
import com.pranav.erdb.dto.organization.OrganizationWithRoleDTO;
import com.pranav.erdb.entity.Organization;
import com.pranav.erdb.entity.OrganizationUser;
import com.pranav.erdb.entity.User;
import com.pranav.erdb.entity.enums.UserRole;
import com.pranav.erdb.errors.ValidationException;
import com.pranav.erdb.mapper.OrganizationMapper;
import com.pranav.erdb.mapper.OrganizationMapperImpl;
import com.pranav.erdb.model.UserContext;
import com.pranav.erdb.repositories.OrganizationRepository;
import com.pranav.erdb.repositories.OrganizationUserRepository;
import com.pranav.erdb.validator.DataValidatorFactory;
import com.pranav.erdb.validator.organization.CreateOrganizationDataValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrganizationServiceTest {

    @Mock
    private OrganizationRepository organizationRepository;
    @Mock
    private OrganizationUserRepository organizationUserRepository;
    @Spy
    private OrganizationMapper organizationMapper = new OrganizationMapperImpl();
    @Mock
    private UserService userService;
    @Mock
    private DataValidatorFactory dataValidatorFactory;

    @InjectMocks
    private OrganizationService organizationService;

    private final UserContext userContext = UserContext.builder().userId("user-1").build();

    @BeforeEach
    void setUp() {
        when(dataValidatorFactory.getDataValidator(CreateOrganizationDTO.class))
                .thenReturn(new CreateOrganizationDataValidator());
    }

    @Test
    void create_ignoresClientSuppliedIdAndMakesCallerSuperAdmin() throws Exception {
        CreateOrganizationDTO dto = new ObjectMapper().readValue(
                "{\"id\":\"existing-org\",\"name\":\"  Acme  \",\"logo\":\" \",\"role\":\"USER\"}",
                CreateOrganizationDTO.class);
        User user = User.builder().email("john@example.com").build();
        when(userService.getUserById("user-1")).thenReturn(user);
        when(organizationRepository.save(any(Organization.class))).thenAnswer(invocation -> {
            Organization organization = invocation.getArgument(0);
            assertNull(organization.getId(), "client-supplied id must not reach the entity");
            organization.setId("new-org");
            return organization;
        });

        OrganizationWithRoleDTO result = organizationService.createOrganization(dto, userContext);

        assertEquals("new-org", result.getId());
        assertEquals("Acme", result.getName());
        assertNull(result.getLogo());
        assertEquals(UserRole.SUPER_ADMIN, result.getRole());

        ArgumentCaptor<OrganizationUser> captor = ArgumentCaptor.forClass(OrganizationUser.class);
        verify(organizationUserRepository).save(captor.capture());
        assertSame(user, captor.getValue().getUser());
        assertEquals(UserRole.SUPER_ADMIN, captor.getValue().getRole());
    }

    @Test
    void create_rejectsBlankName() {
        assertThrows(ValidationException.class, () ->
                organizationService.createOrganization(new CreateOrganizationDTO("   ", null), userContext));
        verify(organizationRepository, never()).save(any());
    }

    @Test
    void create_rejectsNameLongerThanFiftyCharacters() {
        assertThrows(ValidationException.class, () ->
                organizationService.createOrganization(new CreateOrganizationDTO("a".repeat(51), null), userContext));
        verify(organizationRepository, never()).save(any());
    }
}
