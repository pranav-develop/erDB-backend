package com.pranav.erdb.dto.diagram;

import org.springframework.data.domain.Sort;

/**
 * Sort options for the diagrams list. Each maps to one fixed field and direction.
 */
public enum DiagramSort {
    UPDATED(Sort.by(Sort.Direction.DESC, "updatedAt")),
    NAME(Sort.by(Sort.Order.asc("name").ignoreCase())),
    CREATED(Sort.by(Sort.Direction.DESC, "createdAt"));

    private final Sort sort;

    DiagramSort(Sort sort) {
        this.sort = sort;
    }

    public Sort toSort() {
        return sort;
    }
}
