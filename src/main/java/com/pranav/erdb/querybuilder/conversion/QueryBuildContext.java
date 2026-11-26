package com.pranav.erdb.querybuilder.conversion;

import com.pranav.erdb.querybuilder.catalog.CatalogEntity;
import com.pranav.erdb.querybuilder.catalog.EntityCatalog;
import com.pranav.erdb.querybuilder.graph.DiagramGraph;
import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.graph.data.ColumnRefData;
import com.pranav.erdb.querybuilder.graph.data.EntityNodeData;
import com.pranav.erdb.querybuilder.ir.*;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * The query being built while converters walk back from the Output node.
 */
public final class QueryBuildContext {

    private final DiagramGraph graph;
    private final EntityCatalog catalog;
    private final BiConsumer<GraphNode, QueryBuildContext> dispatcher;

    private TableRef from;
    private final List<JoinClause> joins = new ArrayList<>();
    private final List<Condition> conditions = new ArrayList<>();
    private final List<SelectItem> select = new ArrayList<>();
    private final List<ColumnRef> groupBy = new ArrayList<>();
    private Integer limit;

    QueryBuildContext(DiagramGraph graph, EntityCatalog catalog, BiConsumer<GraphNode, QueryBuildContext> dispatcher) {
        this.graph = graph;
        this.catalog = catalog;
        this.dispatcher = dispatcher;
    }

    public DiagramGraph graph() {
        return graph;
    }

    /** Converts another node (typically one feeding the current node) into this query */
    public void convert(GraphNode node) {
        dispatcher.accept(node, this);
    }

    public EntityCatalog catalog() {
        return catalog;
    }

    /** The table of the entity an Entity node picks, with the node's alias */
    public TableRef table(GraphNode entityNode) {
        CatalogEntity entity = entity(entityNode);
        return new TableRef(entity.schemaName(), entity.name(), alias(entityNode));
    }

    /** A chosen column, qualified with its Entity node's alias or its entity's schema and table */
    public ColumnRef column(ColumnRefData ref) {
        GraphNode entityNode = graph.node(ref.nodeId())
                .orElseThrow(() -> new IllegalStateException("Unknown node " + ref.nodeId()));
        CatalogEntity entity = entity(entityNode);
        return new ColumnRef(entity.schemaName(), entity.name(), alias(entityNode), ref.column());
    }

    private String alias(GraphNode entityNode) {
        return graph.data(entityNode, EntityNodeData.class).aliasOrNull();
    }

    private CatalogEntity entity(GraphNode entityNode) {
        return catalog.entityOf(entityNode, graph)
                .orElseThrow(() -> new IllegalStateException("Node " + entityNode.id() + " picks no known entity"));
    }

    public void setFrom(TableRef table) {
        if (from == null) {
            from = table;
        }
    }

    public void addJoin(JoinClause join) {
        joins.add(join);
    }

    /** Conditions from different filters all apply (AND) */
    public void addCondition(Condition condition) {
        conditions.add(condition);
    }

    public void addSelect(SelectItem item) {
        select.add(item);
    }

    public void addGroupBy(ColumnRef column) {
        groupBy.add(column);
    }

    public void setLimit(Integer limit) {
        this.limit = limit;
    }

    SelectQuery toQuery() {
        Condition where = conditions.isEmpty() ? null : Condition.all(conditions);
        return new SelectQuery(from, List.copyOf(joins), where, List.copyOf(select), List.copyOf(groupBy), limit);
    }
}
