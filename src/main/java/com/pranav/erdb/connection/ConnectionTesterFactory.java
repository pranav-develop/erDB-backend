package com.pranav.erdb.connection;

import com.pranav.erdb.entity.enums.DatabaseType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class ConnectionTesterFactory {

    private final Map<DatabaseType, ConnectionTester> testers = new EnumMap<>(DatabaseType.class);

    public ConnectionTesterFactory(List<ConnectionTester> testers) {
        for (ConnectionTester tester : testers) {
            this.testers.put(tester.getSupportedType(), tester);
        }
    }

    public ConnectionTester getTester(DatabaseType type) {
        ConnectionTester tester = testers.get(type);
        if (tester == null) {
            throw new IllegalStateException("No connection tester for " + type);
        }
        return tester;
    }
}
