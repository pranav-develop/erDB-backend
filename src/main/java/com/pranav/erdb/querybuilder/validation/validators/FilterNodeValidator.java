package com.pranav.erdb.querybuilder.validation.validators;

import com.pranav.erdb.querybuilder.graph.DiagramGraph;
import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.graph.HandleId;
import com.pranav.erdb.querybuilder.graph.NodeType;
import com.pranav.erdb.querybuilder.graph.data.FilterConditionData;
import com.pranav.erdb.querybuilder.graph.data.FilterNodeData;
import com.pranav.erdb.querybuilder.graph.data.FilterOperator;
import com.pranav.erdb.querybuilder.graph.data.ValueKind;
import com.pranav.erdb.querybuilder.validation.NodeIssue;
import com.pranav.erdb.querybuilder.validation.NodeValidator;
import com.pranav.erdb.querybuilder.validation.ValidationContext;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class FilterNodeValidator implements NodeValidator {

    private static final Set<String> MATCHES = Set.of("ALL", "ANY");
    private static final Set<NodeType> DATA_SOURCES = Set.of(NodeType.ENTITY, NodeType.JOIN, NodeType.FILTER);
    private static final Set<String> BOOLEAN_VALUES = Set.of("true", "false");

    @Override
    public NodeType supports() {
        return NodeType.FILTER;
    }

    @Override
    public List<NodeIssue> validate(GraphNode node, ValidationContext context) {
        DiagramGraph graph = context.graph();
        FilterNodeData data = graph.data(node, FilterNodeData.class);
        ValidationContext.Issues issues = new ValidationContext.Issues(node);

        context.singleInput(node, HandleId.IN, DATA_SOURCES, "this filter's input", "an entity, join or filter", issues);
        if (!MATCHES.contains(data.match())) {
            issues.add("Choose whether rows match all or any conditions");
        }

        Set<String> availableAttributeIds = graph.upstreamAttributes(node.id()).stream()
                .map(GraphNode::id)
                .collect(Collectors.toSet());
        List<FilterConditionData> conditions = data.conditions();
        for (int index = 0; index < conditions.size(); index++) {
            checkCondition(conditions.get(index), "Condition " + (index + 1) + ": ",
                    availableAttributeIds, context, issues);
        }
        return issues.toList();
    }

    private void checkCondition(FilterConditionData condition, String prefix, Set<String> availableAttributeIds,
                                ValidationContext context, ValidationContext.Issues issues) {
        if (condition.attributeId() == null || condition.attributeId().isBlank()) {
            issues.add(prefix + "choose a column");
            return;
        }
        Optional<GraphNode> attribute = context.graph().node(condition.attributeId());
        if (attribute.isEmpty() || !availableAttributeIds.contains(condition.attributeId())) {
            issues.add(prefix + "the column isn't available from this filter's input");
            return;
        }
        Optional<FilterOperator> operator = Arrays.stream(FilterOperator.values())
                .filter(value -> value.name().equals(condition.operator()))
                .findFirst();
        if (operator.isEmpty()) {
            issues.add(prefix + "choose an operator");
            return;
        }
        if (!operator.get().takesValue()) {
            return;
        }

        String value = condition.value() == null ? "" : condition.value().trim();
        ValueKind kind = context.valueKind(attribute.get());
        if (operator.get() == FilterOperator.CONTAINS && kind != ValueKind.TEXT) {
            issues.add(prefix + "\"contains\" only works on text columns");
        } else if (value.isEmpty()) {
            issues.add(prefix + "enter a value");
        } else if (kind == ValueKind.NUMBER && !isNumber(value)) {
            issues.add(prefix + "\"" + value + "\" isn't a number");
        } else if (kind == ValueKind.BOOLEAN) {
            if (operator.get() != FilterOperator.EQUALS && operator.get() != FilterOperator.NOT_EQUALS) {
                issues.add(prefix + "only = and != work on true/false columns");
            } else if (!BOOLEAN_VALUES.contains(value.toLowerCase())) {
                issues.add(prefix + "use true or false");
            }
        }
    }

    private boolean isNumber(String value) {
        try {
            new BigDecimal(value);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
