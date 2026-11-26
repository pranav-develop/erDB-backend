package com.pranav.erdb.querybuilder.conversion.converters;

import com.pranav.erdb.querybuilder.conversion.NodeConverter;
import com.pranav.erdb.querybuilder.conversion.QueryBuildContext;
import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.graph.NodeType;
import org.springframework.stereotype.Component;

/**
 * The entity rows start from: its table goes in FROM.
 */
@Component
public class EntityNodeConverter implements NodeConverter {

    @Override
    public NodeType supports() {
        return NodeType.ENTITY;
    }

    @Override
    public void convert(GraphNode node, QueryBuildContext context) {
        context.setFrom(context.table(node));
    }
}
