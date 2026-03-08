package com.appconstruct.backendjava.api;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

public final class ApiResponses {
  private ApiResponses() {
  }

  public static ResponseEntity<Map<String, Object>> ok(Object data) {
    return ok(data, HttpStatus.OK);
  }

  public static ResponseEntity<Map<String, Object>> ok(Object data, HttpStatus status) {
    Map<String, Object> body = new LinkedHashMap<>();
    body.put("ok", true);
    body.put("data", data);
    return ResponseEntity.status(status).body(body);
  }

  public static ResponseEntity<Map<String, Object>> fail(String code, String message, int status, Object details) {
    Map<String, Object> error = new LinkedHashMap<>();
    error.put("code", code);
    error.put("message", message);
    error.put("details", details);

    Map<String, Object> body = new LinkedHashMap<>();
    body.put("ok", false);
    body.put("error", error);
    return ResponseEntity.status(status).body(body);
  }
}
