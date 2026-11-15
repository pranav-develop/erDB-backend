package com.pranav.erdb.querybuilder.validation;

/**
 * A problem that stops a query from being generated.
 *
 * @param nodeId  node the problem is on; null for diagram-wide problems
 * @param message shown to the user, e.g. "Choose the column to join on"
 */
public record NodeIssue(String nodeId, String message) {

    public static NodeIssue diagram(String message) {
        return new NodeIssue(null, message);
    }
}
