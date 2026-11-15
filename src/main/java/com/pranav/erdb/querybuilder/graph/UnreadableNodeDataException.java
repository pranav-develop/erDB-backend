package com.pranav.erdb.querybuilder.graph;

/**
 * A node's settings don't have the shape its type expects (e.g. text where a number belongs).
 * Validation reports it on the node instead of failing the save.
 */
public class UnreadableNodeDataException extends RuntimeException {

    private final String nodeId;

    public UnreadableNodeDataException(String nodeId, Throwable cause) {
        super("Settings of node " + nodeId + " couldn't be read", cause);
        this.nodeId = nodeId;
    }

    public String getNodeId() {
        return nodeId;
    }
}
