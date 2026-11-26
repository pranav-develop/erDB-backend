package com.pranav.erdb.querybuilder;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.pranav.erdb.querybuilder.catalog.EntityCatalog;
import com.pranav.erdb.querybuilder.dialect.PostgresDialect;
import com.pranav.erdb.querybuilder.graph.DiagramGraph;
import com.pranav.erdb.querybuilder.validation.NodeIssue;
import com.pranav.erdb.querybuilder.validation.QueryValidator;
import com.pranav.erdb.querybuilder.validation.validators.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static com.pranav.erdb.querybuilder.TestDiagram.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QueryValidatorTest {

    private final QueryValidator validator = new QueryValidator(List.of(new EntityNodeValidator(),
            new JoinNodeValidator(), new FilterNodeValidator(), new AggregateNodeValidator(), new OutputNodeValidator()));

    private final EntityCatalog catalog = catalog(
            table("e-orders", "orders", column("id", "integer"), column("status", "text"), column("paid", "boolean")),
            table("e-customers", "customers", column("id", "bigint")));

    private List<NodeIssue> validate(ObjectNode content) {
        return validator.validate(DiagramGraph.fromContent(content, TestDiagram.MAPPER), new PostgresDialect(), catalog);
    }

    private TestDiagram orders() {
        return new TestDiagram().entity("orders", "e-orders");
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
    void entityMustBePickedFromTheDiagramsDatabase() {
        List<NodeIssue> unpicked = validate(new TestDiagram()
                .node("e", "ENTITY", Map.of("name", "Entity"))
                .output("out", "e", List.of(), List.of(), null)
                .build());
        assertEquals(new NodeIssue("e", "Choose an entity"), unpicked.get(0));

        List<NodeIssue> otherDatabase = validate(new TestDiagram()
                .entity("e", "e-elsewhere")
                .output("out", "e", List.of(), List.of(), null)
                .build());
        assertEquals(new NodeIssue("e", "This entity isn't in Main DB; choose another"), otherDatabase.get(0));
    }

    @Test
    void joinNeedsBothEntitiesAndTheirColumns() {
        List<NodeIssue> issues = validate(orders()
                .entity("customers", "e-customers")
                .node("j", "JOIN", Map.of("name", "Join", "joinType", "INNER",
                        "leftColumn", ref("customers", "id")))
                .edge("orders", "j", "left")
                .edge("customers", "j", "right")
                .output("out", "j", List.of(), List.of(), null)
                .build());
        assertEquals(List.of(
                new NodeIssue("j", "The left column must be a column of orders"),
                new NodeIssue("j", "Choose the right column to join on")), issues);
    }

    @Test
    void filterConditionsMustMatchTheirColumnTypes() {
        List<NodeIssue> issues = validate(orders()
                .filter("f", "ALL", "orders", List.of(
                        condition("orders", "id", "GREATER_THAN", "abc"),
                        condition("orders", "status", "EQUALS", " "),
                        condition("orders", "paid", "GREATER_THAN", "true"),
                        condition("orders", "id", "CONTAINS", "1"),
                        condition("orders", "status", "IS_EMPTY", "")))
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
                .entity("customers", "e-customers")
                .filter("f", "ALL", "orders", List.of(condition("customers", "id", "EQUALS", "1")))
                .output("out", "f", List.of(), List.of(), null)
                .build());
        assertEquals(List.of(new NodeIssue("f", "Condition 1: the column isn't available from this filter's input")), issues);
    }

    @Test
    void columnsRemovedByASyncAreReported() {
        List<NodeIssue> issues = validate(orders()
                .filter("f", "ALL", "orders", List.of(condition("orders", "discount", "EQUALS", "1")))
                .output("out", "f", List.of(ref("orders", "discount")), List.of(), null)
                .build());
        assertEquals(List.of(
                new NodeIssue("out", "orders.discount no longer exists; remove it from Columns"),
                new NodeIssue("f", "Condition 1: orders.discount no longer exists")), issues);
    }

    @Test
    void sumNeedsANumberColumn() {
        List<NodeIssue> issues = validate(orders()
                .output("out", "orders", List.of(), List.of(), null)
                .aggregate("agg", "SUM", "orders", "status", "", "out")
                .build());
        assertEquals(List.of(new NodeIssue("agg", "Sum needs a number column; orders.status isn't one")), issues);
    }

    @Test
    void aggregateNeedsAColumn() {
        List<NodeIssue> issues = validate(orders()
                .output("out", "orders", List.of(), List.of(), null)
                .node("agg", "AGGREGATE", Map.of("name", "Aggregate", "aggregateFunction", "COUNT"))
                .edge("agg", "out", "aggregates")
                .build());
        assertEquals(List.of(new NodeIssue("agg", "Choose a column to aggregate")), issues);
    }

    @Test
    void groupedOutputColumnsMustBeGrouped() {
        List<NodeIssue> issues = validate(orders()
                .output("out", "orders", List.of(ref("orders", "status"), ref("orders", "paid")),
                        List.of(ref("orders", "status")), 0)
                .aggregate("agg", "COUNT", "orders", "id", "total", "out")
                .build());
        assertEquals(List.of(
                new NodeIssue("out", "Row limit must be a whole number above 0"),
                new NodeIssue("out", "Add orders.paid to Group by, or remove it from Columns")), issues);
    }

    @Test
    void sameEntityTwiceNeedsAnAliasOnEach() {
        List<NodeIssue> issues = validate(orders()
                .entity("orders2", "e-orders", "o2")
                .join("j", "INNER", "orders", "id", "orders2", "id")
                .output("out", "j", List.of(), List.of(), null)
                .build());
        assertEquals(List.of(new NodeIssue("orders",
                "Give this entity an alias; orders is used more than once in this query")), issues);
    }

    @Test
    void aliasesMustBeUniqueAndNotATableName() {
        List<NodeIssue> repeated = validate(new TestDiagram()
                .entity("a", "e-orders", "o")
                .entity("b", "e-orders", "o")
                .join("j", "INNER", "a", "id", "b", "id")
                .output("out", "j", List.of(), List.of(), null)
                .build());
        assertEquals(List.of(
                new NodeIssue("a", "The alias o is used by another entity; choose another"),
                new NodeIssue("b", "The alias o is used by another entity; choose another")), repeated);

        List<NodeIssue> tableName = validate(new TestDiagram()
                .entity("a", "e-orders")
                .entity("b", "e-customers", "orders")
                .join("j", "INNER", "a", "id", "b", "id")
                .output("out", "j", List.of(), List.of(), null)
                .build());
        assertEquals(List.of(new NodeIssue("b",
                "The alias orders is the name of another entity in this query; choose another")), tableName);
    }

    @Test
    void aliasMustBeAPlainIdentifier() {
        List<NodeIssue> issues = validate(new TestDiagram()
                .entity("a", "e-orders", "1 bad")
                .output("out", "a", List.of(), List.of(), null)
                .build());
        assertEquals(List.of(new NodeIssue("a",
                "Use letters, digits and _ in the alias, starting with a letter or _ (at most 63)")), issues);
    }

    @Test
    void inputsTakeOneNodeOfTheRightType() {
        List<NodeIssue> twoInputs = validate(orders()
                .entity("customers", "e-customers")
                .output("out", "orders", List.of(), List.of(), null)
                .edge("customers", "out", "in")
                .build());
        assertEquals(List.of(new NodeIssue("out", "Connect only one node to the Output")), twoInputs);

        List<NodeIssue> wrongType = validate(orders()
                .node("r", "RELATIONSHIP", Map.of("name", "Relationship"))
                .output("out", "r", List.of(), List.of(), null)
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
