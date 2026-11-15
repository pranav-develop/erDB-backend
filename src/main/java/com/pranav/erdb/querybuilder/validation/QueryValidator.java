package com.pranav.erdb.querybuilder.validation;

import com.pranav.erdb.querybuilder.dialect.SqlDialect;
import com.pranav.erdb.querybuilder.graph.DiagramGraph;
import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.graph.HandleId;
import com.pranav.erdb.querybuilder.graph.NodeType;
import com.pranav.erdb.querybuilder.graph.UnreadableNodeDataException;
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
    public List<NodeIssue> validate(DiagramGraph graph, SqlDialect dialect) {
        List<GraphNode> outputs = graph.nodesOfType(NodeType.OUTPUT);
        if (outputs.size() != 1) {
            return List.of(NodeIssue.diagram(outputs.isEmpty()
                    ? "Add an Output node to define the query"
                    : "Use one Output node per diagram (this one has " + outputs.size() + ")"));
        }

        GraphNode output = outputs.get(0);
        ValidationContext context = new ValidationContext(graph, output, dialect);
        List<NodeIssue> issues = new ArrayList<>();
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
     * The Output, the Entity/Join/Filter chain feeding it, the attributes of those entities,
     * and the Aggregates connected to it, in that order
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

        graph.upstreamEntities(output.id())
                .forEach(entity -> nodes.addAll(graph.attributesOf(entity.id())));
        nodes.addAll(graph.sources(output.id(), HandleId.AGGREGATES));
        return List.copyOf(nodes);
    }
}
