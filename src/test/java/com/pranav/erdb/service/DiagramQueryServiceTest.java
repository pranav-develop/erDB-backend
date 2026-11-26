package com.pranav.erdb.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.pranav.erdb.entity.Database;
import com.pranav.erdb.entity.Diagram;
import com.pranav.erdb.entity.DiagramContent;
import com.pranav.erdb.entity.DiagramQuery;
import com.pranav.erdb.entity.enums.DiagramQueryStatus;
import com.pranav.erdb.entity.enums.DiagramType;
import com.pranav.erdb.querybuilder.TestDiagram;
import com.pranav.erdb.querybuilder.catalog.EntityCatalog;
import com.pranav.erdb.querybuilder.conversion.QueryBuilder;
import com.pranav.erdb.querybuilder.conversion.converters.*;
import com.pranav.erdb.querybuilder.dialect.PostgresDialect;
import com.pranav.erdb.querybuilder.dialect.QueryDialect;
import com.pranav.erdb.querybuilder.dialect.SqlDialect;
import com.pranav.erdb.querybuilder.dialect.SqlRenderer;
import com.pranav.erdb.querybuilder.graph.QueryFingerprint;
import com.pranav.erdb.querybuilder.validation.NodeIssue;
import com.pranav.erdb.querybuilder.validation.QueryValidator;
import com.pranav.erdb.querybuilder.validation.validators.*;
import com.pranav.erdb.repositories.DiagramQueryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DiagramQueryServiceTest {

    @Spy
    private ObjectMapper objectMapper = TestDiagram.MAPPER;
    @Spy
    private QueryFingerprint queryFingerprint = new QueryFingerprint(TestDiagram.MAPPER);
    @Spy
    private QueryValidator queryValidator = new QueryValidator(List.of(new EntityNodeValidator(),
            new JoinNodeValidator(), new FilterNodeValidator(), new AggregateNodeValidator(),
            new OutputNodeValidator()));
    @Spy
    private QueryBuilder queryBuilder = new QueryBuilder(List.of(new EntityNodeConverter(),
            new JoinNodeConverter(), new FilterNodeConverter(), new AggregateNodeConverter(), new OutputNodeConverter()));
    @Spy
    private SqlRenderer sqlRenderer = new SqlRenderer();
    @Spy
    private List<SqlDialect> dialects = new ArrayList<>(List.of(new PostgresDialect()));
    @Mock
    private DiagramQueryRepository diagramQueryRepository;
    @Mock
    private EntityCatalogService entityCatalogService;

    @InjectMocks
    private DiagramQueryService service;

    private final Database database = Database.builder().id("db1").name("Main DB").build();
    private final Diagram diagram = Diagram.builder().id("d1").type(DiagramType.VISUAL).database(database).build();
    private final EntityCatalog catalog = TestDiagram.catalog(
            TestDiagram.table("e-orders", "orders", TestDiagram.column("id", "integer")));

    @BeforeEach
    void givenTheDiagramsEntities() {
        lenient().when(entityCatalogService.forDiagram(eq(database), any())).thenReturn(catalog);
    }

    private ObjectNode validContent() {
        return new TestDiagram()
                .entity("orders", "e-orders")
                .output("out", "orders", List.of(), List.of(), null)
                .build();
    }

    private DiagramQuery storedQuery() {
        return DiagramQuery.builder().diagram(diagram).dialect(QueryDialect.POSTGRES)
                .sql("SELECT old").sourceFingerprint("old").generatedAt(new Timestamp(0)).build();
    }

    @Test
    void validDiagramStoresGeneratedSql() {
        DiagramContent content = DiagramContent.builder().diagram(diagram).content(validContent()).build();
        when(diagramQueryRepository.findAllByDiagram_IdOrderByDialect("d1")).thenReturn(List.of());

        service.refreshQuery(diagram, content);

        ArgumentCaptor<DiagramQuery> saved = ArgumentCaptor.forClass(DiagramQuery.class);
        verify(diagramQueryRepository).save(saved.capture());
        assertEquals(QueryDialect.POSTGRES, saved.getValue().getDialect());
        assertEquals("SELECT \"public\".\"orders\".\"id\"\nFROM \"public\".\"orders\"", saved.getValue().getSql());
        assertEquals(content.getQueryFingerprint(), saved.getValue().getSourceFingerprint());
        assertEquals(DiagramQueryStatus.VALID, diagram.getQueryStatus());
        assertNull(content.getValidationErrors());
    }

    @Test
    void invalidDraftKeepsTheLastValidQuery() {
        ObjectNode invalid = new TestDiagram()
                .node("orders", "ENTITY", Map.of("name", "Entity"))
                .output("out", "orders", List.of(), List.of(), null)
                .build();
        DiagramContent content = DiagramContent.builder().diagram(diagram).content(invalid).build();

        service.refreshQuery(diagram, content);

        verifyNoInteractions(diagramQueryRepository);
        assertEquals(DiagramQueryStatus.INVALID, diagram.getQueryStatus());
        assertEquals(new NodeIssue("orders", "Choose an entity"), service.getValidationErrors(content).get(0));
    }

    @Test
    void unchangedFingerprintSkipsRegeneration() {
        DiagramContent content = DiagramContent.builder().diagram(diagram).content(validContent()).build();
        content.setQueryFingerprint(queryFingerprint.of(DiagramType.VISUAL, validContent(), catalog));
        diagram.setQueryStatus(DiagramQueryStatus.VALID);

        service.refreshQuery(diagram, content);

        verifyNoInteractions(diagramQueryRepository, queryValidator, queryBuilder);
        assertEquals(DiagramQueryStatus.VALID, diagram.getQueryStatus());
    }

    @Test
    void updatesTheExistingRowInsteadOfInsertingASecond() {
        DiagramQuery existing = storedQuery();
        DiagramContent content = DiagramContent.builder().diagram(diagram).content(validContent()).build();
        when(diagramQueryRepository.findAllByDiagram_IdOrderByDialect("d1")).thenReturn(List.of(existing));

        service.refreshQuery(diagram, content);

        verify(diagramQueryRepository).save(existing);
        verify(diagramQueryRepository, never()).delete(any());
        assertEquals("SELECT \"public\".\"orders\".\"id\"\nFROM \"public\".\"orders\"", existing.getSql());
    }

    @Test
    void removingTheOutputDeletesTheQuery() {
        DiagramQuery existing = storedQuery();
        ObjectNode noOutput = new TestDiagram().entity("orders", "e-orders").build();
        DiagramContent content = DiagramContent.builder().diagram(diagram).content(noOutput).build();
        when(diagramQueryRepository.findAllByDiagram_IdOrderByDialect("d1")).thenReturn(List.of(existing));

        service.refreshQuery(diagram, content);

        verify(diagramQueryRepository).delete(existing);
        assertEquals(DiagramQueryStatus.NONE, diagram.getQueryStatus());
    }

    @Test
    void queryDiagramStoresTheUsersSqlAsWritten() {
        Diagram queryDiagram = Diagram.builder().id("q1").type(DiagramType.QUERY).build();
        DiagramContent content = DiagramContent.builder().diagram(queryDiagram)
                .content(TestDiagram.MAPPER.createObjectNode().put("sql", "  SELECT * FROM t  ")).build();
        when(diagramQueryRepository.findAllByDiagram_IdOrderByDialect("q1")).thenReturn(List.of());

        service.refreshQuery(queryDiagram, content);

        ArgumentCaptor<DiagramQuery> saved = ArgumentCaptor.forClass(DiagramQuery.class);
        verify(diagramQueryRepository).save(saved.capture());
        assertEquals(QueryDialect.RAW, saved.getValue().getDialect());
        assertEquals("SELECT * FROM t", saved.getValue().getSql());
        assertEquals(DiagramQueryStatus.VALID, queryDiagram.getQueryStatus());
    }
}
