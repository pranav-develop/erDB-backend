package com.pranav.erdb.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pranav.erdb.dto.diagram.DiagramQueryDTO;
import com.pranav.erdb.entity.Diagram;
import com.pranav.erdb.entity.DiagramContent;
import com.pranav.erdb.entity.DiagramQuery;
import com.pranav.erdb.entity.enums.DiagramQueryStatus;
import com.pranav.erdb.entity.enums.DiagramType;
import com.pranav.erdb.querybuilder.catalog.EntityCatalog;
import com.pranav.erdb.querybuilder.conversion.QueryBuilder;
import com.pranav.erdb.querybuilder.dialect.QueryDialect;
import com.pranav.erdb.querybuilder.dialect.SqlDialect;
import com.pranav.erdb.querybuilder.dialect.SqlRenderer;
import com.pranav.erdb.querybuilder.graph.DiagramGraph;
import com.pranav.erdb.querybuilder.graph.NodeType;
import com.pranav.erdb.querybuilder.graph.QueryFingerprint;
import com.pranav.erdb.querybuilder.ir.SelectQuery;
import com.pranav.erdb.querybuilder.validation.NodeIssue;
import com.pranav.erdb.querybuilder.validation.QueryValidator;
import com.pranav.erdb.repositories.DiagramQueryRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Keeps a diagram's stored query in step with its content on every save:
 * <ul>
 *   <li>same query fingerprint as last time (content and the picked entities' columns): nothing changes</li>
 *   <li>QUERY diagram: the user's SQL is the query</li>
 *   <li>no Output node: no query (status NONE)</li>
 *   <li>problems found: status INVALID with the problems; the last valid query is kept</li>
 *   <li>otherwise: SQL is generated for every supported database (status VALID)</li>
 * </ul>
 */
@Slf4j
@Service
public class DiagramQueryService {

    @Autowired
    private QueryFingerprint queryFingerprint;
    @Autowired
    private QueryValidator queryValidator;
    @Autowired
    private QueryBuilder queryBuilder;
    @Autowired
    private SqlRenderer sqlRenderer;
    @Autowired
    private List<SqlDialect> dialects;
    @Autowired
    private DiagramQueryRepository diagramQueryRepository;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private EntityCatalogService entityCatalogService;

    /**
     * Runs inside the save's transaction, so the content and its query change together.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void refreshQuery(Diagram diagram, DiagramContent content) {
        if (diagram.getType() == DiagramType.QUERY) {
            String fingerprint = queryFingerprint.of(diagram.getType(), content.getContent(), null);
            if (fingerprint.equals(content.getQueryFingerprint())) {
                return;
            }
            content.setQueryFingerprint(fingerprint);
            storeQueries(diagram, Map.of(QueryDialect.RAW, content.getContent().path("sql").asText().trim()), fingerprint);
            markValid(diagram, content);
            return;
        }

        DiagramGraph graph = DiagramGraph.fromContent(content.getContent(), objectMapper);
        EntityCatalog catalog = entityCatalogService.forDiagram(diagram.getDatabase(), graph);
        String fingerprint = queryFingerprint.of(diagram.getType(), content.getContent(), catalog);
        if (fingerprint.equals(content.getQueryFingerprint())) {
            return;
        }
        content.setQueryFingerprint(fingerprint);

        if (graph.nodesOfType(NodeType.OUTPUT).isEmpty()) {
            storeQueries(diagram, Map.of(), fingerprint);
            diagram.setQueryStatus(DiagramQueryStatus.NONE);
            content.setValidationErrors(null);
            return;
        }

        List<NodeIssue> issues = dialects.stream()
                .flatMap(dialect -> queryValidator.validate(graph, dialect, catalog).stream())
                .distinct()
                .toList();
        if (!issues.isEmpty()) {
            // The draft is saved; the last valid query stays in use until the problems are fixed
            diagram.setQueryStatus(DiagramQueryStatus.INVALID);
            content.setValidationErrors(objectMapper.valueToTree(issues));
            return;
        }

        Map<QueryDialect, String> sqlByDialect;
        try {
            SelectQuery query = queryBuilder.build(graph, graph.nodesOfType(NodeType.OUTPUT).get(0), catalog);
            sqlByDialect = dialects.stream()
                    .collect(Collectors.toMap(SqlDialect::id, dialect -> sqlRenderer.render(query, dialect)));
        } catch (RuntimeException e) {
            // Validation should have caught this; never fail the save over it
            log.error("Query generation failed for diagram {} after validation passed", diagram.getId(), e);
            diagram.setQueryStatus(DiagramQueryStatus.INVALID);
            content.setValidationErrors(objectMapper.valueToTree(
                    List.of(NodeIssue.diagram("The query couldn't be generated from this diagram"))));
            return;
        }
        storeQueries(diagram, sqlByDialect, fingerprint);
        markValid(diagram, content);
    }

    public List<DiagramQueryDTO> getQueries(String diagramId) {
        return diagramQueryRepository.findAllByDiagram_IdOrderByDialect(diagramId).stream()
                .map(query -> new DiagramQueryDTO(query.getDialect(), query.getSql(), query.getGeneratedAt()))
                .toList();
    }

    public List<NodeIssue> getValidationErrors(DiagramContent content) {
        JsonNode errors = content.getValidationErrors();
        if (errors == null || !errors.isArray()) {
            return List.of();
        }
        return Arrays.asList(objectMapper.convertValue(errors, NodeIssue[].class));
    }

    private void markValid(Diagram diagram, DiagramContent content) {
        diagram.setQueryStatus(DiagramQueryStatus.VALID);
        content.setValidationErrors(null);
    }

    /**
     * Updates rows in place rather than delete-and-insert: Hibernate flushes inserts before
     * deletes, which would trip the (diagram, dialect) unique constraint.
     */
    private void storeQueries(Diagram diagram, Map<QueryDialect, String> sqlByDialect, String fingerprint) {
        Map<QueryDialect, DiagramQuery> existing = diagram.getId() == null ? Map.of()
                : diagramQueryRepository.findAllByDiagram_IdOrderByDialect(diagram.getId()).stream()
                        .collect(Collectors.toMap(DiagramQuery::getDialect, Function.identity()));
        Timestamp now = new Timestamp(System.currentTimeMillis());

        existing.forEach((dialect, query) -> {
            if (!sqlByDialect.containsKey(dialect)) {
                diagramQueryRepository.delete(query);
            }
        });
        sqlByDialect.forEach((dialect, sql) -> {
            DiagramQuery query = existing.getOrDefault(dialect, DiagramQuery.builder()
                    .diagram(diagram)
                    .dialect(dialect)
                    .build());
            query.setSql(sql);
            query.setSourceFingerprint(fingerprint);
            query.setGeneratedAt(now);
            diagramQueryRepository.save(query);
        });
    }
}
