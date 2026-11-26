package com.pranav.erdb.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.pranav.erdb.dto.diagram.SaveDiagramDTO;
import com.pranav.erdb.dto.diagram.DiagramDTO;
import com.pranav.erdb.dto.diagram.DiagramSort;
import com.pranav.erdb.entity.Database;
import com.pranav.erdb.entity.Diagram;
import com.pranav.erdb.entity.DiagramContent;
import com.pranav.erdb.entity.Organization;
import com.pranav.erdb.entity.User;
import com.pranav.erdb.entity.enums.DiagramType;
import com.pranav.erdb.errors.ValidationException;
import com.pranav.erdb.mapper.DiagramMapper;
import com.pranav.erdb.mapper.DiagramMapperImpl;
import com.pranav.erdb.model.UserContext;
import com.pranav.erdb.repositories.DatabaseRepository;
import com.pranav.erdb.repositories.DiagramContentRepository;
import com.pranav.erdb.repositories.DiagramRepository;
import com.pranav.erdb.repositories.OrganizationRepository;
import com.pranav.erdb.repositories.OrganizationUserRepository;
import com.pranav.erdb.validator.DataValidatorFactory;
import com.pranav.erdb.validator.diagram.SaveDiagramDataValidator;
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

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DiagramServiceTest {

    private static final String ORG_ID = "org-1";
    private static final String DIAGRAM_ID = "diagram-1";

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
    @Mock
    private DiagramQueryService diagramQueryService;
    @Mock
    private DatabaseRepository databaseRepository;

    @InjectMocks
    private DiagramService diagramService;

    @Test
    void create_savesDiagramAndContentWithServerSideOrganizationAndCreator() throws Exception {
        SaveDiagramDTO dto = objectMapper.readValue("""
                {"id":"client-id","organizationId":"other-org","createdBy":"someone",
                 "name":"  Orders  ","description":"  ","databaseId":"db-1","content":{"nodes":[],"edges":[]}}
                """, SaveDiagramDTO.class);
        Organization organization = Organization.builder().id(ORG_ID).build();
        Database database = Database.builder().id("db-1").name("Main DB").build();
        when(databaseRepository.findByIdAndOrganization_Id("db-1", ORG_ID)).thenReturn(Optional.of(database));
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
        when(diagramContentRepository.save(any(DiagramContent.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DiagramDTO result = diagramService.createDiagram(ORG_ID, dto, userContext);

        assertEquals("new-diagram", result.getId());
        assertEquals("Orders", result.getName());
        assertNull(result.getDescription());
        assertEquals(DiagramType.VISUAL, result.getType());
        assertEquals("John Doe", result.getCreatedByName());
        assertEquals("db-1", result.getDatabaseId());
        assertEquals("Main DB", result.getDatabaseName());
        assertTrue(result.getContent().path("nodes").isArray());

        ArgumentCaptor<Diagram> diagramCaptor = ArgumentCaptor.forClass(Diagram.class);
        verify(diagramRepository).save(diagramCaptor.capture());
        assertSame(organization, diagramCaptor.getValue().getOrganization());
        assertSame(user, diagramCaptor.getValue().getCreatedBy());

        ArgumentCaptor<DiagramContent> contentCaptor = ArgumentCaptor.forClass(DiagramContent.class);
        verify(diagramContentRepository).save(contentCaptor.capture());
        verify(diagramQueryService).refreshQuery(diagramCaptor.getValue(), contentCaptor.getValue());
        verify(diagramRepository).flush();
        assertSame(diagramCaptor.getValue(), contentCaptor.getValue().getDiagram());
    }

    @Test
    void create_visualDiagramNeedsADatabaseOfTheOrganization() {
        givenMember(true);
        givenValidator();
        when(organizationRepository.getReferenceById(ORG_ID)).thenReturn(Organization.builder().id(ORG_ID).build());
        when(databaseRepository.findByIdAndOrganization_Id("other-db", ORG_ID)).thenReturn(Optional.empty());

        for (String databaseId : new String[]{null, "other-db"}) {
            ObjectNode content = objectMapper.createObjectNode();
            content.putArray("nodes");
            content.putArray("edges");
            assertThrows(ValidationException.class, () -> diagramService.createDiagram(ORG_ID,
                    SaveDiagramDTO.builder().name("Orders").databaseId(databaseId).content(content).build(),
                    userContext));
        }
        verify(databaseRepository).findByIdAndOrganization_Id("other-db", ORG_ID);
        verifyNoInteractions(diagramRepository, diagramContentRepository);
    }

    @Test
    void create_rejectsNonMemberBeforeSavingAnything() {
        givenMember(false);

        assertThrows(EntityNotFoundException.class, () -> diagramService.createDiagram(ORG_ID,
                SaveDiagramDTO.builder().name("Orders").content(objectMapper.createObjectNode()).build(), userContext));
        verifyNoInteractions(diagramRepository, diagramContentRepository);
    }

    @Test
    void create_rejectsInvalidContentWithoutSaving() {
        givenMember(true);
        givenValidator();
        when(organizationRepository.getReferenceById(ORG_ID)).thenReturn(Organization.builder().id(ORG_ID).build());

        assertThrows(ValidationException.class, () -> diagramService.createDiagram(ORG_ID,
                SaveDiagramDTO.builder().name("Orders").content(objectMapper.createObjectNode()).build(), userContext));
        verifyNoInteractions(diagramRepository, diagramContentRepository);
    }

    @Test
    void list_rejectsNonMember() {
        givenMember(false);

        assertThrows(EntityNotFoundException.class, () -> diagramService.getDiagrams(ORG_ID, 0, 20, null, null, userContext));
        verifyNoInteractions(diagramRepository);
    }

    @Test
    void list_clampsPagingAndSortsNewestFirstByDefault() {
        givenMember(true);
        when(diagramRepository.findSummariesByOrganizationId(eq(ORG_ID), anyString(), any(Pageable.class))).thenReturn(Page.empty());

        diagramService.getDiagrams(ORG_ID, -3, 500, null, null, userContext);
        diagramService.getDiagrams(ORG_ID, 2, 0, null, null, userContext);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(diagramRepository, times(2)).findSummariesByOrganizationId(eq(ORG_ID), eq("%"), captor.capture());
        List<Pageable> pageables = captor.getAllValues();
        assertEquals(0, pageables.get(0).getPageNumber());
        assertEquals(DiagramService.MAX_PAGE_SIZE, pageables.get(0).getPageSize());
        assertEquals(2, pageables.get(1).getPageNumber());
        assertEquals(1, pageables.get(1).getPageSize());
        assertEquals(Sort.Direction.DESC, pageables.get(0).getSort().getOrderFor("updatedAt").getDirection());
    }

    @Test
    void list_passesSearchPatternAndChosenSort() {
        givenMember(true);
        when(diagramRepository.findSummariesByOrganizationId(eq(ORG_ID), anyString(), any(Pageable.class))).thenReturn(Page.empty());

        diagramService.getDiagrams(ORG_ID, 0, 20, " Order ", DiagramSort.NAME, userContext);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(diagramRepository).findSummariesByOrganizationId(eq(ORG_ID), eq("%order%"), captor.capture());
        Sort.Order order = captor.getValue().getSort().getOrderFor("name");
        assertEquals(Sort.Direction.ASC, order.getDirection());
        assertTrue(order.isIgnoreCase());
    }

    @Test
    void namePattern_matchesAllWithoutSearchAndEscapesWildcards() {
        assertEquals("%", DiagramService.toNamePattern(null));
        assertEquals("%", DiagramService.toNamePattern("   "));
        assertEquals("%order%", DiagramService.toNamePattern("Order"));
        assertEquals("%100\\%\\_x\\\\y%", DiagramService.toNamePattern("100%_x\\y"));
        assertEquals(DiagramService.MAX_QUERY_LENGTH + 2, DiagramService.toNamePattern("a".repeat(150)).length());
    }

    @Test
    void sortOptions_mapToFieldAndDirection() {
        assertEquals(Sort.Direction.DESC, DiagramSort.UPDATED.toSort().getOrderFor("updatedAt").getDirection());
        assertEquals(Sort.Direction.ASC, DiagramSort.NAME.toSort().getOrderFor("name").getDirection());
        assertEquals(Sort.Direction.DESC, DiagramSort.CREATED.toSort().getOrderFor("createdAt").getDirection());
    }

    @Test
    void get_returnsDiagramWithContent() {
        givenMember(true);
        Diagram diagram = existingDiagram();
        when(diagramRepository.findByIdAndOrganization_Id(DIAGRAM_ID, ORG_ID)).thenReturn(Optional.of(diagram));
        when(diagramContentRepository.findById(DIAGRAM_ID)).thenReturn(Optional.of(
                DiagramContent.builder().diagram(diagram).content(visualContent(1)).build()));

        DiagramDTO result = diagramService.getDiagram(ORG_ID, DIAGRAM_ID, userContext);

        assertEquals("Orders", result.getName());
        assertEquals("John Doe", result.getCreatedByName());
        assertEquals(1, result.getContent().path("nodes").size());
    }

    @Test
    void get_rejectsNonMember() {
        givenMember(false);

        assertThrows(EntityNotFoundException.class, () -> diagramService.getDiagram(ORG_ID, DIAGRAM_ID, userContext));
        verifyNoInteractions(diagramRepository, diagramContentRepository);
    }

    @Test
    void get_rejectsDiagramFromAnotherOrganization() {
        givenMember(true);
        when(diagramRepository.findByIdAndOrganization_Id(DIAGRAM_ID, ORG_ID)).thenReturn(Optional.empty());

        EntityNotFoundException e = assertThrows(EntityNotFoundException.class,
                () -> diagramService.getDiagram(ORG_ID, DIAGRAM_ID, userContext));
        assertEquals("Diagram not found", e.getMessage());
        verifyNoInteractions(diagramContentRepository);
    }

    @Test
    void update_replacesFieldsKeepsTypeAndBumpsUpdatedAt() throws Exception {
        givenMember(true);
        givenValidator();
        Diagram diagram = existingDiagram();
        Timestamp before = diagram.getUpdatedAt();
        DiagramContent content = DiagramContent.builder().diagram(diagram).content(visualContent(0)).build();
        when(diagramRepository.findByIdAndOrganization_Id(DIAGRAM_ID, ORG_ID)).thenReturn(Optional.of(diagram));
        when(diagramContentRepository.findById(DIAGRAM_ID)).thenReturn(Optional.of(content));

        DiagramDTO result = diagramService.updateDiagram(ORG_ID, DIAGRAM_ID, SaveDiagramDTO.builder()
                .name("  Orders v2 ")
                .description("  Updated  ")
                .content(visualContent(2))
                .build(), userContext);

        assertEquals("Orders v2", diagram.getName());
        assertEquals("Updated", diagram.getDescription());
        assertEquals(DiagramType.VISUAL, diagram.getType());
        assertTrue(diagram.getUpdatedAt().after(before), "content-only saves must still move the diagram up the list");
        assertEquals(2, content.getContent().path("nodes").size());
        assertEquals(2, result.getContent().path("nodes").size());
        verify(diagramRepository).flush();
    }

    @Test
    void update_validatesAgainstStoredTypeWithoutChangingAnything() {
        givenMember(true);
        givenValidator();
        Diagram diagram = existingDiagram();
        when(diagramRepository.findByIdAndOrganization_Id(DIAGRAM_ID, ORG_ID)).thenReturn(Optional.of(diagram));

        assertThrows(ValidationException.class, () -> diagramService.updateDiagram(ORG_ID, DIAGRAM_ID,
                SaveDiagramDTO.builder().name("Orders v2").content(objectMapper.createObjectNode()).build(), userContext));
        assertEquals("Orders", diagram.getName());
        verifyNoInteractions(diagramContentRepository);
    }

    @Test
    void update_rejectsDiagramFromAnotherOrganization() {
        givenMember(true);
        when(diagramRepository.findByIdAndOrganization_Id(DIAGRAM_ID, ORG_ID)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> diagramService.updateDiagram(ORG_ID, DIAGRAM_ID,
                SaveDiagramDTO.builder().name("Orders").content(visualContent(0)).build(), userContext));
        verifyNoInteractions(diagramContentRepository);
    }

    private Diagram existingDiagram() {
        return Diagram.builder()
                .id(DIAGRAM_ID)
                .name("Orders")
                .type(DiagramType.VISUAL)
                .createdBy(User.builder().name("John Doe").build())
                .updatedAt(new Timestamp(System.currentTimeMillis() - 60_000))
                .build();
    }

    private ObjectNode visualContent(int nodeCount) {
        ObjectNode content = objectMapper.createObjectNode();
        ArrayNode nodes = content.putArray("nodes");
        for (int i = 0; i < nodeCount; i++) {
            nodes.addObject().put("id", "node-" + i);
        }
        content.putArray("edges");
        return content;
    }

    private void givenMember(boolean isMember) {
        when(organizationUserRepository.existsByUser_IdAndOrganization_Id("user-1", ORG_ID)).thenReturn(isMember);
    }

    private void givenValidator() {
        when(dataValidatorFactory.getDataValidator(SaveDiagramDTO.class))
                .thenReturn(new SaveDiagramDataValidator(List.of(new VisualDiagramContentValidator())));
    }
}
