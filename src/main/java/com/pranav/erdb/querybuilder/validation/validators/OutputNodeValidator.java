package com.pranav.erdb.querybuilder.validation.validators;

import com.pranav.erdb.querybuilder.graph.DiagramGraph;
import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.graph.HandleId;
import com.pranav.erdb.querybuilder.graph.NodeType;
import com.pranav.erdb.querybuilder.graph.data.OutputNodeData;
import com.pranav.erdb.querybuilder.validation.NodeIssue;
import com.pranav.erdb.querybuilder.validation.NodeValidator;
import com.pranav.erdb.querybuilder.validation.ValidationContext;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class OutputNodeValidator implements NodeValidator {

    private static final Set<NodeType> DATA_SOURCES = Set.of(NodeType.ENTITY, NodeType.JOIN, NodeType.FILTER);

    @Override
    public NodeType supports() {
        return NodeType.OUTPUT;
    }

    @Override
    public List<NodeIssue> validate(GraphNode node, ValidationContext context) {
        DiagramGraph graph = context.graph();
        OutputNodeData data = graph.data(node, OutputNodeData.class);
        ValidationContext.Issues issues = new ValidationContext.Issues(node);

        if (context.singleInput(node, HandleId.IN, DATA_SOURCES, "the Output", "an entity, join or filter", issues).isEmpty()) {
            return issues.toList();
        }
        if (graph.sources(node.id(), HandleId.AGGREGATES).stream().anyMatch(source -> source.type() != NodeType.AGGREGATE)) {
            issues.add("Only aggregates can connect to the Output's aggregates input");
        }
        if (data.limit() != null && data.limit() <= 0) {
            issues.add("Row limit must be a whole number above 0");
        }

        Set<String> availableIds = graph.upstreamAttributes(node.id()).stream()
                .map(GraphNode::id)
                .collect(Collectors.toSet());
        if (!availableIds.containsAll(data.columnIds())) {
            issues.add("A chosen column is no longer available; reselect the columns");
        }
        if (!availableIds.containsAll(data.groupByIds())) {
            issues.add("A group-by column is no longer available; reselect the group-by columns");
        }

        boolean hasAggregates = !graph.sources(node.id(), HandleId.AGGREGATES).isEmpty();
        boolean isGrouped = hasAggregates || !data.groupByIds().isEmpty();
        if (isGrouped) {
            // Every plain column of a grouped result must be one of the grouped columns
            data.columnIds().stream()
                    .filter(id -> !data.groupByIds().contains(id))
                    .map(graph::node)
                    .flatMap(java.util.Optional::stream)
                    .filter(attribute -> attribute.type() == NodeType.ATTRIBUTE)
                    .forEach(attribute -> issues.add("Add " + context.columnLabel(attribute)
                            + " to Group by, or remove it from Columns"));
        } else if (data.columnIds().isEmpty() && availableIds.isEmpty()) {
            issues.add("There are no columns to return; add attributes to the entities");
        }
        return issues.toList();
    }
}
