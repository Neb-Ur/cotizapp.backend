package com.appconstruct.backendjava.controller;

import com.appconstruct.backendjava.service.PlanesDomainService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class PlanesController {
  private final PlanesDomainService service;

  public PlanesController(PlanesDomainService service) {
    this.service = service;
  }

  @GetMapping("/planes/maestro/{codigo}/capacidades")
  public ResponseEntity<Map<String, Object>> planMaestro(HttpServletRequest request, @PathVariable String codigo) {
    return service.planMaestro(request, codigo);
  }

  @GetMapping("/planes/ferreteria/{codigo}/capacidades")
  public ResponseEntity<Map<String, Object>> planFerreteria(HttpServletRequest request, @PathVariable String codigo) {
    return service.planFerreteria(request, codigo);
  }

  @GetMapping("/maestros/{maestroId}/capacidad-cotizaciones")
  public ResponseEntity<Map<String, Object>> capacidadCotizaciones(HttpServletRequest request,
                                                                   @PathVariable String maestroId,
                                                                   @RequestParam(required = false) String plan) {
    return service.capacidadCotizaciones(request, maestroId, plan);
  }

  @GetMapping("/ferreterias/{ferreteriaId}/capacidad-catalogo")
  public ResponseEntity<Map<String, Object>> capacidadCatalogo(HttpServletRequest request,
                                                               @PathVariable String ferreteriaId,
                                                               @RequestParam(required = false) String plan) {
    return service.capacidadCatalogo(request, ferreteriaId, plan);
  }
}
