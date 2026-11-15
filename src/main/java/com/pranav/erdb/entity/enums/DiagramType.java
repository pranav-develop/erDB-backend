package com.pranav.erdb.entity.enums;

/**
 * Kind of diagram, which decides the shape of its stored content.
 * VISUAL content is the builder canvas: {"nodes": [...], "edges": [...]}.
 * QUERY content is SQL written by the user: {"sql": "..."}; it is stored as the query as-is.
 */
public enum DiagramType {
    VISUAL,
    QUERY
}
