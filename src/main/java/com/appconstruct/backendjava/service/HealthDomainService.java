package com.appconstruct.backendjava.service;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class HealthDomainService {
  private static final Logger log = LoggerFactory.getLogger(HealthDomainService.class);
  private final AppConstructFacadeService facade;

  public HealthDomainService(AppConstructFacadeService facade) {
    this.facade = facade;
    log.info("HealthDomainService inicializado.");
  }

  public ResponseEntity<Map<String, Object>> health() {
    log.debug("HealthDomainService.health invocado.");
    return facade.health();
  }
}
