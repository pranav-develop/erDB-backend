package com.pranav.erdb.querybuilder.conversion.converters;

import com.pranav.erdb.querybuilder.conversion.NodeConverter;
import com.pranav.erdb.querybuilder.conversion.QueryBuildContext;
import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.graph.HandleId;
import com.pranav.erdb.querybuilder.graph.NodeType;
import com.pranav.erdb.querybuilder.graph.data.ColumnRefData;
import com.pranav.erdb.querybuilder.graph.data.OutputNodeData;
import com.pranav.erdb.querybuilder.ir.SelectItem;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Converts the data feeding the Output, then sets the result columns, aggregates, GROUP BY
 * and LIMIT. Without chosen columns the result is every upstream column, or only the
 * group-by columns when the result is grouped.
 */
@Component
public class OutputNodeConverter implements NodeConverter {

    @Override
    public NodeType supports() {
        return NodeType.OUTPUT;
    }

    @Override
    public void convert(GraphNode node, QueryBuildContext context) {
        context.convert(context.graph().source(node.id(), HandleId.IN).orElseThrow());

        OutputNodeData data = context.graph().data(node, OutputNodeData.class);
        List<GraphNode> aggregates = context.graph().sources(node.id(), HandleId.AGGREGATES);
        boolean isGrouped = !aggregates.isEmpty() || !data.groupBy().isEmpty();

        List<ColumnRefData> columns;
        if (!data.columns().isEmpty()) {
            columns = data.columns();
        } else if (isGrouped) {
            columns = data.groupBy();
        } else {
            columns = context.catalog().upstreamColumns(node.id(), context.graph());
        }
        columns.forEach(column -> context.addSelect(new SelectItem.Column(context.column(column))));

        aggregates.forEach(context::convert);
        data.groupBy().forEach(column -> context.addGroupBy(context.column(column)));
        context.setLimit(data.limit());
    }
}
