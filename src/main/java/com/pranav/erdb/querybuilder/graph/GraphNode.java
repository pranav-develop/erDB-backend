package com.pranav.erdb.querybuilder.graph;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * A node of the diagram. {@code data} holds its type-specific settings;
 * read them typed with {@link DiagramGraph#data(GraphNode, Class)}.
 */
public record GraphNode(String id, NodeType type, JsonNode data) {

    /** Trimmed name; empty when not set */
    public String name() {
        return data.path("name").asText("").trim();
    }

    /** Name for messages: the name, or "Untitled" */
    public String displayName() {
        return name().isEmpty() ? "Untitled" : name();
    }
}
