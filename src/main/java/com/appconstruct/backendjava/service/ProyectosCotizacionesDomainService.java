package com.appconstruct.backendjava.service;

import com.appconstruct.backendjava.dto.request.Requests;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class ProyectosCotizacionesDomainService {
  private static final Logger log = LoggerFactory.getLogger(ProyectosCotizacionesDomainService.class);
  private final AppConstructFacadeService facade;

  public ProyectosCotizacionesDomainService(AppConstructFacadeService facade) {
    this.facade = facade;
    log.info("ProyectosCotizacionesDomainService inicializado.");
  }

  public ResponseEntity<Map<String, Object>> proyectosMaestro(HttpServletRequest request, String maestroId) {
    log.debug("ProyectosCotizacionesDomainService.proyectosMaestro invocado. maestroId={}", maestroId);
    return facade.proyectosMaestro(request, maestroId);
  }

  public ResponseEntity<Map<String, Object>> createProyectoMaestro(HttpServletRequest request, String maestroId,
                                                                   Requests.ProyectoRequest body) {
    log.debug("ProyectosCotizacionesDomainService.createProyectoMaestro invocado. maestroId={}", maestroId);
    return facade.createProyectoMaestro(request, maestroId, body);
  }

  public ResponseEntity<Map<String, Object>> proyectoMaestroDetalle(HttpServletRequest request, String maestroId,
                                                                    String proyectoId) {
    log.debug("ProyectosCotizacionesDomainService.proyectoMaestroDetalle invocado. maestroId={}, proyectoId={}",
      maestroId, proyectoId);
    return facade.proyectoMaestroDetalle(request, maestroId, proyectoId);
  }

  public ResponseEntity<Map<String, Object>> updateProyectoMaestro(HttpServletRequest request, String maestroId,
                                                                   String proyectoId, Requests.ProyectoRequest body) {
    log.debug("ProyectosCotizacionesDomainService.updateProyectoMaestro invocado. maestroId={}, proyectoId={}",
      maestroId, proyectoId);
    return facade.updateProyectoMaestro(request, maestroId, proyectoId, body);
  }

  public ResponseEntity<Map<String, Object>> updateProyectoEstado(HttpServletRequest request, String maestroId,
                                                                  String proyectoId, Requests.EstadoCotizacionRequest body) {
    log.debug("ProyectosCotizacionesDomainService.updateProyectoEstado invocado. maestroId={}, proyectoId={}",
      maestroId, proyectoId);
    return facade.updateProyectoEstado(request, maestroId, proyectoId, body);
  }

  public ResponseEntity<Map<String, Object>> deleteProyectoMaestro(HttpServletRequest request, String maestroId,
                                                                   String proyectoId) {
    log.debug("ProyectosCotizacionesDomainService.deleteProyectoMaestro invocado. maestroId={}, proyectoId={}",
      maestroId, proyectoId);
    return facade.deleteProyectoMaestro(request, maestroId, proyectoId);
  }

  public ResponseEntity<Map<String, Object>> addItemProyectoMaestro(HttpServletRequest request, String maestroId,
                                                                    String proyectoId, Requests.ProjectItemRequest body) {
    log.debug("ProyectosCotizacionesDomainService.addItemProyectoMaestro invocado. maestroId={}, proyectoId={}",
      maestroId, proyectoId);
    return facade.addItemProyectoMaestro(request, maestroId, proyectoId, body);
  }
}
