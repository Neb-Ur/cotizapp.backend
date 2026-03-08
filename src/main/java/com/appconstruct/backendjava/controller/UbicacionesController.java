package com.appconstruct.backendjava.controller;

import com.appconstruct.backendjava.api.ApiResponses;
import com.appconstruct.backendjava.service.UbicacionesDomainService;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ubicaciones")
public class UbicacionesController {
  private final UbicacionesDomainService service;

  public UbicacionesController(UbicacionesDomainService service) {
    this.service = service;
  }

  @GetMapping("/regiones")
  public ResponseEntity<Map<String, Object>> regiones(@RequestParam(required = false) String q) {
    return ApiResponses.ok(service.regiones(q));
  }

  @GetMapping("/ciudades")
  public ResponseEntity<Map<String, Object>> ciudades(@RequestParam String regionId,
                                                      @RequestParam(required = false) String q) {
    return ApiResponses.ok(service.ciudades(regionId, q));
  }

  @GetMapping("/comunas")
  public ResponseEntity<Map<String, Object>> comunas(@RequestParam String cityId,
                                                     @RequestParam(required = false) String q) {
    return ApiResponses.ok(service.comunas(cityId, q));
  }
}
