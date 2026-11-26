package com.pranav.erdb.querybuilder;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.pranav.erdb.entity.enums.DiagramType;
import com.pranav.erdb.querybuilder.catalog.EntityCatalog;
import com.pranav.erdb.querybuilder.graph.QueryFingerprint;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class QueryFingerprintTest {

    private final QueryFingerprint fingerprint = new QueryFingerprint(TestDiagram.MAPPER);

    private ObjectNode diagram() {
        return new TestDiagram()
                .entity("orders", "e-orders")
                .output("out", "orders", List.of(), List.of(), null)
                .build();
    }

    private final EntityCatalog catalog = TestDiagram.catalog(
            TestDiagram.table("e-orders", "orders", TestDiagram.column("id", "integer")));

    private String of(ObjectNode content) {
        return fingerprint.of(DiagramType.VISUAL, content, catalog);
    }

    @Test
    void ignoresLayoutOnlyChanges() {
        ObjectNode moved = diagram();
        ((ObjectNode) moved.withArray("nodes").get(0).get("position")).put("x", 500);
        ((ObjectNode) moved.withArray("nodes").get(1).get("data")).put("collapsed", true);

        assertEquals(of(diagram()), of(moved));
    }

    @Test
    void ignoresNodeOrderAndKeyOrder() {
        ObjectNode reordered = diagram();
        var nodes = reordered.withArray("nodes");
        var first = nodes.remove(0);
        nodes.add(first);

        assertEquals(of(diagram()), of(reordered));
    }

    @Test
    void changesWhenASettingChanges() {
        ObjectNode renamed = diagram();
        ((ObjectNode) renamed.withArray("nodes").get(0).get("data")).put("entityId", "e-customers");

        assertNotEquals(of(diagram()), of(renamed));
    }

    @Test
    void changesWhenAPickedEntitysColumnsChange() {
        EntityCatalog synced = TestDiagram.catalog(TestDiagram.table("e-orders", "orders",
                TestDiagram.column("id", "bigint")));

        assertNotEquals(of(diagram()), fingerprint.of(DiagramType.VISUAL, diagram(), synced));
    }

    @Test
    void queryDiagramsFingerprintTheirSql() {
        ObjectNode a = TestDiagram.MAPPER.createObjectNode().put("sql", "SELECT 1");
        ObjectNode b = TestDiagram.MAPPER.createObjectNode().put("sql", "  SELECT 1 ");
        ObjectNode c = TestDiagram.MAPPER.createObjectNode().put("sql", "SELECT 2");

        assertEquals(fingerprint.of(DiagramType.QUERY, a, null), fingerprint.of(DiagramType.QUERY, b, null));
        assertNotEquals(fingerprint.of(DiagramType.QUERY, a, null), fingerprint.of(DiagramType.QUERY, c, null));
    }
}
