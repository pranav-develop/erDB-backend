package com.pranav.erdb.querybuilder.graph;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.pranav.erdb.entity.enums.DiagramType;
import com.pranav.erdb.querybuilder.catalog.EntityCatalog;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/**
 * SHA-256 of the query-relevant part of a diagram's content. Saves with the same fingerprint
 * skip regeneration, so layout-only changes (moving or collapsing nodes) never rebuild the query.
 * Key order in the stored JSON doesn't matter: objects are written with sorted keys.
 */
@Component
public class QueryFingerprint {

    /** Node settings that only affect how the canvas looks */
    private static final Set<String> LAYOUT_ONLY_FIELDS = Set.of("collapsed");

    private final ObjectMapper objectMapper;

    public QueryFingerprint(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * @param catalog the entities a VISUAL diagram's Entity nodes pick, so a sync that changes
     *                their columns changes the fingerprint; ignored for QUERY diagrams
     */
    public String of(DiagramType type, JsonNode content, EntityCatalog catalog) {
        if (type == DiagramType.QUERY) {
            return sha256("sql:" + content.path("sql").asText("").trim());
        }
        ObjectNode relevant = queryRelevantPart(content);
        relevant.set("entities", objectMapper.valueToTree(catalog.entities()));
        return sha256(canonical(relevant));
    }

    private ObjectNode queryRelevantPart(JsonNode content) {
        Map<String, NodeType> typesById = new HashMap<>();
        List<ObjectNode> nodes = new ArrayList<>();
        for (JsonNode node : content.path("nodes")) {
            ObjectNode data = node.path("data").isObject()
                    ? ((ObjectNode) node.path("data")).deepCopy()
                    : objectMapper.createObjectNode();
            data.remove(LAYOUT_ONLY_FIELDS);
            ObjectNode relevant = objectMapper.createObjectNode();
            relevant.put("id", node.path("id").asText());
            relevant.put("type", node.path("type").asText());
            relevant.set("data", data);
            nodes.add(relevant);
            NodeType.parse(node.path("type").asText()).ifPresent(type -> typesById.put(node.path("id").asText(), type));
        }
        nodes.sort(Comparator.comparing(node -> node.path("id").asText()));

        List<String> edges = new ArrayList<>();
        for (JsonNode edge : content.path("edges")) {
            String target = edge.path("target").asText();
            String handle = edge.path("targetHandle").asText(null);
            if (handle == null && typesById.containsKey(target)) {
                handle = HandleId.defaultInput(typesById.get(target));
            }
            edges.add(edge.path("source").asText() + "->" + target + ":" + handle);
        }
        Collections.sort(edges);

        ObjectNode relevant = objectMapper.createObjectNode();
        ArrayNode nodesNode = relevant.putArray("nodes");
        nodes.forEach(nodesNode::add);
        ArrayNode edgesNode = relevant.putArray("edges");
        edges.forEach(edgesNode::add);
        return relevant;
    }

    /** JSON text with object keys sorted at every level */
    private String canonical(JsonNode node) {
        try {
            return objectMapper.writeValueAsString(sorted(node));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Couldn't serialise diagram content", e);
        }
    }

    private Object sorted(JsonNode node) {
        if (node.isObject()) {
            Map<String, Object> map = new TreeMap<>();
            node.fields().forEachRemaining(field -> map.put(field.getKey(), sorted(field.getValue())));
            return map;
        }
        if (node.isArray()) {
            List<Object> list = new ArrayList<>();
            node.forEach(child -> list.add(sorted(child)));
            return list;
        }
        return node;
    }

    private String sha256(String text) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
