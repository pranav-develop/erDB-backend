package com.pranav.erdb.querybuilder.graph;

/**
 * Connection point ids, matching the frontend's HANDLE_ID values.
 */
public final class HandleId {
    public static final String OUT = "out";
    public static final String ATTRIBUTES = "attributes";
    public static final String LEFT = "left";
    public static final String RIGHT = "right";
    public static final String IN = "in";
    public static final String AGGREGATES = "aggregates";

    private HandleId() {
    }

    /**
     * Input an edge attaches to when it was saved without a handle id (older diagrams)
     */
    public static String defaultInput(NodeType type) {
        return switch (type) {
            case ENTITY -> ATTRIBUTES;
            case JOIN -> LEFT;
            case FILTER, AGGREGATE, OUTPUT -> IN;
            default -> null;
        };
    }
}
