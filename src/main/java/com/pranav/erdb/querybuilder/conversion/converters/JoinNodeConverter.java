package com.pranav.erdb.querybuilder.conversion.converters;

import com.pranav.erdb.querybuilder.conversion.NodeConverter;
import com.pranav.erdb.querybuilder.conversion.QueryBuildContext;
import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.graph.HandleId;
import com.pranav.erdb.querybuilder.graph.NodeType;
import com.pranav.erdb.querybuilder.graph.data.JoinNodeData;
import com.pranav.erdb.querybuilder.ir.JoinClause;
import com.pranav.erdb.querybuilder.ir.JoinType;
import com.pranav.erdb.querybuilder.ir.TableRef;
import org.springframework.stereotype.Component;

/**
 * The left entity becomes FROM; the right entity is joined on the chosen columns.
 */
@Component
public class JoinNodeConverter implements NodeConverter {

    @Override
    public NodeType supports() {
        return NodeType.JOIN;
    }

    @Override
    public void convert(GraphNode node, QueryBuildContext context) {
        JoinNodeData data = context.graph().data(node, JoinNodeData.class);
        GraphNode left = context.graph().source(node.id(), HandleId.LEFT).orElseThrow();
        GraphNode right = context.graph().source(node.id(), HandleId.RIGHT).orElseThrow();

        context.convert(left);
        context.addJoin(new JoinClause(
                JoinType.valueOf(data.joinType()),
                new TableRef(right.name()),
                context.column(data.leftAttributeId()),
                context.column(data.rightAttributeId())));
    }
}
