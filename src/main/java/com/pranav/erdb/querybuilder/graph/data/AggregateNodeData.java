package com.pranav.erdb.querybuilder.graph.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * @param column column aggregated, of an entity that feeds the Output
 * @param alias  name of the result column; blank = let the database name it
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AggregateNodeData(String aggregateFunction, ColumnRefData column, String alias) {
}
