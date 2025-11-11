package com.pranav.erdb.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;
import lombok.experimental.SuperBuilder;

@EqualsAndHashCode(callSuper = true)
@SuperBuilder
@Data
@ToString
@JsonIgnoreProperties(ignoreUnknown = true)
public class APIResponse<T> extends GenericResponse<T> {

    public static<T> APIResponse<T> build(T data, Boolean hasError, String message){
        return APIResponse.<T>builder()
                .data(data)
                .message(message)
                .hasError(hasError)
                .build();
    }

}
