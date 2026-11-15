package com.pranav.erdb.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pranav.erdb.dto.diagram.CreateDiagramDTO;
import com.pranav.erdb.dto.diagram.DiagramDTO;
import com.pranav.erdb.entity.Diagram;
import com.pranav.erdb.entity.DiagramContent;
import com.pranav.erdb.entity.Organization;
import com.pranav.erdb.entity.User;
import com.pranav.erdb.entity.enums.DiagramType;
import com.pranav.erdb.errors.ValidationException;
import com.pranav.erdb.mapper.DiagramMapper;
import com.pranav.erdb.mapper.DiagramMapperImpl;
import com.pranav.erdb.model.UserContext;
import com.pranav.erdb.repositories.DiagramContentRepository;
import com.pranav.erdb.repositories.DiagramRepository;
import com.pranav.erdb.repositories.OrganizationRepository;
import com.pranav.erdb.repositories.OrganizationUserRepository;
import com.pranav.erdb.validator.DataValidatorFactory;
import com.pranav.erdb.validator.diagram.CreateDiagramDataValidator;
import com.pranav.erdb.validator.diagram.VisualDiagramContentValidator;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DiagramServiceTest {

    private static final String ORG_ID = "org-1";

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final UserContext userContext = UserContext.builder().userId("user-1").build();

    @Mock
    private DiagramRepository diagramRepository;
    @Mock
    private DiagramContentRepository diagramContentRepository;
    @Mock
    private OrganizationRepository organizationRepository;
    @Mock
    private OrganizationUserRepository organizationUserRepository;
    @Mock
    private UserService userService;
    @Spy
    private DiagramMapper diagramMapper = new DiagramMapperImpl();
    @Mock
    private DataValidatorFactory dataValidatorFactory;

    @InjectMocks
    private DiagramService diagramService;

    @Test
    void create_savesDiagramAndContentWithServerSideOrganizationAndCreator() throws Exception {
        CreateDiagramDTO dto = objectMapper.readValue("""
                {"id":"client-id","organizationId":"other-org","createdBy":"someone",
                 "name":"  Orders  ","description":"  ","content":{"nodes":[],"edges":[]}}
                """, CreateDiagramDTO.class);
        Organization organization = Organization.builder().id(ORG_ID).build();
        User user = User.builder().name("John Doe").build();
        givenMember(true);
        givenValidator();
        when(organizationRepository.getReferenceById(ORG_ID)).thenReturn(organization);
        when(userService.getUserById("user-1")).thenReturn(user);
        when(diagramRepository.save(any(Diagram.class))).thenAnswer(invocation -> {
            Diagram diagram = invocation.getArgument(0);
            assertNull(diagram.getId(), "client-supplied id must not reach the entity");
            diagram.setId("new-diagram");
            return diagram;
        });
        when(diagramContentRepository.saveAndFlush(any(DiagramContent.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DiagramDTO result = diagramService.createDiagram(ORG_ID, dto, userContext);

        assertEquals("new-diagram", result.getId());
        assertEquals("Orders", result.getName());
        assertNull(result.getDescription());
        assertEquals(DiagramType.VISUAL, result.getType());
        assertEquals("John Doe", result.getCreatedByName());
        assertTrue(result.getContent().path("nodes").isArray());

        ArgumentCaptor<Diagram> diagramCaptor = ArgumentCaptor.forClass(Diagram.class);
        verify(diagramRepository).save(diagramCaptor.capture());
        assertSame(organization, diagramCaptor.getValue().getOrganization());
        assertSame(user, diagramCaptor.getValue().getCreatedBy());

        ArgumentCaptor<DiagramContent> contentCaptor = ArgumentCaptor.forClass(DiagramContent.class);
        verify(diagramContentRepository).saveAndFlush(contentCaptor.capture());
        assertSame(diagramCaptor.getValue(), contentCaptor.getValue().getDiagram());
    }

    @Test
    void create_rejectsNonMemberBeforeSavingAnything() {
        givenMember(false);

        assertThrows(EntityNotFoundException.class, () -> diagramService.createDiagram(ORG_ID,
                CreateDiagramDTO.builder().name("Orders").content(objectMapper.createObjectNode()).build(), userContext));
        verifyNoInteractions(diagramRepository, diagramContentRepository);
    }

    @Test
    void create_rejectsInvalidContentWithoutSaving() {
        givenMember(true);
        givenValidator();
        when(organizationRepository.getReferenceById(ORG_ID)).thenReturn(Organization.builder().id(ORG_ID).build());

        assertThrows(ValidationException.class, () -> diagramService.createDiagram(ORG_ID,
                CreateDiagramDTO.builder().name("Orders").content(objectMapper.createObjectNode()).build(), userContext));
        verifyNoInteractions(diagramRepository, diagramContentRepository);
    }

    @Test
    void list_rejectsNonMember() {
        givenMember(false);

        assertThrows(EntityNotFoundException.class, () -> diagramService.getDiagrams(ORG_ID, 0, 20, userContext));
        verifyNoInteractions(diagramRepository);
    }

    @Test
    void list_clampsPagingAndSortsNewestFirst() {
        givenMember(true);
        when(diagramRepository.findSummariesByOrganizationId(eq(ORG_ID), any(Pageable.class))).thenReturn(Page.empty());

        diagramService.getDiagrams(ORG_ID, -3, 500, userContext);
        diagramService.getDiagrams(ORG_ID, 2, 0, userContext);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(diagramRepository, times(2)).findSummariesByOrganizationId(eq(ORG_ID), captor.capture());
        List<Pageable> pageables = captor.getAllValues();
        assertEquals(0, pageables.get(0).getPageNumber());
        assertEquals(DiagramService.MAX_PAGE_SIZE, pageables.get(0).getPageSize());
        assertEquals(2, pageables.get(1).getPageNumber());
        assertEquals(1, pageables.get(1).getPageSize());
        assertEquals(Sort.Direction.DESC, pageables.get(0).getSort().getOrderFor("updatedAt").getDirection());
    }

    private void givenMember(boolean isMember) {
        when(organizationUserRepository.existsByUser_IdAndOrganization_Id("user-1", ORG_ID)).thenReturn(isMember);
    }

    private void givenValidator() {
        when(dataValidatorFactory.getDataValidator(CreateDiagramDTO.class))
                .thenReturn(new CreateDiagramDataValidator(List.of(new VisualDiagramContentValidator())));
    }
}
