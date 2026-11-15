package com.pranav.erdb.querybuilder.validation;

import com.pranav.erdb.querybuilder.dialect.SqlDialect;
import com.pranav.erdb.querybuilder.graph.DiagramGraph;
import com.pranav.erdb.querybuilder.graph.GraphNode;
import com.pranav.erdb.querybuilder.graph.NodeType;
import com.pranav.erdb.querybuilder.graph.data.AttributeNodeData;
import com.pranav.erdb.querybuilder.graph.data.ValueKind;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * What a node validator needs: the graph, the Output node the query is built for,
 * and the database the SQL is for (some limits differ per database).
 */
public record ValidationContext(DiagramGraph graph, GraphNode output, SqlDialect dialect) {

    /** "orders.status", for messages */
    public String columnLabel(GraphNode attribute) {
        return graph.entityOf(attribute.id())
                .map(entity -> entity.displayName() + "." + attribute.displayName())
                .orElse(attribute.displayName());
    }

    public ValueKind valueKind(GraphNode attribute) {
        return graph.data(attribute, AttributeNodeData.class).valueKind();
    }

    public Optional<NodeIssue> checkIdentifier(GraphNode node, String what, String value) {
        if (value.length() > dialect.maxIdentifierLength()) {
            return Optional.of(new NodeIssue(node.id(), what + " is longer than " + dialect.maxIdentifierLength()
                    + " characters, the " + dialect.displayName() + " limit"));
        }
        return Optional.empty();
    }

    /**
     * The one node connected into an input, if exactly one node of an accepted type is.
     * Otherwise reports why on the node. The frontend enforces these rules while drawing;
     * they're checked again because saved content can come from elsewhere.
     *
     * @param inputLabel e.g. "this filter's input", used in messages
     * @param acceptsLabel e.g. "an entity, join or filter", used in messages
     */
    public Optional<GraphNode> singleInput(GraphNode node, String handle, Set<NodeType> accepts,
                                           String inputLabel, String acceptsLabel, Issues issues) {
        long count = graph.connectionCount(node.id(), handle);
        if (count == 0) {
            issues.add("Connect " + acceptsLabel + " to " + inputLabel);
            return Optional.empty();
        }
        if (count > 1) {
            issues.add("Connect only one node to " + inputLabel);
            return Optional.empty();
        }
        GraphNode source = graph.source(node.id(), handle).orElseThrow();
        if (!accepts.contains(source.type())) {
            issues.add(capitalize(inputLabel) + " takes " + acceptsLabel);
            return Optional.empty();
        }
        return Optional.of(source);
    }

    private static String capitalize(String text) {
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    /** Collects issues for one node */
    public static final class Issues {
        private final String nodeId;
        private final List<NodeIssue> list = new ArrayList<>();

        public Issues(GraphNode node) {
            this.nodeId = node.id();
        }

        public void add(String message) {
            list.add(new NodeIssue(nodeId, message));
        }

        public void add(Optional<NodeIssue> issue) {
            issue.ifPresent(list::add);
        }

        public List<NodeIssue> toList() {
            return List.copyOf(list);
        }
    }
}
