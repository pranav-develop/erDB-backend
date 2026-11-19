package com.pranav.erdb.connection;

import com.pranav.erdb.entity.enums.DatabaseType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Reads tables and columns from pg_catalog. Only ordinary and partitioned tables are read
 * (not views, and not the partitions of a partitioned table).
 */
@Slf4j
@Component
public class PostgresSchemaReader implements SchemaReader {

    static final int MAX_TABLES = 2000;
    /** Matches DbEntityColumn.dataType's length */
    static final int MAX_DATA_TYPE_LENGTH = 100;
    private static final int QUERY_TIMEOUT_SECONDS = 30;
    /** Longer than the query timeout, so a slow query is cancelled rather than cut off */
    private static final int SOCKET_TIMEOUT_SECONDS = 60;

    /** Tables the sync reads; relispartition is false for top-level and partitioned tables */
    private static final String TABLE_FILTER = "c.relkind in ('r', 'p') and not c.relispartition";

    /** pg_catalog, pg_toast and the temporary schemas all start with pg_, which users can't use */
    private static final String LIST_SCHEMAS = "select n.nspname, count(c.oid) "
            + "from pg_namespace n "
            + "left join pg_class c on c.relnamespace = n.oid and " + TABLE_FILTER + " "
            + "where n.nspname <> 'information_schema' and n.nspname not like 'pg\\_%' "
            + "group by n.nspname order by n.nspname";

    private static final String COUNT_TABLES = "select count(*) from pg_class c "
            + "join pg_namespace n on n.oid = c.relnamespace "
            + "where " + TABLE_FILTER + " and n.nspname = any(?)";

    private static final String READ_COLUMNS = "select n.nspname, c.relname, a.attname, "
            + "format_type(a.atttypid, a.atttypmod), a.attnotnull, coalesce(a.attnum = any(i.indkey), false) "
            + "from pg_class c "
            + "join pg_namespace n on n.oid = c.relnamespace "
            + "left join pg_attribute a on a.attrelid = c.oid and a.attnum > 0 and not a.attisdropped "
            + "left join pg_index i on i.indrelid = c.oid and i.indisprimary "
            + "where " + TABLE_FILTER + " and n.nspname = any(?) "
            + "order by n.nspname, c.relname, a.attnum";

    @Override
    public DatabaseType getSupportedType() {
        return DatabaseType.POSTGRES;
    }

    @Override
    public List<SchemaInfo> listSchemas(ConnectionDetails details) throws SchemaReadException {
        try (Connection connection = PostgresConnections.open(details, SOCKET_TIMEOUT_SECONDS);
             PreparedStatement statement = prepare(connection, LIST_SCHEMAS);
             ResultSet resultSet = statement.executeQuery()) {
            List<SchemaInfo> schemas = new ArrayList<>();
            while (resultSet.next()) {
                schemas.add(new SchemaInfo(resultSet.getString(1), resultSet.getInt(2)));
            }
            return schemas;
        } catch (SQLException e) {
            throw failure("Listing schemas", e, details);
        }
    }

    @Override
    public List<TableInfo> readTables(ConnectionDetails details, Collection<String> schemas)
            throws SchemaReadException {
        try (Connection connection = PostgresConnections.open(details, SOCKET_TIMEOUT_SECONDS)) {
            Array schemaArray = connection.createArrayOf("text", schemas.toArray());

            try (PreparedStatement count = prepare(connection, COUNT_TABLES)) {
                count.setArray(1, schemaArray);
                try (ResultSet resultSet = count.executeQuery()) {
                    resultSet.next();
                    int tableCount = resultSet.getInt(1);
                    if (tableCount > MAX_TABLES) {
                        throw new SchemaReadException("The chosen schemas have " + tableCount
                                + " tables; erDB can sync at most " + MAX_TABLES + " at once");
                    }
                }
            }

            try (PreparedStatement read = prepare(connection, READ_COLUMNS)) {
                read.setArray(1, schemaArray);
                try (ResultSet resultSet = read.executeQuery()) {
                    return toTables(resultSet);
                }
            }
        } catch (SQLException e) {
            throw failure("Reading tables", e, details);
        }
    }

    /** Rows arrive grouped by table, in column order; a table without columns has one row of nulls */
    private static List<TableInfo> toTables(ResultSet resultSet) throws SQLException {
        List<TableInfo> tables = new ArrayList<>();
        TableInfo current = null;
        while (resultSet.next()) {
            String schemaName = resultSet.getString(1);
            String tableName = resultSet.getString(2);
            if (current == null || !current.schemaName().equals(schemaName) || !current.name().equals(tableName)) {
                current = new TableInfo(schemaName, tableName, new ArrayList<>());
                tables.add(current);
            }
            String columnName = resultSet.getString(3);
            if (columnName != null) {
                current.columns().add(new ColumnInfo(columnName, truncate(resultSet.getString(4)),
                        !resultSet.getBoolean(5), resultSet.getBoolean(6), current.columns().size() + 1));
            }
        }
        return tables;
    }

    private static PreparedStatement prepare(Connection connection, String sql) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        statement.setQueryTimeout(QUERY_TIMEOUT_SECONDS);
        return statement;
    }

    private static SchemaReadException failure(String action, SQLException e, ConnectionDetails details) {
        log.info("{} from {}:{} failed: {} ({})", action, details.host(), details.port(), e.getMessage(),
                e.getSQLState());
        if ("57014".equals(e.getSQLState())) {
            return new SchemaReadException("Reading the database's structure took too long");
        }
        return new SchemaReadException(PostgresConnections.describe(e, details));
    }

    // shortcut: types longer than the column (long schema-qualified user types) are cut, the same
    // way on every sync; widen DbEntityColumn.dataType if real names hit it
    private static String truncate(String dataType) {
        return dataType.length() <= MAX_DATA_TYPE_LENGTH ? dataType : dataType.substring(0, MAX_DATA_TYPE_LENGTH);
    }
}
