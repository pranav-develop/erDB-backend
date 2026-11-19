package com.pranav.erdb.errors;

import com.pranav.erdb.dto.auth.ValidationResponse;
import com.pranav.erdb.dto.response.APIResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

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

    @ExceptionHandler(ConfigurationException.class)
    public ResponseEntity<APIResponse<Void>> handleConfigurationException(ConfigurationException e) {
        log.error("Server configuration missing: {}", e.getMessage());
        return new ResponseEntity<>(APIResponse.build(null, true, e.getMessage()), HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<APIResponse<Void>> handleConflictException(ConflictException e) {
        log.warn("Request conflicts with current state: {}", e.getMessage());
        return new ResponseEntity<>(APIResponse.build(null, true, e.getMessage()), HttpStatus.CONFLICT);
    }

    @ExceptionHandler(RemoteDatabaseException.class)
    public ResponseEntity<APIResponse<Void>> handleRemoteDatabaseException(RemoteDatabaseException e) {
        log.warn("Connected database couldn't be read: {}", e.getMessage());
        return new ResponseEntity<>(APIResponse.build(null, true, e.getMessage()), HttpStatus.BAD_GATEWAY);
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<APIResponse<Void>> handleEntityNotFoundException(EntityNotFoundException e) {
        log.warn("Entity not found: {}", e.getMessage());
        return new ResponseEntity<>(APIResponse.build(null, true, e.getMessage()), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<APIResponse<Void>> handleHttpMessageNotReadableException(HttpMessageNotReadableException e) {
        log.warn("Malformed request body: {}", e.getMessage());
        return new ResponseEntity<>(APIResponse.build(null, true, "Malformed request body"), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<APIResponse<Void>> handleDataIntegrityViolationException(DataIntegrityViolationException e) {
        log.error("Data integrity violation", e);
        return new ResponseEntity<>(APIResponse.build(null, true, "Request conflicts with existing data"), HttpStatus.CONFLICT);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<APIResponse<Void>> handleNoResourceFoundException(NoResourceFoundException e) {
        return new ResponseEntity<>(APIResponse.build(null, true, "Resource not found"), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<APIResponse<Void>> handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException e) {
        log.warn("Invalid value for request parameter {}: {}", e.getName(), e.getValue());
        return new ResponseEntity<>(APIResponse.build(null, true, "Invalid value for " + e.getName()), HttpStatus.BAD_REQUEST);
    }
}
