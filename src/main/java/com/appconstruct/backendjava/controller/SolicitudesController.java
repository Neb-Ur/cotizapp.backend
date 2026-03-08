package com.appconstruct.backendjava.controller;

import com.appconstruct.backendjava.dto.request.Requests;
import com.appconstruct.backendjava.service.SolicitudesDomainService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class SolicitudesController {
  private final SolicitudesDomainService service;

  public SolicitudesController(SolicitudesDomainService service) {
    this.service = service;
  }

  @PostMapping("/ferreterias/{ferreteriaId}/solicitudes-creacion-producto")
  public ResponseEntity<Map<String, Object>> createSolicitudCreacion(HttpServletRequest request,
                                                                     @PathVariable String ferreteriaId,
                                                                     @RequestBody(required = false) Requests.SolicitudCreacionProductoRequest body) {
    return service.createSolicitudCreacion(request, ferreteriaId, body);
  }

  @GetMapping("/solicitudes-creacion-producto")
  public ResponseEntity<Map<String, Object>> getSolicitudesCreacion(HttpServletRequest request,
                                                                     @RequestParam(required = false) String estado,
                                                                     @RequestParam(required = false) String ferreteriaId) {
    return service.getSolicitudesCreacion(request, estado, ferreteriaId);
  }

  @PostMapping("/solicitudes-creacion-producto/{solicitudId}/resolver")
  public ResponseEntity<Map<String, Object>> resolverSolicitudCreacion(HttpServletRequest request,
                                                                        @PathVariable String solicitudId,
                                                                        @RequestBody(required = false) Requests.ResolverSolicitudCreacionRequest body) {
    return service.resolverSolicitudCreacion(request, solicitudId, body);
  }
}
