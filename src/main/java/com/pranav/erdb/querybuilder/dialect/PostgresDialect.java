package com.pranav.erdb.querybuilder.dialect;

import com.pranav.erdb.querybuilder.ir.Literal;
import org.springframework.stereotype.Component;

/**
 * PostgreSQL. Assumes standard_conforming_strings (the default since 9.1), so backslashes
 * in string literals are literal and only single quotes need escaping.
 */
@Component
public class PostgresDialect implements SqlDialect {

    private static final int MAX_IDENTIFIER_LENGTH = 63;

    @Override
    public QueryDialect id() {
        return QueryDialect.POSTGRES;
    }

    @Override
    public String displayName() {
        return "Postgres";
    }

    @Override
    public int maxIdentifierLength() {
        return MAX_IDENTIFIER_LENGTH;
    }

    @Override
    public String quoteIdentifier(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    @Override
    public String literal(Literal literal) {
        return switch (literal) {
            case Literal.Text text -> quoteString(text.value());
            case Literal.Number number -> number.value().toPlainString();
            case Literal.Bool bool -> bool.value() ? "TRUE" : "FALSE";
        };
    }

    @Override
    public String contains(String quotedColumn, String text) {
        String escaped = text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return quotedColumn + " ILIKE " + quoteString("%" + escaped + "%") + " ESCAPE '\\'";
    }

    @Override
    public String limit(int rows) {
        return "LIMIT " + rows;
    }

    private String quoteString(String value) {
        return "'" + value.replace("'", "''") + "'";
    }
}
