package com.pranav.erdb.entity.enums;

/**
 * Where an entity came from.
 */
public enum EntityOrigin {
    /** Already in the connected database; brought in by a sync */
    EXISTING,
    /** Made in erDB */
    CREATED
}
