package com.pranav.erdb.querybuilder.conversion.converters;

import com.pranav.erdb.querybuilder.conversion.NodeConverter;
import com.pranav.erdb.querybuilder.conversion.QueryBuildContext;
import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.graph.NodeType;
import com.pranav.erdb.querybuilder.ir.TableRef;
import org.springframework.stereotype.Component;

/**
 * The entity rows start from: its name is the table in FROM.
 */
@Component
public class EntityNodeConverter implements NodeConverter {

    @Override
    public NodeType supports() {
        return NodeType.ENTITY;
    }

    @Override
    public void convert(GraphNode node, QueryBuildContext context) {
        context.setFrom(new TableRef(node.name()));
    }
}
