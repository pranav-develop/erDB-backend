package com.pranav.erdb.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@ToString
@JsonIgnoreProperties(ignoreUnknown = true)
@SuperBuilder
public class PaginatedAPIResponse<T> extends GenericResponse<List<T>> {

    private Integer page;
    private Integer total;
    private Integer size;

    public static<T> PaginatedAPIResponse<T> build(List<T> data, Boolean hasError, String message, Integer page, Integer total, Integer size) {
        return PaginatedAPIResponse.<T>builder()
                .data(data)
                .hasError(hasError)
                .message(message)
                .page(page)
                .total(total)
                .size(size)
                .build();
    }
}
