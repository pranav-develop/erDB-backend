package com.pranav.erdb.querybuilder.validation;

import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.graph.NodeType;

import java.util.List;

/**
 * Checks one node's settings before its query is generated. One Spring bean per node type;
 * {@link QueryValidator} decides which nodes are checked.
 */
public interface NodeValidator {

    NodeType supports();

    /** Problems with this node; empty when it's ready */
    List<NodeIssue> validate(GraphNode node, ValidationContext context);
}
