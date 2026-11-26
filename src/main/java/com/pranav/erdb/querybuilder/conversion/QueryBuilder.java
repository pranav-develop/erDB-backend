package com.pranav.erdb.querybuilder.conversion;

import com.pranav.erdb.querybuilder.catalog.EntityCatalog;
import com.pranav.erdb.querybuilder.graph.DiagramGraph;
import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.graph.NodeType;
import com.pranav.erdb.querybuilder.ir.SelectQuery;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Builds the database-neutral query (IR) of a validated diagram, starting at its Output node.
 */
@Component
public class QueryBuilder {

    private final Map<NodeType, NodeConverter> converters = new EnumMap<>(NodeType.class);

    public QueryBuilder(List<NodeConverter> converters) {
        converters.forEach(converter -> this.converters.put(converter.supports(), converter));
    }

    /**
     * @param catalog the entities the diagram's Entity nodes pick
     */
    public SelectQuery build(DiagramGraph graph, GraphNode output, EntityCatalog catalog) {
        QueryBuildContext context = new QueryBuildContext(graph, catalog, this::convert);
        context.convert(output);
        return context.toQuery();
    }

    private void convert(GraphNode node, QueryBuildContext context) {
        NodeConverter converter = converters.get(node.type());
        if (converter == null) {
            throw new IllegalStateException("No converter for " + node.type() + " nodes");
        }
        converter.convert(node, context);
    }
}
