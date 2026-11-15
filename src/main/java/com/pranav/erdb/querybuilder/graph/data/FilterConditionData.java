package com.pranav.erdb.querybuilder.graph.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record FilterConditionData(String id, String attributeId, String operator, String value) {
}
