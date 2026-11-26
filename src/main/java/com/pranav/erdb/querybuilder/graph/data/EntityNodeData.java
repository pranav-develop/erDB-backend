package com.pranav.erdb.querybuilder.graph.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * @param entityId the picked entity (DbEntity id); null until one is picked
 * @param alias    name the query refers to this node's table by; null or blank = the table's own name.
 *                 Needed when one entity is used more than once in a query
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EntityNodeData(String entityId, String alias) {

    /** The alias, or null when none is set */
    public String aliasOrNull() {
        return alias == null || alias.isBlank() ? null : alias.strip();
    }
}
