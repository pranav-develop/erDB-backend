package com.pranav.erdb.querybuilder.conversion.converters;

import com.pranav.erdb.querybuilder.conversion.NodeConverter;
import com.pranav.erdb.querybuilder.conversion.QueryBuildContext;
import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.graph.HandleId;
import com.pranav.erdb.querybuilder.graph.NodeType;
import com.pranav.erdb.querybuilder.graph.data.AggregateNodeData;
import com.pranav.erdb.querybuilder.ir.AggregateFunction;
import com.pranav.erdb.querybuilder.ir.SelectItem;
import org.springframework.stereotype.Component;

/**
 * Adds e.g. COUNT(orders.id) AS total to the result columns.
 */
@Component
public class AggregateNodeConverter implements NodeConverter {

    @Override
    public NodeType supports() {
        return NodeType.AGGREGATE;
    }

    @Override
    public void convert(GraphNode node, QueryBuildContext context) {
        AggregateNodeData data = context.graph().data(node, AggregateNodeData.class);
        GraphNode attribute = context.graph().source(node.id(), HandleId.IN).orElseThrow();
        String alias = data.alias() == null || data.alias().isBlank() ? null : data.alias().trim();
        context.addSelect(new SelectItem.Aggregate(
                AggregateFunction.valueOf(data.aggregateFunction()),
                context.column(attribute.id()),
                alias));
    }
}
