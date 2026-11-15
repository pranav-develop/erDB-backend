package com.pranav.erdb.dto.diagram;

import com.pranav.erdb.querybuilder.dialect.QueryDialect;

import java.sql.Timestamp;

public record DiagramQueryDTO(QueryDialect dialect, String sql, Timestamp generatedAt) {
}
