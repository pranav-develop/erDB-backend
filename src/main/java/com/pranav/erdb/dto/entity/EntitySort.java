package com.pranav.erdb.dto.entity;

import org.springframework.data.domain.Sort;

/**
 * Sort options for the entities list.
 */
public enum EntitySort {
    UPDATED(Sort.by(Sort.Direction.DESC, "updatedAt")),
    NAME(Sort.by(Sort.Order.asc("name").ignoreCase()));

    private final Sort sort;

    EntitySort(Sort sort) {
        this.sort = sort;
    }

    public Sort toSort() {
        return sort;
    }
}
