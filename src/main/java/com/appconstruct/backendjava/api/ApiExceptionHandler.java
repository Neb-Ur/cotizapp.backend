package com.appconstruct.backendjava.api;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.NoHandlerFoundException;

@ControllerAdvice
public class ApiExceptionHandler {

  @ExceptionHandler(ApiException.class)
  public ResponseEntity<Map<String, Object>> handleApiException(ApiException ex) {
    return ApiResponses.fail(ex.getCode(), ex.getMessage(), ex.getStatus(), ex.getDetails());
  }

  @ExceptionHandler(NoHandlerFoundException.class)
  public ResponseEntity<Map<String, Object>> handleNotFound() {
    return ApiResponses.fail("NOT_FOUND", "Endpoint no encontrado.", 404, null);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<Map<String, Object>> handleUnexpected(Exception ex) {
    return ApiResponses.fail("INTERNAL_ERROR", "Error interno del servidor.", 500, ex.getMessage());
  }
}
