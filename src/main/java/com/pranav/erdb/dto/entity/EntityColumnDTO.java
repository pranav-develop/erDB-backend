package com.pranav.erdb.dto.entity;

public record EntityColumnDTO(String name, String dataType, boolean nullable, boolean primaryKey, int position) {
}
