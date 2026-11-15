package com.pranav.erdb.service;

import com.pranav.erdb.dto.auth.ValidationResponse;
import com.pranav.erdb.dto.diagram.CreateDiagramDTO;
import com.pranav.erdb.dto.diagram.DiagramDTO;
import com.pranav.erdb.dto.diagram.DiagramSummaryDTO;
import com.pranav.erdb.entity.Diagram;
import com.pranav.erdb.entity.DiagramContent;
import com.pranav.erdb.entity.Organization;
import com.pranav.erdb.entity.enums.DiagramType;
import com.pranav.erdb.errors.ValidationException;
import com.pranav.erdb.mapper.DiagramMapper;
import com.pranav.erdb.model.UserContext;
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
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DiagramService {

    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;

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

    @Transactional
    public DiagramDTO createDiagram(String organizationId, CreateDiagramDTO createDiagramDTO, UserContext userContext) throws ValidationException {
        Organization organization = getOrganizationForMember(organizationId, userContext);

        if (createDiagramDTO.getType() == null) {
            createDiagramDTO.setType(DiagramType.VISUAL);
        }
        Validator<CreateDiagramDTO> validator = dataValidatorFactory.getDataValidator(CreateDiagramDTO.class);
        ValidationResponse validationResponse = validator.validate(createDiagramDTO);
        if (!GeneralUtils.isEmpty(validationResponse.getMessages())) {
            throw new ValidationException("Validation Error while creating diagram", validationResponse);
        }

        String description = createDiagramDTO.getDescription();
        Diagram diagram = diagramRepository.save(Diagram.builder()
                .name(createDiagramDTO.getName().trim())
                .description(description == null || description.isBlank() ? null : description.trim())
                .type(createDiagramDTO.getType())
                .organization(organization)
                .createdBy(userService.getUserById(userContext.getUserId()))
                .build());
        // Flush so the inserts run now and the generated timestamps are in the response
        DiagramContent diagramContent = diagramContentRepository.saveAndFlush(DiagramContent.builder()
                .diagram(diagram)
                .content(createDiagramDTO.getContent())
                .build());

        return diagramMapper.toDTO(diagram, diagramContent.getContent());
    }

    /**
     * Newest first. Page is 0-based; size is clamped to 1..MAX_PAGE_SIZE.
     */
    @Transactional(readOnly = true)
    public Page<DiagramSummaryDTO> getDiagrams(String organizationId, int page, int size, UserContext userContext) {
        getOrganizationForMember(organizationId, userContext);
        PageRequest pageRequest = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "updatedAt"));
        return diagramRepository.findSummariesByOrganizationId(organizationId, pageRequest);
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
}
