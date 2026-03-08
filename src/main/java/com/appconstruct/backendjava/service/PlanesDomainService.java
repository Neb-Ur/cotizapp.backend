package com.appconstruct.backendjava.service;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class PlanesDomainService {
  private static final Logger log = LoggerFactory.getLogger(PlanesDomainService.class);
  private final AppConstructFacadeService facade;

  public PlanesDomainService(AppConstructFacadeService facade) {
    this.facade = facade;
    log.info("PlanesDomainService inicializado.");
  }

  public ResponseEntity<Map<String, Object>> planMaestro(HttpServletRequest request, String codigo) {
    log.debug("PlanesDomainService.planMaestro invocado. codigo={}", codigo);
    return facade.planMaestro(request, codigo);
  }

  public ResponseEntity<Map<String, Object>> planFerreteria(HttpServletRequest request, String codigo) {
    log.debug("PlanesDomainService.planFerreteria invocado. codigo={}", codigo);
    return facade.planFerreteria(request, codigo);
  }

  public ResponseEntity<Map<String, Object>> capacidadCotizaciones(HttpServletRequest request, String maestroId, String plan) {
    log.debug("PlanesDomainService.capacidadCotizaciones invocado. maestroId={}, plan={}", maestroId, plan);
    return facade.capacidadCotizaciones(request, maestroId, plan);
  }

  public ResponseEntity<Map<String, Object>> capacidadCatalogo(HttpServletRequest request, String ferreteriaId, String plan) {
    log.debug("PlanesDomainService.capacidadCatalogo invocado. ferreteriaId={}, plan={}", ferreteriaId, plan);
    return facade.capacidadCatalogo(request, ferreteriaId, plan);
  }
}
