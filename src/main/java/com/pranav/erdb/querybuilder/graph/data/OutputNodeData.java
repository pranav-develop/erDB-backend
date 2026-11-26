package com.pranav.erdb.querybuilder.graph.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * @param columns columns to return; empty = every upstream column (or the group-by columns when grouping)
 * @param groupBy columns to group by
 * @param limit   maximum rows to return; null = no limit
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OutputNodeData(List<ColumnRefData> columns, List<ColumnRefData> groupBy, Integer limit) {

    public OutputNodeData {
        columns = columns == null ? List.of() : columns;
        groupBy = groupBy == null ? List.of() : groupBy;
    }
}
