package com.pranav.erdb.querybuilder.conversion;

import com.pranav.erdb.querybuilder.graph.DiagramGraph;
import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.ir.*;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * The query being built while converters walk back from the Output node.
 */
public final class QueryBuildContext {

    private final DiagramGraph graph;
    private final BiConsumer<GraphNode, QueryBuildContext> dispatcher;

    private TableRef from;
    private final List<JoinClause> joins = new ArrayList<>();
    private final List<Condition> conditions = new ArrayList<>();
    private final List<SelectItem> select = new ArrayList<>();
    private final List<ColumnRef> groupBy = new ArrayList<>();
    private Integer limit;

    QueryBuildContext(DiagramGraph graph, BiConsumer<GraphNode, QueryBuildContext> dispatcher) {
        this.graph = graph;
        this.dispatcher = dispatcher;
    }

    public DiagramGraph graph() {
        return graph;
    }

    /** Converts another node (typically one feeding the current node) into this query */
    public void convert(GraphNode node) {
        dispatcher.accept(node, this);
    }

    /** Column of an Attribute node: its entity's name as the table, its own name as the column */
    public ColumnRef column(String attributeId) {
        GraphNode attribute = graph.node(attributeId)
                .orElseThrow(() -> new IllegalStateException("Unknown attribute " + attributeId));
        GraphNode entity = graph.entityOf(attributeId)
                .orElseThrow(() -> new IllegalStateException("Attribute " + attributeId + " has no entity"));
        return new ColumnRef(entity.name(), attribute.name());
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
