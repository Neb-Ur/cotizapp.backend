package com.appconstruct.backendjava.controller;

import com.appconstruct.backendjava.service.MetricasDomainService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class MetricasController {
  private final MetricasDomainService service;

  public MetricasController(MetricasDomainService service) {
    this.service = service;
  }

  @GetMapping("/maestros/{maestroId}/resumen")
  public ResponseEntity<Map<String, Object>> maestroResumen(HttpServletRequest request, @PathVariable String maestroId) {
    return service.maestroResumen(request, maestroId);
  }

  @GetMapping("/ferreterias/{ferreteriaId}/resumen")
  public ResponseEntity<Map<String, Object>> ferreteriaResumen(HttpServletRequest request, @PathVariable String ferreteriaId) {
    return service.ferreteriaResumen(request, ferreteriaId);
  }

  @GetMapping("/ferreterias/{ferreteriaId}/metricas-mvp")
  public ResponseEntity<Map<String, Object>> ferreteriaMetricasMvp(HttpServletRequest request, @PathVariable String ferreteriaId) {
    return service.ferreteriaMetricasMvp(request, ferreteriaId);
  }

  @GetMapping("/ferreterias/{ferreteriaId}/metricas")
  public ResponseEntity<Map<String, Object>> ferreteriaMetricas(HttpServletRequest request, @PathVariable String ferreteriaId) {
    return service.ferreteriaMetricas(request, ferreteriaId);
  }
}
