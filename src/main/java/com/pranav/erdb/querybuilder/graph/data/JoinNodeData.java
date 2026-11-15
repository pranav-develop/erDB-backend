package com.pranav.erdb.querybuilder.graph.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * @param leftAttributeId  Attribute node id of the column joined on, from the left (top) entity
 * @param rightAttributeId Attribute node id of the column joined on, from the right (bottom) entity
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record JoinNodeData(String joinType, String leftAttributeId, String rightAttributeId) {
}
