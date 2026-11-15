package com.pranav.erdb.errors;

import com.pranav.erdb.dto.auth.ValidationResponse;
import com.pranav.erdb.dto.response.APIResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(Exception.class)
    public ResponseEntity<APIResponse<Void>> handleException(Exception e) {
        log.error("Error occurred while processing request", e);
        return new ResponseEntity<>(APIResponse.build(null, true, "Something went wrong"), HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<APIResponse<Void>> handleUnauthorizedException(UnauthorizedException e) {
        log.error("Unauthorized request", e);
        return new ResponseEntity<>(APIResponse.build(null, true, e.getMessage()), HttpStatus.UNAUTHORIZED);
    }

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<APIResponse<ValidationResponse>> handleValidationException(ValidationException e) {
        log.error("Validation error occurred while processing request", e);
        return new ResponseEntity<>(APIResponse.build(e.validationResponse, true, e.getMessage()), HttpStatus.BAD_REQUEST);
    }
}
