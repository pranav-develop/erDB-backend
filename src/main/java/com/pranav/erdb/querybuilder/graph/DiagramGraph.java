package com.pranav.erdb.querybuilder.graph;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.*;

/**
 * Read-only view of a VISUAL diagram's nodes and edges, with the lookups the validators
 * and converters need. Mirrors the frontend's graphUtils.
 */
public final class DiagramGraph {

    /** Nodes whose output carries rows of data (Attributes only describe an Entity) */
    private static final Set<NodeType> DATA_SOURCE_TYPES = EnumSet.of(NodeType.ENTITY, NodeType.JOIN, NodeType.FILTER);

    private final Map<String, GraphNode> nodesById;
    private final List<GraphEdge> edges;
    private final ObjectMapper objectMapper;

    private DiagramGraph(Map<String, GraphNode> nodesById, List<GraphEdge> edges, ObjectMapper objectMapper) {
        this.nodesById = nodesById;
        this.edges = edges;
        this.objectMapper = objectMapper;
    }

    /**
     * Nodes of unknown type and edges to missing nodes are skipped.
     */
    public static DiagramGraph fromContent(JsonNode content, ObjectMapper objectMapper) {
        Map<String, GraphNode> nodesById = new LinkedHashMap<>();
        for (JsonNode node : content.path("nodes")) {
            String id = node.path("id").asText(null);
            Optional<NodeType> type = NodeType.parse(node.path("type").asText(null));
            if (id != null && type.isPresent()) {
                nodesById.put(id, new GraphNode(id, type.get(), node.path("data")));
            }
        }

        List<GraphEdge> edges = new ArrayList<>();
        for (JsonNode edge : content.path("edges")) {
            GraphNode source = nodesById.get(edge.path("source").asText(null));
            GraphNode target = nodesById.get(edge.path("target").asText(null));
            if (source == null || target == null) {
                continue;
            }
            String targetHandle = edge.path("targetHandle").asText(null);
            edges.add(new GraphEdge(source.id(), target.id(),
                    targetHandle != null ? targetHandle : HandleId.defaultInput(target.type())));
        }
        return new DiagramGraph(nodesById, edges, objectMapper);
    }

    public Optional<GraphNode> node(String id) {
        return Optional.ofNullable(id).map(nodesById::get);
    }

    public List<GraphNode> nodesOfType(NodeType type) {
        return nodesById.values().stream().filter(node -> node.type() == type).toList();
    }

    /** Nodes connected into the given input of a node, in edge order */
    public List<GraphNode> sources(String nodeId, String handle) {
        return edges.stream()
                .filter(edge -> edge.target().equals(nodeId) && handle.equals(edge.targetHandle()))
                .map(edge -> nodesById.get(edge.source()))
                .toList();
    }

    public Optional<GraphNode> source(String nodeId, String handle) {
        return sources(nodeId, handle).stream().findFirst();
    }

    /** The entity an attribute is linked to, if any */
    public Optional<GraphNode> entityOf(String attributeId) {
        return edges.stream()
                .filter(edge -> edge.source().equals(attributeId))
                .map(edge -> nodesById.get(edge.target()))
                .filter(node -> node.type() == NodeType.ENTITY)
                .findFirst();
    }

    public List<GraphNode> attributesOf(String entityId) {
        return sources(entityId, HandleId.ATTRIBUTES).stream()
                .filter(node -> node.type() == NodeType.ATTRIBUTE)
                .toList();
    }

    /**
     * Entities whose rows flow into a node, followed back through Joins and Filters, in the
     * order they are reached
     */
    public List<GraphNode> upstreamEntities(String nodeId) {
        Set<String> visited = new HashSet<>();
        Set<GraphNode> entities = new LinkedHashSet<>();
        Deque<String> pending = new ArrayDeque<>(List.of(nodeId));

        while (!pending.isEmpty()) {
            String currentId = pending.pop();
            if (!visited.add(currentId)) {
                continue;
            }
            for (GraphEdge edge : edges) {
                if (!edge.target().equals(currentId)) {
                    continue;
                }
                GraphNode source = nodesById.get(edge.source());
                if (!DATA_SOURCE_TYPES.contains(source.type())) {
                    continue;
                }
                if (source.type() == NodeType.ENTITY) {
                    entities.add(source);
                } else {
                    pending.push(source.id());
                }
            }
        }
        return List.copyOf(entities);
    }

    /** Attributes of the entities whose rows flow into a node */
    public List<GraphNode> upstreamAttributes(String nodeId) {
        return upstreamEntities(nodeId).stream()
                .flatMap(entity -> attributesOf(entity.id()).stream())
                .toList();
    }

    /**
     * A node's settings as a typed record. Fields the record doesn't know are ignored.
     *
     * @throws UnreadableNodeDataException when a known field has the wrong shape
     */
    public <T> T data(GraphNode node, Class<T> type) {
        try {
            return objectMapper.treeToValue(node.data(), type);
        } catch (JsonProcessingException | IllegalArgumentException e) {
            throw new UnreadableNodeDataException(node.id(), e);
        }
    }

    /** Number of connections into one input of a node */
    public long connectionCount(String nodeId, String handle) {
        return edges.stream()
                .filter(edge -> edge.target().equals(nodeId) && handle.equals(edge.targetHandle()))
                .count();
    }
}
