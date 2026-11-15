package com.pranav.erdb.querybuilder;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.Map;

/**
 * Builds VISUAL diagram content the way the frontend saves it, for tests.
 */
public class TestDiagram {

    public static final ObjectMapper MAPPER = new ObjectMapper();

    private final ObjectNode content = MAPPER.createObjectNode();
    private final ArrayNode nodes = content.putArray("nodes");
    private final ArrayNode edges = content.putArray("edges");

    public TestDiagram entity(String id, String name) {
        return node(id, "ENTITY", Map.of("name", name));
    }

    public TestDiagram attribute(String id, String name, String attributeType, String entityId) {
        node(id, "ATTRIBUTE", Map.of("name", name, "attributeType", attributeType));
        return edge(id, entityId, "attributes");
    }

    public TestDiagram join(String id, String joinType, String leftEntity, String leftAttribute,
                            String rightEntity, String rightAttribute) {
        node(id, "JOIN", Map.of("name", "Join", "joinType", joinType,
                "leftAttributeId", leftAttribute, "rightAttributeId", rightAttribute));
        edge(leftEntity, id, "left");
        return edge(rightEntity, id, "right");
    }

    public TestDiagram filter(String id, String match, String inputId, List<Map<String, Object>> conditions) {
        node(id, "FILTER", Map.of("name", "Filter", "match", match, "conditions", conditions));
        return edge(inputId, id, "in");
    }

    public static Map<String, Object> condition(String attributeId, String operator, String value) {
        return Map.of("id", attributeId + operator, "attributeId", attributeId, "operator", operator, "value", value);
    }

    public TestDiagram aggregate(String id, String function, String attributeId, String alias, String outputId) {
        node(id, "AGGREGATE", Map.of("name", "Aggregate", "aggregateFunction", function, "alias", alias));
        edge(attributeId, id, "in");
        return edge(id, outputId, "aggregates");
    }

    public TestDiagram output(String id, String inputId, List<String> columnIds, List<String> groupByIds, Integer limit) {
        ObjectNode data = MAPPER.createObjectNode();
        data.put("name", "Output");
        data.set("columnIds", MAPPER.valueToTree(columnIds));
        data.set("groupByIds", MAPPER.valueToTree(groupByIds));
        if (limit != null) {
            data.put("limit", limit);
        }
        addNode(id, "OUTPUT", data);
        return edge(inputId, id, "in");
    }

    public TestDiagram node(String id, String type, Map<String, Object> data) {
        ObjectNode dataNode = MAPPER.valueToTree(data);
        dataNode.put("type", type);
        return addNode(id, type, dataNode);
    }

    private TestDiagram addNode(String id, String type, ObjectNode data) {
        ObjectNode node = nodes.addObject();
        node.put("id", id);
        node.put("type", type);
        node.putObject("position").put("x", 0).put("y", 0);
        node.set("data", data);
        return this;
    }

    public TestDiagram edge(String source, String target, String targetHandle) {
        ObjectNode edge = edges.addObject();
        edge.put("id", source + "-" + target);
        edge.put("source", source);
        edge.put("target", target);
        edge.put("targetHandle", targetHandle);
        return this;
    }

    public ObjectNode build() {
        return content.deepCopy();
    }
}
