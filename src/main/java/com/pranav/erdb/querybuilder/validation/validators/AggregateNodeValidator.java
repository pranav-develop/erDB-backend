package com.pranav.erdb.querybuilder.validation.validators;

import com.pranav.erdb.querybuilder.graph.DiagramGraph;
import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.graph.HandleId;
import com.pranav.erdb.querybuilder.graph.NodeType;
import com.pranav.erdb.querybuilder.graph.data.AggregateNodeData;
import com.pranav.erdb.querybuilder.graph.data.ValueKind;
import com.pranav.erdb.querybuilder.ir.AggregateFunction;
import com.pranav.erdb.querybuilder.validation.NodeIssue;
import com.pranav.erdb.querybuilder.validation.NodeValidator;
import com.pranav.erdb.querybuilder.validation.ValidationContext;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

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

        Optional<GraphNode> attribute = context.singleInput(node, HandleId.IN, Set.of(NodeType.ATTRIBUTE),
                "this aggregate", "an attribute", issues);
        if (attribute.isPresent()) {
            boolean feedsOutput = graph.upstreamAttributes(context.output().id()).contains(attribute.get());
            if (!feedsOutput) {
                issues.add("Aggregate a column of an entity that feeds the Output");
            } else if (function.isPresent() && function.get().requiresNumber()
                    && context.valueKind(attribute.get()) != ValueKind.NUMBER) {
                issues.add(capitalize(function.get()) + " needs a number column; "
                        + context.columnLabel(attribute.get()) + " isn't one");
            }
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
