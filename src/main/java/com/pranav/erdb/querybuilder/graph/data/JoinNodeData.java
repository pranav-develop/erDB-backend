package com.pranav.erdb.querybuilder.graph.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * @param leftColumn  column joined on, of the left (top) entity
 * @param rightColumn column joined on, of the right (bottom) entity
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record JoinNodeData(String joinType, ColumnRefData leftColumn, ColumnRefData rightColumn) {
}
