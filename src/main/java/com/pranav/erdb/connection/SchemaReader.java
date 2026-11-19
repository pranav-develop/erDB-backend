package com.pranav.erdb.connection;

import com.pranav.erdb.entity.enums.DatabaseType;

import java.util.Collection;
import java.util.List;

/**
 * Reads the structure (schemas, tables, columns) of a database of one type. Implementations open
 * a fresh read-only connection per call and never include the password in an error or log.
 */
public interface SchemaReader {

    DatabaseType getSupportedType();

    /**
     * @return the user schemas, without the database's own system schemas, by name
     */
    List<SchemaInfo> listSchemas(ConnectionDetails details) throws SchemaReadException;

    /**
     * @return the tables of the given schemas, by schema and name
     */
    List<TableInfo> readTables(ConnectionDetails details, Collection<String> schemas) throws SchemaReadException;
}
