package com.pranav.erdb.entity.enums;

/**
 * State of a diagram's generated query, relative to its current (saved) content.
 */
public enum DiagramQueryStatus {
    /** No Output node: the diagram is a plain model and has no query */
    NONE,
    /** The stored query was generated from the current content */
    VALID,
    /** The current content has problems; the last valid query (if any) is still in use */
    INVALID
}
