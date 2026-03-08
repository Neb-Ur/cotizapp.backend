package com.appconstruct.backendjava.controller;

import com.appconstruct.backendjava.service.BusquedaDomainService;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class BusquedaController {
  private final BusquedaDomainService service;

  public BusquedaController(BusquedaDomainService service) {
    this.service = service;
  }

  @GetMapping("/busqueda")
  public ResponseEntity<Map<String, Object>> busqueda(@RequestParam(required = false) String query,
                                                       @RequestParam(required = false) String categoriaId,
                                                       @RequestParam(required = false) String subcategoriaId,
                                                       @RequestParam(required = false) String familiaId,
                                                       @RequestParam(required = false, defaultValue = "precio") String sort) {
    return service.busqueda(query, categoriaId, subcategoriaId, familiaId, sort);
  }

  @GetMapping("/productos/opciones")
  public ResponseEntity<Map<String, Object>> productosOpciones(@RequestParam(required = false) String categoriaId,
                                                                @RequestParam(required = false) String subcategoriaId,
                                                                @RequestParam(required = false) String familiaId) {
    return service.productosOpciones(categoriaId, subcategoriaId, familiaId);
  }

  @GetMapping("/familias/{familiaId}/productos")
  public ResponseEntity<Map<String, Object>> productosPorFamilia(@PathVariable String familiaId,
                                                                  @RequestParam(required = false) String search) {
    return service.productosPorFamilia(familiaId, search);
  }

  @GetMapping("/productos/populares")
  public ResponseEntity<Map<String, Object>> productosPopulares(@RequestParam(required = false) String search,
                                                                 @RequestParam(required = false, defaultValue = "12") String limit) {
    return service.productosPopulares(search, limit);
  }

  @GetMapping("/productos/detalle")
  public ResponseEntity<Map<String, Object>> productoDetalle(@RequestParam(required = false) String producto) {
    return service.productoDetalle(producto);
  }

  @GetMapping("/ofertas/mejor")
  public ResponseEntity<Map<String, Object>> mejorOferta(@RequestParam(required = false) String producto) {
    return service.mejorOferta(producto);
  }
}
