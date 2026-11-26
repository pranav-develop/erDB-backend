package com.pranav.erdb.querybuilder.validation.validators;

import com.pranav.erdb.querybuilder.graph.DiagramGraph;
import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.graph.HandleId;
import com.pranav.erdb.querybuilder.graph.NodeType;
import com.pranav.erdb.querybuilder.graph.data.ColumnRefData;
import com.pranav.erdb.querybuilder.graph.data.OutputNodeData;
import com.pranav.erdb.querybuilder.validation.NodeIssue;
import com.pranav.erdb.querybuilder.validation.NodeValidator;
import com.pranav.erdb.querybuilder.validation.ValidationContext;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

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

        List<ColumnRefData> available = context.catalog().upstreamColumns(node.id(), graph);
        checkColumns(data.columns(), "Columns", available, context, issues);
        checkColumns(data.groupBy(), "Group by", available, context, issues);

        boolean hasAggregates = !graph.sources(node.id(), HandleId.AGGREGATES).isEmpty();
        boolean isGrouped = hasAggregates || !data.groupBy().isEmpty();
        if (isGrouped) {
            // Every plain column of a grouped result must be one of the grouped columns
            data.columns().stream()
                    .filter(column -> !data.groupBy().contains(column))
                    .filter(column -> context.columnProblem(column, available).isEmpty())
                    .forEach(column -> issues.add("Add " + context.columnLabel(column)
                            + " to Group by, or remove it from Columns"));
        } else if (data.columns().isEmpty() && available.isEmpty()
                && graph.upstreamEntities(node.id()).stream().allMatch(entity -> context.catalog().isPicked(entity, graph))) {
            // Unpicked entities are reported on their own nodes
            issues.add("There are no columns to return; choose entities that have columns");
        }
        return issues.toList();
    }

    private void checkColumns(List<ColumnRefData> columns, String field, List<ColumnRefData> available,
                              ValidationContext context, ValidationContext.Issues issues) {
        for (ColumnRefData column : columns) {
            context.columnProblem(column, available).ifPresent(problem -> issues.add(switch (problem) {
                case NOT_CHOSEN, NOT_AVAILABLE -> "A column in " + field + " is no longer available; reselect it";
                case NO_LONGER_EXISTS -> context.columnLabel(column) + " no longer exists; remove it from " + field;
            }));
        }
    }
}
