package com.pranav.erdb.querybuilder.graph.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record FilterConditionData(String id, ColumnRefData column, String operator, String value) {
}
