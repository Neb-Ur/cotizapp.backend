package com.appconstruct.backendjava.controller;

import com.appconstruct.backendjava.dto.request.Requests;
import com.appconstruct.backendjava.service.ProyectosCotizacionesDomainService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ProyectosCotizacionesController {
  private final ProyectosCotizacionesDomainService service;

  public ProyectosCotizacionesController(ProyectosCotizacionesDomainService service) {
    this.service = service;
  }

  @GetMapping("/maestros/{maestroId}/proyectos")
  public ResponseEntity<Map<String, Object>> proyectosMaestro(HttpServletRequest request,
                                                              @PathVariable String maestroId) {
    return service.proyectosMaestro(request, maestroId);
  }

  @PostMapping("/maestros/{maestroId}/proyectos")
  public ResponseEntity<Map<String, Object>> createProyectoMaestro(HttpServletRequest request,
                                                                   @PathVariable String maestroId,
                                                                   @RequestBody(required = false) Requests.ProyectoRequest body) {
    return service.createProyectoMaestro(request, maestroId, body);
  }

  @GetMapping("/maestros/{maestroId}/proyectos/{proyectoId}")
  public ResponseEntity<Map<String, Object>> proyectoMaestroDetalle(HttpServletRequest request,
                                                                    @PathVariable String maestroId,
                                                                    @PathVariable String proyectoId) {
    return service.proyectoMaestroDetalle(request, maestroId, proyectoId);
  }

  @PutMapping("/maestros/{maestroId}/proyectos/{proyectoId}")
  public ResponseEntity<Map<String, Object>> updateProyectoMaestro(HttpServletRequest request,
                                                                   @PathVariable String maestroId,
                                                                   @PathVariable String proyectoId,
                                                                   @RequestBody(required = false) Requests.ProyectoRequest body) {
    return service.updateProyectoMaestro(request, maestroId, proyectoId, body);
  }

  @PatchMapping("/maestros/{maestroId}/proyectos/{proyectoId}/estado")
  public ResponseEntity<Map<String, Object>> updateProyectoEstado(HttpServletRequest request,
                                                                  @PathVariable String maestroId,
                                                                  @PathVariable String proyectoId,
                                                                  @RequestBody(required = false) Requests.EstadoCotizacionRequest body) {
    return service.updateProyectoEstado(request, maestroId, proyectoId, body);
  }

  @DeleteMapping("/maestros/{maestroId}/proyectos/{proyectoId}")
  public ResponseEntity<Map<String, Object>> deleteProyectoMaestro(HttpServletRequest request,
                                                                   @PathVariable String maestroId,
                                                                   @PathVariable String proyectoId) {
    return service.deleteProyectoMaestro(request, maestroId, proyectoId);
  }

  @PostMapping("/maestros/{maestroId}/proyectos/{proyectoId}/items")
  public ResponseEntity<Map<String, Object>> addItemProyectoMaestro(HttpServletRequest request,
                                                                    @PathVariable String maestroId,
                                                                    @PathVariable String proyectoId,
                                                                    @RequestBody(required = false) Requests.ProjectItemRequest body) {
    return service.addItemProyectoMaestro(request, maestroId, proyectoId, body);
  }
}
