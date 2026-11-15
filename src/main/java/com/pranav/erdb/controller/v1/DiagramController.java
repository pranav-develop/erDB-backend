package com.pranav.erdb.controller.v1;

import com.pranav.erdb.configs.ResolveUserContext;
import com.pranav.erdb.controller.ControllerRoutes;
import com.pranav.erdb.dto.diagram.SaveDiagramDTO;
import com.pranav.erdb.dto.diagram.DiagramDTO;
import com.pranav.erdb.dto.diagram.DiagramSort;
import com.pranav.erdb.dto.diagram.DiagramSummaryDTO;
import com.pranav.erdb.dto.response.APIResponse;
import com.pranav.erdb.dto.response.PaginatedAPIResponse;
import com.pranav.erdb.errors.ValidationException;
import com.pranav.erdb.model.UserContext;
import com.pranav.erdb.service.DiagramService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(ControllerRoutes.PRIVATE_ROUTE_V1 + "/organization/{organizationId}/diagram")
public class DiagramController {

    @Autowired
    private DiagramService diagramService;

    @GetMapping
    public ResponseEntity<PaginatedAPIResponse<DiagramSummaryDTO>> getDiagrams(@PathVariable String organizationId,
                                                                            @RequestParam(defaultValue = "0") int page,
                                                                            @RequestParam(defaultValue = "" + DiagramService.DEFAULT_PAGE_SIZE) int size,
                                                                            @RequestParam(required = false) String q,
                                                                            @RequestParam(defaultValue = "UPDATED") DiagramSort sort,
                                                                            @ResolveUserContext UserContext userContext) {
        Page<DiagramSummaryDTO> diagrams = diagramService.getDiagrams(organizationId, page, size, q, sort, userContext);
        return new ResponseEntity<>(PaginatedAPIResponse.build(diagrams.getContent(), false, "Diagrams fetched successfully",
                diagrams.getNumber(), (int) diagrams.getTotalElements(), diagrams.getSize()), HttpStatus.OK);
    }

    @PostMapping
    public ResponseEntity<APIResponse<DiagramDTO>> createDiagram(@PathVariable String organizationId,
                                                                 @RequestBody SaveDiagramDTO saveDiagramDTO,
                                                                 @ResolveUserContext UserContext userContext) throws ValidationException {
        DiagramDTO diagram = diagramService.createDiagram(organizationId, saveDiagramDTO, userContext);
        return new ResponseEntity<>(APIResponse.build(diagram, false, "Diagram created successfully"), HttpStatus.CREATED);
    }

    @GetMapping("/{diagramId}")
    public ResponseEntity<APIResponse<DiagramDTO>> getDiagram(@PathVariable String organizationId,
                                                              @PathVariable String diagramId,
                                                              @ResolveUserContext UserContext userContext) {
        DiagramDTO diagram = diagramService.getDiagram(organizationId, diagramId, userContext);
        return new ResponseEntity<>(APIResponse.build(diagram, false, "Diagram fetched successfully"), HttpStatus.OK);
    }

    @PutMapping("/{diagramId}")
    public ResponseEntity<APIResponse<DiagramDTO>> updateDiagram(@PathVariable String organizationId,
                                                                 @PathVariable String diagramId,
                                                                 @RequestBody SaveDiagramDTO saveDiagramDTO,
                                                                 @ResolveUserContext UserContext userContext) throws ValidationException {
        DiagramDTO diagram = diagramService.updateDiagram(organizationId, diagramId, saveDiagramDTO, userContext);
        return new ResponseEntity<>(APIResponse.build(diagram, false, "Diagram updated successfully"), HttpStatus.OK);
    }
}
