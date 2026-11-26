package com.pranav.erdb.querybuilder.validation;

import com.pranav.erdb.querybuilder.catalog.EntityCatalog;
import com.pranav.erdb.querybuilder.dialect.SqlDialect;
import com.pranav.erdb.querybuilder.graph.DiagramGraph;
import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.graph.HandleId;
import com.pranav.erdb.querybuilder.graph.NodeType;
import com.pranav.erdb.querybuilder.graph.UnreadableNodeDataException;
import com.pranav.erdb.querybuilder.graph.data.EntityNodeData;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Checks a diagram before its query is generated: diagram-wide rules, then each node that
 * feeds the Output with that node type's {@link NodeValidator}. Nodes that don't feed the
 * Output are left alone, so unfinished work elsewhere on the canvas doesn't block the query.
 */
@Component
public class QueryValidator {

    private final Map<NodeType, NodeValidator> validators = new EnumMap<>(NodeType.class);

    public QueryValidator(List<NodeValidator> validators) {
        validators.forEach(validator -> this.validators.put(validator.supports(), validator));
    }

    /**
     * @return problems found; empty when the query can be generated
     */
    /**
     * @param catalog the entities the diagram's Entity nodes pick
     */
    public List<NodeIssue> validate(DiagramGraph graph, SqlDialect dialect, EntityCatalog catalog) {
        List<GraphNode> outputs = graph.nodesOfType(NodeType.OUTPUT);
        if (outputs.size() != 1) {
            return List.of(NodeIssue.diagram(outputs.isEmpty()
                    ? "Add an Output node to define the query"
                    : "Use one Output node per diagram (this one has " + outputs.size() + ")"));
        }

        GraphNode output = outputs.get(0);
        ValidationContext context = new ValidationContext(graph, output, dialect, catalog);
        List<NodeIssue> issues = new ArrayList<>(aliasIssues(graph, output, catalog));
        for (GraphNode node : nodesInQuery(graph, output)) {
            NodeValidator validator = validators.get(node.type());
            if (validator == null) {
                continue;
            }
            try {
                issues.addAll(validator.validate(node, context));
            } catch (UnreadableNodeDataException e) {
                issues.add(new NodeIssue(e.getNodeId(), "This node's settings are invalid; change them and save again"));
            }
        }
        return issues.stream().distinct().toList();
    }

    /**
     * An entity used by more than one Entity node of the query needs an alias on each, and no two
     * of the query's tables may be referred to by the same name: an alias can't repeat another
     * alias or the name of a table used without one (Postgres rejects both)
     */
    private static List<NodeIssue> aliasIssues(DiagramGraph graph, GraphNode output, EntityCatalog catalog) {
        Map<String, List<GraphNode>> nodesByEntity = new LinkedHashMap<>();
        Map<GraphNode, String> aliases = new LinkedHashMap<>();
        Set<String> unaliasedTables = new HashSet<>();
        for (GraphNode node : graph.upstreamEntities(output.id())) {
            try {
                catalog.entityOf(node, graph).ifPresent(entity -> {
                    nodesByEntity.computeIfAbsent(entity.id(), id -> new ArrayList<>()).add(node);
                    String alias = graph.data(node, EntityNodeData.class).aliasOrNull();
                    if (alias == null) {
                        unaliasedTables.add(entity.name());
                    } else {
                        aliases.put(node, alias);
                    }
                });
            } catch (UnreadableNodeDataException e) {
                // Reported by the node's own validator
            }
        }

        List<NodeIssue> issues = new ArrayList<>();
        nodesByEntity.values().stream()
                .filter(nodes -> nodes.size() > 1)
                .flatMap(List::stream)
                .filter(node -> !aliases.containsKey(node))
                .forEach(node -> issues.add(new NodeIssue(node.id(), "Give this entity an alias; "
                        + catalog.entityName(node, graph) + " is used more than once in this query")));

        Map<String, Long> aliasCounts = new HashMap<>();
        aliases.values().forEach(alias -> aliasCounts.merge(alias, 1L, Long::sum));
        aliases.forEach((node, alias) -> {
            if (aliasCounts.get(alias) > 1) {
                issues.add(new NodeIssue(node.id(), "The alias " + alias + " is used by another entity; choose another"));
            } else if (unaliasedTables.contains(alias)) {
                issues.add(new NodeIssue(node.id(), "The alias " + alias
                        + " is the name of another entity in this query; choose another"));
            }
        });
        return issues;
    }

    /**
     * The Output, the Entity/Join/Filter chain feeding it, and the Aggregates connected to it,
     * in that order
     */
    static List<GraphNode> nodesInQuery(DiagramGraph graph, GraphNode output) {
        Set<GraphNode> nodes = new LinkedHashSet<>();
        nodes.add(output);

        Deque<GraphNode> pending = new ArrayDeque<>();
        graph.source(output.id(), HandleId.IN).ifPresent(pending::push);
        while (!pending.isEmpty()) {
            GraphNode node = pending.pop();
            if (!nodes.add(node)) {
                continue;
            }
            switch (node.type()) {
                case FILTER -> graph.source(node.id(), HandleId.IN).ifPresent(pending::push);
                case JOIN -> {
                    graph.source(node.id(), HandleId.LEFT).ifPresent(pending::push);
                    graph.source(node.id(), HandleId.RIGHT).ifPresent(pending::push);
                }
                default -> {
                }
            }
        }

        nodes.addAll(graph.sources(output.id(), HandleId.AGGREGATES));
        return List.copyOf(nodes);
    }
}
