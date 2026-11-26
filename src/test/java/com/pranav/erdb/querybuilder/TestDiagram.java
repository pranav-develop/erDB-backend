package com.pranav.erdb.querybuilder;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.pranav.erdb.querybuilder.catalog.CatalogColumn;
import com.pranav.erdb.querybuilder.catalog.CatalogEntity;
import com.pranav.erdb.querybuilder.catalog.EntityCatalog;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Builds VISUAL diagram content the way the frontend saves it, and the catalog of entities
 * it picks, for tests.
 */
public class TestDiagram {

    public static final ObjectMapper MAPPER = new ObjectMapper();

    private final ObjectNode content = MAPPER.createObjectNode();
    private final ArrayNode nodes = content.putArray("nodes");
    private final ArrayNode edges = content.putArray("edges");

    /** An Entity node picking an entity */
    public TestDiagram entity(String nodeId, String entityId) {
        ObjectNode data = MAPPER.createObjectNode();
        data.put("name", nodeId);
        data.put("type", "ENTITY");
        data.put("entityId", entityId);
        return addNode(nodeId, "ENTITY", data);
    }

    /** An Entity node that refers to its table by an alias */
    public TestDiagram entity(String nodeId, String entityId, String alias) {
        ObjectNode data = MAPPER.createObjectNode();
        data.put("name", nodeId);
        data.put("type", "ENTITY");
        data.put("entityId", entityId);
        data.put("alias", alias);
        return addNode(nodeId, "ENTITY", data);
    }

    /** A column chosen in a node: {nodeId, column} */
    public static Map<String, Object> ref(String nodeId, String column) {
        return Map.of("nodeId", nodeId, "column", column);
    }

    public TestDiagram join(String id, String joinType, String leftNode, String leftColumn,
                            String rightNode, String rightColumn) {
        node(id, "JOIN", Map.of("name", "Join", "joinType", joinType,
                "leftColumn", ref(leftNode, leftColumn), "rightColumn", ref(rightNode, rightColumn)));
        edge(leftNode, id, "left");
        return edge(rightNode, id, "right");
    }

    public TestDiagram filter(String id, String match, String inputId, List<Map<String, Object>> conditions) {
        node(id, "FILTER", Map.of("name", "Filter", "match", match, "conditions", conditions));
        return edge(inputId, id, "in");
    }

    public static Map<String, Object> condition(String nodeId, String column, String operator, String value) {
        return Map.of("id", nodeId + column + operator, "column", ref(nodeId, column), "operator", operator,
                "value", value);
    }

    public TestDiagram aggregate(String id, String function, String nodeId, String column, String alias,
                                 String outputId) {
        node(id, "AGGREGATE", Map.of("name", "Aggregate", "aggregateFunction", function,
                "column", ref(nodeId, column), "alias", alias));
        return edge(id, outputId, "aggregates");
    }

    public TestDiagram output(String id, String inputId, List<Map<String, Object>> columns,
                              List<Map<String, Object>> groupBy, Integer limit) {
        ObjectNode data = MAPPER.createObjectNode();
        data.put("name", "Output");
        data.set("columns", MAPPER.valueToTree(columns));
        data.set("groupBy", MAPPER.valueToTree(groupBy));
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

    /** An entity in the "public" schema */
    public static CatalogEntity table(String id, String name, CatalogColumn... columns) {
        return new CatalogEntity(id, "public", name, List.of(columns));
    }

    public static CatalogColumn column(String name, String dataType) {
        return new CatalogColumn(name, dataType, false);
    }

    public static EntityCatalog catalog(CatalogEntity... entities) {
        return new EntityCatalog("Main DB", Arrays.stream(entities)
                .collect(Collectors.toMap(CatalogEntity::id, Function.identity())));
    }
}
