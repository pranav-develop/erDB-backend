package com.pranav.erdb.querybuilder.graph.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * @param alias name of the result column; blank = let the database name it
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AggregateNodeData(String aggregateFunction, String alias) {
}
