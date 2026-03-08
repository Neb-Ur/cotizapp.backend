package com.appconstruct.backendjava.service;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class MetricasDomainService {
  private static final Logger log = LoggerFactory.getLogger(MetricasDomainService.class);
  private final AppConstructFacadeService facade;

  public MetricasDomainService(AppConstructFacadeService facade) {
    this.facade = facade;
    log.info("MetricasDomainService inicializado.");
  }

  public ResponseEntity<Map<String, Object>> maestroResumen(HttpServletRequest request, String maestroId) {
    log.debug("MetricasDomainService.maestroResumen invocado. maestroId={}", maestroId);
    return facade.maestroResumen(request, maestroId);
  }

  public ResponseEntity<Map<String, Object>> ferreteriaResumen(HttpServletRequest request, String ferreteriaId) {
    log.debug("MetricasDomainService.ferreteriaResumen invocado. ferreteriaId={}", ferreteriaId);
    return facade.ferreteriaResumen(request, ferreteriaId);
  }

  public ResponseEntity<Map<String, Object>> ferreteriaMetricasMvp(HttpServletRequest request, String ferreteriaId) {
    log.debug("MetricasDomainService.ferreteriaMetricasMvp invocado. ferreteriaId={}", ferreteriaId);
    return facade.ferreteriaMetricasMvp(request, ferreteriaId);
  }

  public ResponseEntity<Map<String, Object>> ferreteriaMetricas(HttpServletRequest request, String ferreteriaId) {
    log.debug("MetricasDomainService.ferreteriaMetricas invocado. ferreteriaId={}", ferreteriaId);
    return facade.ferreteriaMetricas(request, ferreteriaId);
  }
}
