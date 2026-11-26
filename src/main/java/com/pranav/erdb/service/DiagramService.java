package com.pranav.erdb.service;

import com.pranav.erdb.dto.auth.ValidationResponse;
import com.pranav.erdb.dto.diagram.SaveDiagramDTO;
import com.pranav.erdb.dto.diagram.DiagramDTO;
import com.pranav.erdb.dto.diagram.DiagramSort;
import com.pranav.erdb.dto.diagram.DiagramSummaryDTO;
import com.pranav.erdb.entity.Database;
import com.pranav.erdb.entity.Diagram;
import com.pranav.erdb.entity.DiagramContent;
import com.pranav.erdb.entity.Organization;
import com.pranav.erdb.entity.enums.DiagramType;
import com.pranav.erdb.errors.ValidationException;
import com.pranav.erdb.mapper.DiagramMapper;
import com.pranav.erdb.model.UserContext;
import com.pranav.erdb.repositories.DatabaseRepository;
import com.pranav.erdb.repositories.DiagramContentRepository;
import com.pranav.erdb.repositories.DiagramRepository;
import com.pranav.erdb.repositories.OrganizationRepository;
import com.pranav.erdb.repositories.OrganizationUserRepository;
import com.pranav.erdb.utils.GeneralUtils;
import com.pranav.erdb.validator.DataValidatorFactory;
import com.pranav.erdb.validator.Validator;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

@Service
public class DiagramService {

    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;
    public static final int MAX_QUERY_LENGTH = 100;

    @Autowired
    private DiagramRepository diagramRepository;
    @Autowired
    private DiagramContentRepository diagramContentRepository;
    @Autowired
    private OrganizationRepository organizationRepository;
    @Autowired
    private OrganizationUserRepository organizationUserRepository;
    @Autowired
    private UserService userService;
    @Autowired
    private DiagramMapper diagramMapper;
    @Autowired
    private DataValidatorFactory dataValidatorFactory;
    @Autowired
    private DiagramQueryService diagramQueryService;
    @Autowired
    private DatabaseRepository databaseRepository;

    @Transactional
    public DiagramDTO createDiagram(String organizationId, SaveDiagramDTO saveDiagramDTO, UserContext userContext) throws ValidationException {
        Organization organization = getOrganizationForMember(organizationId, userContext);

        if (saveDiagramDTO.getType() == null) {
            saveDiagramDTO.setType(DiagramType.VISUAL);
        }
        validate(saveDiagramDTO, "Validation Error while creating diagram");
        Database database = saveDiagramDTO.getType() == DiagramType.VISUAL
                ? getDatabaseForNewDiagram(organizationId, saveDiagramDTO.getDatabaseId())
                : null;

        Diagram diagram = diagramRepository.save(Diagram.builder()
                .name(saveDiagramDTO.getName().trim())
                .description(normalizeDescription(saveDiagramDTO.getDescription()))
                .type(saveDiagramDTO.getType())
                .organization(organization)
                .database(database)
                .createdBy(userService.getUserById(userContext.getUserId()))
                .build());
        DiagramContent diagramContent = diagramContentRepository.save(DiagramContent.builder()
                .diagram(diagram)
                .content(saveDiagramDTO.getContent())
                .build());
        diagramQueryService.refreshQuery(diagram, diagramContent);
        // Flush so the inserts run now and the generated timestamps are in the response
        diagramRepository.flush();

        return toDTO(diagram, diagramContent);
    }

    @Transactional(readOnly = true)
    public DiagramDTO getDiagram(String organizationId, String diagramId, UserContext userContext) {
        getOrganizationForMember(organizationId, userContext);
        Diagram diagram = getDiagramInOrganization(diagramId, organizationId);
        return toDTO(diagram, getDiagramContent(diagramId));
    }

    /**
     * Replaces name, description and content. The stored type is kept and used for validation.
     */
    @Transactional
    public DiagramDTO updateDiagram(String organizationId, String diagramId, SaveDiagramDTO saveDiagramDTO, UserContext userContext) throws ValidationException {
        getOrganizationForMember(organizationId, userContext);
        Diagram diagram = getDiagramInOrganization(diagramId, organizationId);

        saveDiagramDTO.setType(diagram.getType());
        validate(saveDiagramDTO, "Validation Error while updating diagram");

        diagram.setName(saveDiagramDTO.getName().trim());
        diagram.setDescription(normalizeDescription(saveDiagramDTO.getDescription()));
        // A content-only save leaves the diagram row unchanged, so @UpdateTimestamp would not
        // fire; setting it keeps the list order (newest first) in line with the save.
        diagram.setUpdatedAt(new Timestamp(System.currentTimeMillis()));
        DiagramContent diagramContent = getDiagramContent(diagramId);
        diagramContent.setContent(saveDiagramDTO.getContent());
        diagramQueryService.refreshQuery(diagram, diagramContent);
        // Flush so the updates run now and the response carries the new timestamps
        diagramRepository.flush();

        return toDTO(diagram, diagramContent);
    }

    /**
     * Newest first. Page is 0-based; size is clamped to 1..MAX_PAGE_SIZE.
     */
    @Transactional(readOnly = true)
    public Page<DiagramSummaryDTO> getDiagrams(String organizationId, int page, int size, String query,
                                               DiagramSort sort, UserContext userContext) {
        getOrganizationForMember(organizationId, userContext);
        PageRequest pageRequest = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                (sort == null ? DiagramSort.UPDATED : sort).toSort());
        return diagramRepository.findSummariesByOrganizationId(organizationId, toNamePattern(query), pageRequest);
    }

    /**
     * Case-insensitive "name contains" pattern. LIKE wildcards in the search text are escaped,
     * so searching "100%" matches the literal text. No search text matches every name.
     */
    static String toNamePattern(String query) {
        return GeneralUtils.toContainsPattern(query, MAX_QUERY_LENGTH);
    }

    /**
     * Non-members get the same 404 as a missing organization, so they cannot probe which ids exist.
     */
    private Organization getOrganizationForMember(String organizationId, UserContext userContext) {
        if (!organizationUserRepository.existsByUser_IdAndOrganization_Id(userContext.getUserId(), organizationId)) {
            throw new EntityNotFoundException("Organization not found");
        }
        return organizationRepository.getReferenceById(organizationId);
    }

    /**
     * A diagram from another organization gets the same 404 as a missing one.
     */
    private Diagram getDiagramInOrganization(String diagramId, String organizationId) {
        return diagramRepository.findByIdAndOrganization_Id(diagramId, organizationId)
                .orElseThrow(() -> new EntityNotFoundException("Diagram not found"));
    }

    /**
     * A database of another organization is reported like a missing one.
     */
    private Database getDatabaseForNewDiagram(String organizationId, String databaseId) throws ValidationException {
        Optional<Database> database = databaseId == null || databaseId.isBlank()
                ? Optional.empty()
                : databaseRepository.findByIdAndOrganization_Id(databaseId, organizationId);
        if (database.isEmpty()) {
            throw new ValidationException("Validation Error while creating diagram", ValidationResponse.builder()
                    .messages(List.of(ValidationResponse.ValidationMessage.builder()
                            .key("databaseId")
                            .message("Choose a database for this diagram")
                            .build()))
                    .build());
        }
        return database.get();
    }

    private DiagramContent getDiagramContent(String diagramId) {
        return diagramContentRepository.findById(diagramId)
                .orElseThrow(() -> new EntityNotFoundException("Diagram not found"));
    }

    private void validate(SaveDiagramDTO saveDiagramDTO, String errorMessage) throws ValidationException {
        Validator<SaveDiagramDTO> validator = dataValidatorFactory.getDataValidator(SaveDiagramDTO.class);
        ValidationResponse validationResponse = validator.validate(saveDiagramDTO);
        if (!GeneralUtils.isEmpty(validationResponse.getMessages())) {
            throw new ValidationException(errorMessage, validationResponse);
        }
    }

    private DiagramDTO toDTO(Diagram diagram, DiagramContent content) {
        DiagramDTO dto = diagramMapper.toDTO(diagram, content.getContent());
        dto.setValidationErrors(diagramQueryService.getValidationErrors(content));
        dto.setQueries(diagramQueryService.getQueries(diagram.getId()));
        return dto;
    }

    private String normalizeDescription(String description) {
        return description == null || description.isBlank() ? null : description.trim();
    }
}
