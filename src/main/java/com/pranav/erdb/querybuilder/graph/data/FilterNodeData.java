package com.pranav.erdb.querybuilder.graph.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * @param match "ALL" (AND) or "ANY" (OR)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record FilterNodeData(String match, List<FilterConditionData> conditions) {

    public FilterNodeData {
        conditions = conditions == null ? List.of() : conditions;
    }
}
