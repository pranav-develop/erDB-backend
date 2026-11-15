package com.pranav.erdb.querybuilder;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.pranav.erdb.querybuilder.dialect.PostgresDialect;
import com.pranav.erdb.querybuilder.graph.DiagramGraph;
import com.pranav.erdb.querybuilder.validation.NodeIssue;
import com.pranav.erdb.querybuilder.validation.QueryValidator;
import com.pranav.erdb.querybuilder.validation.validators.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static com.pranav.erdb.querybuilder.TestDiagram.condition;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QueryValidatorTest {

    private final QueryValidator validator = new QueryValidator(List.of(new EntityNodeValidator(),
            new AttributeNodeValidator(), new JoinNodeValidator(), new FilterNodeValidator(),
            new AggregateNodeValidator(), new OutputNodeValidator()));

    private List<NodeIssue> validate(ObjectNode content) {
        return validator.validate(DiagramGraph.fromContent(content, TestDiagram.MAPPER), new PostgresDialect());
    }

    private TestDiagram orders() {
        return new TestDiagram()
                .entity("orders", "orders")
                .attribute("o_id", "id", "INTEGER", "orders")
                .attribute("o_status", "status", "VARCHAR", "orders")
                .attribute("o_paid", "paid", "BOOLEAN", "orders");
    }

    @Test
    void allowsOnlyOneOutputNode() {
        List<NodeIssue> issues = validate(orders()
                .output("out1", "orders", List.of(), List.of(), null)
                .output("out2", "orders", List.of(), List.of(), null)
                .build());
        assertEquals(List.of(NodeIssue.diagram("Use one Output node per diagram (this one has 2)")), issues);
    }

    @Test
    void reportsUnnamedEntitiesAndAttributesUsedByTheQuery() {
        List<NodeIssue> issues = validate(new TestDiagram()
                .entity("e", " ")
                .attribute("a", "", "VARCHAR", "e")
                .output("out", "e", List.of(), List.of(), null)
                .build());
        assertEquals(List.of(
                new NodeIssue("e", "Name this entity; the name is used as the table name"),
                new NodeIssue("a", "Name this attribute; the name is used as the column name")), issues);
    }

    @Test
    void enforcesPostgresIdentifierLength() {
        List<NodeIssue> issues = validate(new TestDiagram()
                .entity("e", "x".repeat(64))
                .attribute("a", "id", "INTEGER", "e")
                .output("out", "e", List.of(), List.of(), null)
                .build());
        assertEquals(List.of(new NodeIssue("e", "Entity name is longer than 63 characters, the Postgres limit")), issues);
    }

    @Test
    void joinNeedsBothEntitiesAndTheirColumns() {
        List<NodeIssue> issues = validate(orders()
                .entity("customers", "customers")
                .attribute("c_id", "id", "INTEGER", "customers")
                .node("j", "JOIN", Map.of("name", "Join", "joinType", "INNER",
                        "leftAttributeId", "c_id", "rightAttributeId", ""))
                .edge("orders", "j", "left")
                .edge("customers", "j", "right")
                .output("out", "j", List.of(), List.of(), null)
                .build());
        assertEquals(List.of(
                new NodeIssue("j", "The left column must be an attribute of orders"),
                new NodeIssue("j", "Choose the right column to join on")), issues);
    }

    @Test
    void filterConditionsMustMatchTheirColumnTypes() {
        List<NodeIssue> issues = validate(orders()
                .filter("f", "ALL", "orders", List.of(
                        condition("o_id", "GREATER_THAN", "abc"),
                        condition("o_status", "EQUALS", " "),
                        condition("o_paid", "GREATER_THAN", "true"),
                        condition("o_id", "CONTAINS", "1"),
                        condition("o_status", "IS_EMPTY", "")))
                .output("out", "f", List.of(), List.of(), null)
                .build());
        assertEquals(List.of(
                new NodeIssue("f", "Condition 1: \"abc\" isn't a number"),
                new NodeIssue("f", "Condition 2: enter a value"),
                new NodeIssue("f", "Condition 3: only = and != work on true/false columns"),
                new NodeIssue("f", "Condition 4: \"contains\" only works on text columns")), issues);
    }

    @Test
    void filterColumnMustComeFromItsInput() {
        List<NodeIssue> issues = validate(orders()
                .entity("other", "other")
                .attribute("x", "x", "VARCHAR", "other")
                .filter("f", "ALL", "orders", List.of(condition("x", "EQUALS", "1")))
                .output("out", "f", List.of(), List.of(), null)
                .build());
        assertEquals(List.of(new NodeIssue("f", "Condition 1: the column isn't available from this filter's input")), issues);
    }

    @Test
    void sumNeedsANumberColumn() {
        List<NodeIssue> issues = validate(orders()
                .output("out", "orders", List.of(), List.of(), null)
                .aggregate("agg", "SUM", "o_status", "", "out")
                .build());
        assertEquals(List.of(new NodeIssue("agg", "Sum needs a number column; orders.status isn't one")), issues);
    }

    @Test
    void groupedOutputColumnsMustBeGrouped() {
        List<NodeIssue> issues = validate(orders()
                .output("out", "orders", List.of("o_status", "o_paid"), List.of("o_status"), 0)
                .aggregate("agg", "COUNT", "o_id", "total", "out")
                .build());
        assertEquals(List.of(
                new NodeIssue("out", "Row limit must be a whole number above 0"),
                new NodeIssue("out", "Add orders.paid to Group by, or remove it from Columns")), issues);
    }

    @Test
    void sameNamedEntitiesCantBeJoined() {
        List<NodeIssue> issues = validate(orders()
                .entity("orders2", "orders")
                .attribute("o2_id", "id", "INTEGER", "orders2")
                .join("j", "INNER", "orders", "o_id", "orders2", "o2_id")
                .output("out", "j", List.of(), List.of(), null)
                .build());
        assertEquals(List.of(new NodeIssue("j", "Join two entities with different names; both are named orders")), issues);
    }

    @Test
    void inputsTakeOneNodeOfTheRightType() {
        List<NodeIssue> twoInputs = validate(orders()
                .entity("customers", "customers")
                .attribute("c_id", "id", "INTEGER", "customers")
                .output("out", "orders", List.of(), List.of(), null)
                .edge("customers", "out", "in")
                .build());
        assertEquals(List.of(new NodeIssue("out", "Connect only one node to the Output")), twoInputs);

        List<NodeIssue> wrongType = validate(orders()
                .output("out", "o_id", List.of(), List.of(), null)
                .build());
        assertEquals(List.of(new NodeIssue("out", "The Output takes an entity, join or filter")), wrongType);
    }

    @Test
    void unreadableSettingsAreReportedOnTheNode() {
        List<NodeIssue> issues = validate(orders()
                .node("out", "OUTPUT", Map.of("name", "Output", "limit", "abc"))
                .edge("orders", "out", "in")
                .build());
        assertEquals(List.of(new NodeIssue("out", "This node's settings are invalid; change them and save again")), issues);
    }

    @Test
    void outputNeedsAnInput() {
        List<NodeIssue> issues = validate(orders()
                .node("out", "OUTPUT", Map.of("name", "Output"))
                .build());
        assertTrue(issues.contains(new NodeIssue("out", "Connect an entity, join or filter to the Output")));
    }
}
