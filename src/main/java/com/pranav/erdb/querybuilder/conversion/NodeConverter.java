package com.pranav.erdb.querybuilder.conversion;

import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.graph.NodeType;

/**
 * Adds one node's part of the query to the {@link QueryBuildContext}. One Spring bean per
 * node type. Converters produce the database-neutral IR only, never SQL text, and may assume
 * the diagram passed validation.
 */
public interface NodeConverter {

    NodeType supports();

    void convert(GraphNode node, QueryBuildContext context);
}
