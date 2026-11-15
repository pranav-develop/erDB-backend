package com.pranav.erdb.querybuilder.graph;

import java.util.Arrays;
import java.util.Optional;

/**
 * Node types of a VISUAL diagram, matching the frontend's NODE_TYPE values.
 */
public enum NodeType {
    ENTITY,
    ATTRIBUTE,
    RELATIONSHIP,
    JOIN,
    FILTER,
    AGGREGATE,
    OUTPUT;

    public static Optional<NodeType> parse(String value) {
        return Arrays.stream(values()).filter(type -> type.name().equals(value)).findFirst();
    }
}
