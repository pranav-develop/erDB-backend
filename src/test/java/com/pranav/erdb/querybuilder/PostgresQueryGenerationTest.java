package com.pranav.erdb.querybuilder;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.pranav.erdb.querybuilder.catalog.EntityCatalog;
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
import java.util.Map;

import static com.pranav.erdb.querybuilder.TestDiagram.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Diagram content in, exact Postgres SQL out: validation, conversion to the IR and rendering together.
 */
class PostgresQueryGenerationTest {

    private final QueryValidator validator = new QueryValidator(List.of(new EntityNodeValidator(),
            new JoinNodeValidator(), new FilterNodeValidator(), new AggregateNodeValidator(), new OutputNodeValidator()));
    private final QueryBuilder builder = new QueryBuilder(List.of(new EntityNodeConverter(),
            new JoinNodeConverter(), new FilterNodeConverter(), new AggregateNodeConverter(), new OutputNodeConverter()));
    private final SqlRenderer renderer = new SqlRenderer();
    private final PostgresDialect postgres = new PostgresDialect();

    /** public.orders(id, status, customer_id) and public.customers(id, name) */
    private final EntityCatalog ordersAndCustomers = catalog(
            table("e-orders", "orders", column("id", "integer"), column("status", "character varying(20)"),
                    column("customer_id", "integer")),
            table("e-customers", "customers", column("id", "integer"), column("name", "text")));

    private TestDiagram diagram() {
        return new TestDiagram()
                .entity("orders", "e-orders")
                .entity("customers", "e-customers");
    }

    private String sql(ObjectNode content, EntityCatalog catalog) {
        DiagramGraph graph = DiagramGraph.fromContent(content, TestDiagram.MAPPER);
        assertEquals(List.of(), validator.validate(graph, postgres, catalog), "diagram should be valid");
        return renderer.render(builder.build(graph, graph.nodesOfType(NodeType.OUTPUT).get(0), catalog), postgres);
    }

    @Test
    void singleEntityListsEveryColumnWithItsSchema() {
        String sql = sql(diagram().output("out", "orders", List.of(), List.of(), null).build(), ordersAndCustomers);
        assertEquals("""
                SELECT "public"."orders"."id", "public"."orders"."status", "public"."orders"."customer_id"
                FROM "public"."orders\"""", sql);
    }

    @Test
    void selfJoinUsesAliases() {
        String sql = sql(new TestDiagram()
                .entity("o", "e-orders", "o")
                .entity("o2", "e-orders", "o2")
                .join("j", "INNER", "o", "customer_id", "o2", "customer_id")
                .filter("f", "ALL", "j", List.of(condition("o2", "status", "EQUALS", "shipped")))
                .output("out", "f", List.of(ref("o", "id"), ref("o2", "id")), List.of(), null)
                .build(), ordersAndCustomers);
        assertEquals("""
                SELECT "o"."id", "o2"."id"
                FROM "public"."orders" AS "o"
                INNER JOIN "public"."orders" AS "o2" ON "o"."customer_id" = "o2"."customer_id"
                WHERE "o2"."status" = 'shipped'""", sql);
    }

    @Test
    void joinFilterChosenColumnsAndLimit() {
        String sql = sql(diagram()
                .join("j", "LEFT", "orders", "customer_id", "customers", "id")
                .filter("f", "ALL", "j", List.of(
                        condition("orders", "status", "EQUALS", "shipped"),
                        condition("orders", "id", "GREATER_THAN", "100")))
                .output("out", "f", List.of(ref("customers", "name"), ref("orders", "id")), List.of(), 50)
                .build(), ordersAndCustomers);
        assertEquals("""
                SELECT "public"."customers"."name", "public"."orders"."id"
                FROM "public"."orders"
                LEFT JOIN "public"."customers" ON "public"."orders"."customer_id" = "public"."customers"."id"
                WHERE "public"."orders"."status" = 'shipped'
                  AND "public"."orders"."id" > 100
                LIMIT 50""", sql);
    }

    @Test
    void anyFilterChainedAfterAllFilterIsParenthesised() {
        String sql = sql(diagram()
                .filter("f1", "ALL", "orders", List.of(condition("orders", "status", "NOT_EQUALS", "cancelled")))
                .filter("f2", "ANY", "f1", List.of(
                        condition("orders", "id", "LESS_THAN_OR_EQUAL", "10"),
                        condition("orders", "status", "IS_EMPTY", "")))
                .output("out", "f2", List.of(ref("orders", "id")), List.of(), null)
                .build(), ordersAndCustomers);
        assertEquals("""
                SELECT "public"."orders"."id"
                FROM "public"."orders"
                WHERE "public"."orders"."status" <> 'cancelled'
                  AND ("public"."orders"."id" <= 10 OR "public"."orders"."status" IS NULL)""", sql);
    }

    @Test
    void aggregatesWithGroupBy() {
        String sql = sql(diagram()
                .output("out", "orders", List.of(), List.of(ref("orders", "status")), null)
                .aggregate("count", "COUNT", "orders", "id", "total_orders", "out")
                .aggregate("sum", "SUM", "orders", "customer_id", "", "out")
                .build(), ordersAndCustomers);
        assertEquals("""
                SELECT "public"."orders"."status", COUNT("public"."orders"."id") AS "total_orders", \
                SUM("public"."orders"."customer_id")
                FROM "public"."orders"
                GROUP BY "public"."orders"."status\"""", sql);
    }

    @Test
    void namesAndValuesAreQuotedAndEscaped() {
        EntityCatalog catalog = catalog(table("e-items", "order \"items\"",
                column("it's", "text"), column("flag", "boolean")));
        String sql = sql(new TestDiagram()
                .entity("t", "e-items")
                .filter("f", "ALL", "t", List.of(
                        condition("t", "it's", "EQUALS", "O'Brien"),
                        condition("t", "it's", "CONTAINS", "50%_off\\"),
                        condition("t", "flag", "EQUALS", "true")))
                .output("out", "f", List.of(ref("t", "it's")), List.of(), null)
                .build(), catalog);
        // Plain strings: the expected SQL contains """, which would end a text block
        String table = "\"public\".\"order \"\"items\"\"\"";
        assertEquals(String.join("\n",
                "SELECT " + table + ".\"it's\"",
                "FROM " + table,
                "WHERE " + table + ".\"it's\" = 'O''Brien'",
                "  AND " + table + ".\"it's\" ILIKE '%50\\%\\_off\\\\%' ESCAPE '\\'",
                "  AND " + table + ".\"flag\" = TRUE"), sql);
    }

    @Test
    void nodesNotFeedingTheOutputAreIgnored() {
        String sql = sql(diagram()
                .node("stray", "FILTER", Map.of("name", "Unfinished", "match", "ALL",
                        "conditions", List.of(condition("missing", "x", "EQUALS", "")))) // invalid, but not used
                .output("out", "customers", List.of(ref("customers", "name")), List.of(), null)
                .build(), ordersAndCustomers);
        assertTrue(sql.startsWith("SELECT \"public\".\"customers\".\"name\""));
    }
}
