package com.appconstruct.backendjava.controller;

import com.appconstruct.backendjava.service.HealthDomainService;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class HealthController {
  private final HealthDomainService service;

  public HealthController(HealthDomainService service) {
    this.service = service;
  }

  @GetMapping("/health")
  public ResponseEntity<Map<String, Object>> health() {
    return service.health();
  }
}
