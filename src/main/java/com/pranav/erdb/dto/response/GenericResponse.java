package com.pranav.erdb.dto.response;

import lombok.Data;
import lombok.experimental.SuperBuilder;

@SuperBuilder
@Data
public abstract class GenericResponse<T> {
    private T data = null;

    private Boolean hasError;

    private String message;
}
