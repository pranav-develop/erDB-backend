package com.pranav.erdb.querybuilder.validation.validators;

import com.pranav.erdb.querybuilder.graph.DiagramGraph;
import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.graph.NodeType;
import com.pranav.erdb.querybuilder.graph.data.AggregateNodeData;
import com.pranav.erdb.querybuilder.graph.data.ColumnRefData;
import com.pranav.erdb.querybuilder.graph.data.ValueKind;
import com.pranav.erdb.querybuilder.ir.AggregateFunction;
import com.pranav.erdb.querybuilder.validation.NodeIssue;
import com.pranav.erdb.querybuilder.validation.NodeValidator;
import com.pranav.erdb.querybuilder.validation.ValidationContext;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Component
public class AggregateNodeValidator implements NodeValidator {

    @Override
    public NodeType supports() {
        return NodeType.AGGREGATE;
    }

    @Override
    public List<NodeIssue> validate(GraphNode node, ValidationContext context) {
        DiagramGraph graph = context.graph();
        AggregateNodeData data = graph.data(node, AggregateNodeData.class);
        ValidationContext.Issues issues = new ValidationContext.Issues(node);

        Optional<AggregateFunction> function = Arrays.stream(AggregateFunction.values())
                .filter(value -> value.name().equals(data.aggregateFunction()))
                .findFirst();
        if (function.isEmpty()) {
            issues.add("Choose a function");
        }

        List<ColumnRefData> available = context.catalog().upstreamColumns(context.output().id(), graph);
        Optional<ValidationContext.ColumnProblem> problem = context.columnProblem(data.column(), available);
        if (problem.isPresent()) {
            issues.add(switch (problem.get()) {
                case NOT_CHOSEN -> "Choose a column to aggregate";
                case NO_LONGER_EXISTS -> context.columnLabel(data.column()) + " no longer exists; choose another column";
                case NOT_AVAILABLE -> "Aggregate a column of an entity that feeds the Output";
            });
        } else if (function.isPresent() && function.get().requiresNumber()
                && context.valueKind(data.column()) != ValueKind.NUMBER) {
            issues.add(capitalize(function.get()) + " needs a number column; "
                    + context.columnLabel(data.column()) + " isn't one");
        }

        if (data.alias() != null && !data.alias().isBlank()) {
            issues.add(context.checkIdentifier(node, "Result name", data.alias().trim()));
        }
        return issues.toList();
    }

    private String capitalize(AggregateFunction function) {
        return function == AggregateFunction.AVG ? "Average" : "Sum";
    }
}
