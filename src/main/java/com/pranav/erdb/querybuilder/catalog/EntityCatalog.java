package com.pranav.erdb.querybuilder.catalog;

import com.pranav.erdb.querybuilder.graph.DiagramGraph;
import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.graph.NodeType;
import com.pranav.erdb.querybuilder.graph.UnreadableNodeDataException;
import com.pranav.erdb.querybuilder.graph.data.ColumnRefData;
import com.pranav.erdb.querybuilder.graph.data.EntityNodeData;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * The entities a diagram's Entity nodes pick, from the diagram's database. An Entity node whose
 * entity isn't here picked nothing, or an entity of another database.
 *
 * @param databaseName for messages
 * @param entities     by id, sorted so the catalog serialises the same way every time
 */
public record EntityCatalog(String databaseName, SortedMap<String, CatalogEntity> entities) {

    public EntityCatalog(String databaseName, Map<String, CatalogEntity> entities) {
        this(databaseName, (SortedMap<String, CatalogEntity>) new TreeMap<>(entities));
    }

    public static EntityCatalog empty(String databaseName) {
        return new EntityCatalog(databaseName, Map.of());
    }

    /** The entity an Entity node picks, if it's in this catalog */
    public Optional<CatalogEntity> entityOf(GraphNode entityNode, DiagramGraph graph) {
        if (entityNode.type() != NodeType.ENTITY) {
            return Optional.empty();
        }
        String entityId = graph.data(entityNode, EntityNodeData.class).entityId();
        return Optional.ofNullable(entityId).map(entities::get);
    }

    /** True when an Entity node picks an entity of this catalog; false for unreadable settings too */
    public boolean isPicked(GraphNode entityNode, DiagramGraph graph) {
        try {
            return entityOf(entityNode, graph).isPresent();
        } catch (UnreadableNodeDataException e) {
            return false;
        }
    }

    /** The column a reference points at, if its node is an Entity node and the column exists */
    public Optional<CatalogColumn> resolve(ColumnRefData ref, DiagramGraph graph) {
        if (ref == null || ref.nodeId() == null || ref.column() == null) {
            return Optional.empty();
        }
        return graph.node(ref.nodeId())
                .flatMap(node -> entityOf(node, graph))
                .flatMap(entity -> entity.column(ref.column()));
    }

    /** Columns of the entity an Entity node picks; empty when it picks none of this catalog's */
    public List<ColumnRefData> columnsOf(GraphNode entityNode, DiagramGraph graph) {
        return entityOf(entityNode, graph).stream()
                .flatMap(entity -> entity.columns().stream()
                        .map(column -> new ColumnRefData(entityNode.id(), column.name())))
                .toList();
    }

    /** Columns of the entities whose rows flow into a node, in the order the entities are reached */
    public List<ColumnRefData> upstreamColumns(String nodeId, DiagramGraph graph) {
        return graph.upstreamEntities(nodeId).stream()
                .flatMap(node -> columnsOf(node, graph).stream())
                .toList();
    }

    /** The picked entity's name, or the node's name when it picks none of this catalog's */
    public String entityName(GraphNode entityNode, DiagramGraph graph) {
        return entityOf(entityNode, graph).map(CatalogEntity::name).orElse(entityNode.displayName());
    }

    /**
     * "orders.status" (or "o2.status" when the Entity node has an alias), for messages; the column
     * name alone when its entity can't be found
     */
    public String label(ColumnRefData ref, DiagramGraph graph) {
        return graph.node(ref.nodeId())
                .filter(node -> entityOf(node, graph).isPresent())
                .map(node -> Optional.ofNullable(graph.data(node, EntityNodeData.class).aliasOrNull())
                        .orElseGet(() -> entityName(node, graph)) + "." + ref.column())
                .orElse(ref.column());
    }
}
