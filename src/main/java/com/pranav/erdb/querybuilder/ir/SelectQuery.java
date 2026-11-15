package com.pranav.erdb.querybuilder.ir;

import java.util.List;

/**
 * A query described independently of any database (the "IR"). Node converters build it;
 * a dialect's renderer turns it into SQL text. Contains no SQL itself.
 *
 * @param where null = no WHERE
 * @param limit null = no limit
 */
public record SelectQuery(TableRef from,
                          List<JoinClause> joins,
                          Condition where,
                          List<SelectItem> select,
                          List<ColumnRef> groupBy,
                          Integer limit) {
}
