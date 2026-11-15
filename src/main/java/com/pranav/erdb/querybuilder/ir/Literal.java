package com.pranav.erdb.querybuilder.ir;

import java.math.BigDecimal;

/**
 * A value compared against. Its kind is fixed here so each dialect can write it correctly.
 */
public sealed interface Literal {

    record Text(String value) implements Literal {
    }

    record Number(BigDecimal value) implements Literal {
    }

    record Bool(boolean value) implements Literal {
    }
}
