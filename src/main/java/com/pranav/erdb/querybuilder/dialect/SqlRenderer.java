package com.pranav.erdb.querybuilder.dialect;

import com.pranav.erdb.querybuilder.ir.*;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Writes a {@link SelectQuery} as SQL text, asking the dialect for every database-specific piece.
 * One clause per line.
 */
@Component
public class SqlRenderer {

    public String render(SelectQuery query, SqlDialect dialect) {
        List<String> lines = new ArrayList<>();
        lines.add("SELECT " + query.select().stream()
                .map(item -> selectItem(item, dialect))
                .collect(Collectors.joining(", ")));
        lines.add("FROM " + table(query.from(), dialect));
        for (JoinClause join : query.joins()) {
            lines.add(dialect.joinKeyword(join.type()) + " " + table(join.table(), dialect)
                    + " ON " + column(join.left(), dialect) + " = " + column(join.right(), dialect));
        }
        if (query.where() != null) {
            lines.add("WHERE " + whereClause(query.where(), dialect));
        }
        if (!query.groupBy().isEmpty()) {
            lines.add("GROUP BY " + query.groupBy().stream()
                    .map(column -> column(column, dialect))
                    .collect(Collectors.joining(", ")));
        }
        if (query.limit() != null) {
            lines.add(dialect.limit(query.limit()));
        }
        return String.join("\n", lines);
    }

    private String selectItem(SelectItem item, SqlDialect dialect) {
        return switch (item) {
            case SelectItem.Column column -> column(column.column(), dialect);
            case SelectItem.Aggregate aggregate -> {
                String expression = dialect.aggregateFunction(aggregate.function())
                        + "(" + column(aggregate.column(), dialect) + ")";
                yield aggregate.alias() == null
                        ? expression
                        : expression + " AS " + dialect.quoteIdentifier(aggregate.alias());
            }
        };
    }

    /** Top-level AND conditions go one per line for readability */
    private String whereClause(Condition where, SqlDialect dialect) {
        if (where instanceof Condition.And and) {
            return and.conditions().stream()
                    .map(condition -> nested(condition, dialect))
                    .collect(Collectors.joining("\n  AND "));
        }
        return condition(where, dialect);
    }

    /** Groups inside AND/OR are parenthesised so the logic is unambiguous */
    private String nested(Condition condition, SqlDialect dialect) {
        boolean isGroup = condition instanceof Condition.And || condition instanceof Condition.Or;
        return isGroup ? "(" + condition(condition, dialect) + ")" : condition(condition, dialect);
    }

    private String condition(Condition condition, SqlDialect dialect) {
        return switch (condition) {
            case Condition.And and -> and.conditions().stream()
                    .map(child -> nested(child, dialect))
                    .collect(Collectors.joining(" AND "));
            case Condition.Or or -> or.conditions().stream()
                    .map(child -> nested(child, dialect))
                    .collect(Collectors.joining(" OR "));
            case Condition.Comparison comparison -> column(comparison.column(), dialect)
                    + " " + operator(comparison.operator()) + " " + dialect.literal(comparison.value());
            case Condition.NullCheck nullCheck -> column(nullCheck.column(), dialect)
                    + (nullCheck.isNull() ? " IS NULL" : " IS NOT NULL");
            case Condition.Contains contains -> dialect.contains(column(contains.column(), dialect), contains.text());
        };
    }

    private String operator(ComparisonOperator operator) {
        return switch (operator) {
            case EQUALS -> "=";
            case NOT_EQUALS -> "<>";
            case GREATER_THAN -> ">";
            case GREATER_THAN_OR_EQUAL -> ">=";
            case LESS_THAN -> "<";
            case LESS_THAN_OR_EQUAL -> "<=";
        };
    }

    private String table(TableRef table, SqlDialect dialect) {
        String name = dialect.quoteIdentifier(table.schema()) + "." + dialect.quoteIdentifier(table.name());
        return table.alias() == null ? name : name + " AS " + dialect.quoteIdentifier(table.alias());
    }

    /**
     * Qualified by the table's alias when it has one; otherwise schema-qualified, so tables of the
     * same name in two schemas stay distinct
     */
    private String column(ColumnRef column, SqlDialect dialect) {
        String qualifier = column.alias() != null
                ? dialect.quoteIdentifier(column.alias())
                : dialect.quoteIdentifier(column.schema()) + "." + dialect.quoteIdentifier(column.table());
        return qualifier + "." + dialect.quoteIdentifier(column.column());
    }
}
