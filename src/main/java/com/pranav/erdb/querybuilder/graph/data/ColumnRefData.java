package com.pranav.erdb.querybuilder.graph.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * A column chosen in a node: a column of the entity picked by an Entity node.
 *
 * @param nodeId the Entity node's id, so the same column name of two entities stays distinct
 * @param column the column's name
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ColumnRefData(String nodeId, String column) {
}
