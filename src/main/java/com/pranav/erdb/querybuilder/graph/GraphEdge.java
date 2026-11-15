package com.pranav.erdb.querybuilder.graph;

/**
 * @param targetHandle input on the target node; never null (older edges get the node's default input)
 */
public record GraphEdge(String source, String target, String targetHandle) {
}
