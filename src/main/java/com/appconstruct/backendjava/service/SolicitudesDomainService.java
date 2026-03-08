package com.appconstruct.backendjava.service;

import com.appconstruct.backendjava.dto.request.Requests;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class SolicitudesDomainService {
  private static final Logger log = LoggerFactory.getLogger(SolicitudesDomainService.class);
  private final AppConstructFacadeService facade;

  public SolicitudesDomainService(AppConstructFacadeService facade) {
    this.facade = facade;
    log.info("SolicitudesDomainService inicializado.");
  }

  public ResponseEntity<Map<String, Object>> createSolicitudCreacion(HttpServletRequest request, String ferreteriaId,
                                                                      Requests.SolicitudCreacionProductoRequest body) {
    log.debug("SolicitudesDomainService.createSolicitudCreacion invocado. ferreteriaId={}", ferreteriaId);
    return facade.createSolicitudCreacion(request, ferreteriaId, body);
  }

  public ResponseEntity<Map<String, Object>> getSolicitudesCreacion(HttpServletRequest request, String estado,
                                                                     String ferreteriaId) {
    log.debug("SolicitudesDomainService.getSolicitudesCreacion invocado. estado={}, ferreteriaId={}", estado, ferreteriaId);
    return facade.getSolicitudesCreacion(request, estado, ferreteriaId);
  }

  public ResponseEntity<Map<String, Object>> resolverSolicitudCreacion(HttpServletRequest request, String solicitudId,
                                                                        Requests.ResolverSolicitudCreacionRequest body) {
    log.debug("SolicitudesDomainService.resolverSolicitudCreacion invocado. solicitudId={}", solicitudId);
    return facade.resolverSolicitudCreacion(request, solicitudId, body);
  }
}
