package com.pranav.erdb.querybuilder.graph.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * @param columnIds  Attribute node ids to return; empty = every upstream column (or the
 *                   group-by columns when grouping)
 * @param groupByIds Attribute node ids to group by
 * @param limit      maximum rows to return; null = no limit
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OutputNodeData(List<String> columnIds, List<String> groupByIds, Integer limit) {

    public OutputNodeData {
        columnIds = columnIds == null ? List.of() : columnIds;
        groupByIds = groupByIds == null ? List.of() : groupByIds;
    }
}
