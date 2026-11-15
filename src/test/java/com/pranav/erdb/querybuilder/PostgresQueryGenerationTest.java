package com.pranav.erdb.querybuilder;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.pranav.erdb.querybuilder.conversion.QueryBuilder;
import com.pranav.erdb.querybuilder.conversion.converters.*;
import com.pranav.erdb.querybuilder.dialect.PostgresDialect;
import com.pranav.erdb.querybuilder.dialect.SqlRenderer;
import com.pranav.erdb.querybuilder.graph.DiagramGraph;
import com.pranav.erdb.querybuilder.graph.NodeType;
import com.pranav.erdb.querybuilder.validation.QueryValidator;
import com.pranav.erdb.querybuilder.validation.validators.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.pranav.erdb.querybuilder.TestDiagram.condition;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Diagram content in, exact Postgres SQL out: validation, conversion to the IR and rendering together.
 */
class PostgresQueryGenerationTest {

    private final QueryValidator validator = new QueryValidator(List.of(new EntityNodeValidator(),
            new AttributeNodeValidator(), new JoinNodeValidator(), new FilterNodeValidator(),
            new AggregateNodeValidator(), new OutputNodeValidator()));
    private final QueryBuilder builder = new QueryBuilder(List.of(new EntityNodeConverter(),
            new JoinNodeConverter(), new FilterNodeConverter(), new AggregateNodeConverter(), new OutputNodeConverter()));
    private final SqlRenderer renderer = new SqlRenderer();
    private final PostgresDialect postgres = new PostgresDialect();

    /** orders(id INTEGER, status VARCHAR, customer_id INTEGER) and customers(id INTEGER, name VARCHAR) */
    private TestDiagram ordersAndCustomers() {
        return new TestDiagram()
                .entity("orders", "orders")
                .attribute("o_id", "id", "INTEGER", "orders")
                .attribute("o_status", "status", "VARCHAR", "orders")
                .attribute("o_customer", "customer_id", "INTEGER", "orders")
                .entity("customers", "customers")
                .attribute("c_id", "id", "INTEGER", "customers")
                .attribute("c_name", "name", "VARCHAR", "customers");
    }

    private String sql(ObjectNode content) {
        DiagramGraph graph = DiagramGraph.fromContent(content, TestDiagram.MAPPER);
        assertEquals(List.of(), validator.validate(graph, postgres), "diagram should be valid");
        return renderer.render(builder.build(graph, graph.nodesOfType(NodeType.OUTPUT).get(0)), postgres);
    }

    @Test
    void singleEntityListsEveryColumn() {
        String sql = sql(ordersAndCustomers().output("out", "orders", List.of(), List.of(), null).build());
        assertEquals("""
                SELECT "orders"."id", "orders"."status", "orders"."customer_id"
                FROM "orders\"""", sql);
    }

    @Test
    void joinFilterChosenColumnsAndLimit() {
        String sql = sql(ordersAndCustomers()
                .join("j", "LEFT", "orders", "o_customer", "customers", "c_id")
                .filter("f", "ALL", "j", List.of(
                        condition("o_status", "EQUALS", "shipped"),
                        condition("o_id", "GREATER_THAN", "100")))
                .output("out", "f", List.of("c_name", "o_id"), List.of(), 50)
                .build());
        assertEquals("""
                SELECT "customers"."name", "orders"."id"
                FROM "orders"
                LEFT JOIN "customers" ON "orders"."customer_id" = "customers"."id"
                WHERE "orders"."status" = 'shipped'
                  AND "orders"."id" > 100
                LIMIT 50""", sql);
    }

    @Test
    void anyFilterChainedAfterAllFilterIsParenthesised() {
        String sql = sql(ordersAndCustomers()
                .filter("f1", "ALL", "orders", List.of(condition("o_status", "NOT_EQUALS", "cancelled")))
                .filter("f2", "ANY", "f1", List.of(
                        condition("o_id", "LESS_THAN_OR_EQUAL", "10"),
                        condition("o_status", "IS_EMPTY", "")))
                .output("out", "f2", List.of("o_id"), List.of(), null)
                .build());
        assertEquals("""
                SELECT "orders"."id"
                FROM "orders"
                WHERE "orders"."status" <> 'cancelled'
                  AND ("orders"."id" <= 10 OR "orders"."status" IS NULL)""", sql);
    }

    @Test
    void aggregatesWithGroupBy() {
        String sql = sql(ordersAndCustomers()
                .output("out", "orders", List.of(), List.of("o_status"), null)
                .aggregate("count", "COUNT", "o_id", "total_orders", "out")
                .aggregate("sum", "SUM", "o_customer", "", "out")
                .build());
        assertEquals("""
                SELECT "orders"."status", COUNT("orders"."id") AS "total_orders", SUM("orders"."customer_id")
                FROM "orders"
                GROUP BY "orders"."status\"""", sql);
    }

    @Test
    void namesAndValuesAreQuotedAndEscaped() {
        String sql = sql(new TestDiagram()
                .entity("t", "order \"items\"")
                .attribute("a", "it's", "VARCHAR", "t")
                .attribute("b", "flag", "BOOLEAN", "t")
                .filter("f", "ALL", "t", List.of(
                        condition("a", "EQUALS", "O'Brien"),
                        condition("a", "CONTAINS", "50%_off\\"),
                        condition("b", "EQUALS", "true")))
                .output("out", "f", List.of("a"), List.of(), null)
                .build());
        // Plain strings: the expected SQL contains """, which would end a text block
        String table = "\"order \"\"items\"\"\"";
        assertEquals(String.join("\n",
                "SELECT " + table + ".\"it's\"",
                "FROM " + table,
                "WHERE " + table + ".\"it's\" = 'O''Brien'",
                "  AND " + table + ".\"it's\" ILIKE '%50\\%\\_off\\\\%' ESCAPE '\\'",
                "  AND " + table + ".\"flag\" = TRUE"), sql);
    }

    @Test
    void nodesNotFeedingTheOutputAreIgnored() {
        String sql = sql(ordersAndCustomers()
                .node("stray", "FILTER", java.util.Map.of("name", "Unfinished", "match", "ALL",
                        "conditions", List.of(condition("missing", "EQUALS", "")))) // invalid, but not used
                .output("out", "customers", List.of("c_name"), List.of(), null)
                .build());
        assertTrue(sql.startsWith("SELECT \"customers\".\"name\""));
    }
}
