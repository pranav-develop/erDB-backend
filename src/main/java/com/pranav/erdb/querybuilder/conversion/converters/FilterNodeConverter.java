package com.pranav.erdb.querybuilder.conversion.converters;

import com.pranav.erdb.querybuilder.conversion.NodeConverter;
import com.pranav.erdb.querybuilder.conversion.QueryBuildContext;
import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.graph.HandleId;
import com.pranav.erdb.querybuilder.graph.NodeType;
import com.pranav.erdb.querybuilder.graph.data.AttributeNodeData;
import com.pranav.erdb.querybuilder.graph.data.FilterConditionData;
import com.pranav.erdb.querybuilder.graph.data.FilterNodeData;
import com.pranav.erdb.querybuilder.graph.data.FilterOperator;
import com.pranav.erdb.querybuilder.ir.ColumnRef;
import com.pranav.erdb.querybuilder.ir.Condition;
import com.pranav.erdb.querybuilder.ir.Literal;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Converts what feeds the filter first, then adds its conditions to WHERE: combined with AND
 * for "all conditions" or OR for "any condition". A filter with no conditions adds nothing.
 */
@Component
public class FilterNodeConverter implements NodeConverter {

    @Override
    public NodeType supports() {
        return NodeType.FILTER;
    }

    @Override
    public void convert(GraphNode node, QueryBuildContext context) {
        context.convert(context.graph().source(node.id(), HandleId.IN).orElseThrow());

        FilterNodeData data = context.graph().data(node, FilterNodeData.class);
        List<Condition> conditions = data.conditions().stream()
                .map(condition -> toCondition(condition, context))
                .toList();
        if (conditions.isEmpty()) {
            return;
        }
        context.addCondition("ANY".equals(data.match()) ? Condition.any(conditions) : Condition.all(conditions));
    }

    private Condition toCondition(FilterConditionData condition, QueryBuildContext context) {
        ColumnRef column = context.column(condition.attributeId());
        FilterOperator operator = FilterOperator.valueOf(condition.operator());
        return switch (operator) {
            case IS_EMPTY -> new Condition.NullCheck(column, true);
            case IS_NOT_EMPTY -> new Condition.NullCheck(column, false);
            case CONTAINS -> new Condition.Contains(column, condition.value());
            default -> new Condition.Comparison(column, operator.comparison().orElseThrow(),
                    literal(condition, context));
        };
    }

    /** Typed from the column, so the dialect writes numbers and booleans unquoted */
    private Literal literal(FilterConditionData condition, QueryBuildContext context) {
        GraphNode attribute = context.graph().node(condition.attributeId()).orElseThrow();
        String value = condition.value();
        return switch (context.graph().data(attribute, AttributeNodeData.class).valueKind()) {
            case NUMBER -> new Literal.Number(new BigDecimal(value.trim()));
            case BOOLEAN -> new Literal.Bool(Boolean.parseBoolean(value.trim()));
            case TEXT -> new Literal.Text(value);
        };
    }
}
