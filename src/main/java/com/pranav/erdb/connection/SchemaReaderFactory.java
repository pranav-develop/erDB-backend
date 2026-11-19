package com.pranav.erdb.connection;

import com.pranav.erdb.entity.enums.DatabaseType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class SchemaReaderFactory {

    private final Map<DatabaseType, SchemaReader> readers = new EnumMap<>(DatabaseType.class);

    public SchemaReaderFactory(List<SchemaReader> readers) {
        for (SchemaReader reader : readers) {
            this.readers.put(reader.getSupportedType(), reader);
        }
    }

    public SchemaReader getReader(DatabaseType type) {
        SchemaReader reader = readers.get(type);
        if (reader == null) {
            throw new IllegalStateException("No schema reader for " + type);
        }
        return reader;
    }
}
