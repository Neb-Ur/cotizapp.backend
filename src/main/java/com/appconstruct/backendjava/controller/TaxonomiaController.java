package com.appconstruct.backendjava.controller;

import com.appconstruct.backendjava.service.TaxonomiaDomainService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class TaxonomiaController {
  private final TaxonomiaDomainService service;

  public TaxonomiaController(TaxonomiaDomainService service) {
    this.service = service;
  }

  @GetMapping("/categorias")
  public ResponseEntity<Map<String, Object>> categorias() {
    return service.categorias();
  }

  @PostMapping("/categorias")
  public ResponseEntity<Map<String, Object>> createCategoria(HttpServletRequest request,
                                                             @RequestBody(required = false) Map<String, Object> body) {
    return service.createCategoria(request, body);
  }

  @PatchMapping("/categorias/{categoriaId}")
  public ResponseEntity<Map<String, Object>> updateCategoria(HttpServletRequest request,
                                                             @PathVariable String categoriaId,
                                                             @RequestBody(required = false) Map<String, Object> body) {
    return service.updateCategoria(request, categoriaId, body);
  }

  @DeleteMapping("/categorias/{categoriaId}")
  public ResponseEntity<Map<String, Object>> deleteCategoria(HttpServletRequest request,
                                                             @PathVariable String categoriaId) {
    return service.deleteCategoria(request, categoriaId);
  }

  @GetMapping("/subcategorias")
  public ResponseEntity<Map<String, Object>> subcategorias(@RequestParam(required = false) String categoriaId) {
    return service.subcategorias(categoriaId);
  }

  @PostMapping("/subcategorias")
  public ResponseEntity<Map<String, Object>> createSubcategoria(HttpServletRequest request,
                                                                @RequestBody(required = false) Map<String, Object> body) {
    return service.createSubcategoria(request, body);
  }

  @PatchMapping("/subcategorias/{subcategoriaId}")
  public ResponseEntity<Map<String, Object>> updateSubcategoria(HttpServletRequest request,
                                                                @PathVariable String subcategoriaId,
                                                                @RequestBody(required = false) Map<String, Object> body) {
    return service.updateSubcategoria(request, subcategoriaId, body);
  }

  @DeleteMapping("/subcategorias/{subcategoriaId}")
  public ResponseEntity<Map<String, Object>> deleteSubcategoria(HttpServletRequest request,
                                                                @PathVariable String subcategoriaId) {
    return service.deleteSubcategoria(request, subcategoriaId);
  }

  @GetMapping("/familias")
  public ResponseEntity<Map<String, Object>> familias(@RequestParam(required = false) String subcategoriaId) {
    return service.familias(subcategoriaId);
  }

  @PostMapping("/familias")
  public ResponseEntity<Map<String, Object>> createFamilia(HttpServletRequest request,
                                                           @RequestBody(required = false) Map<String, Object> body) {
    return service.createFamilia(request, body);
  }

  @PatchMapping("/familias/{familiaId}")
  public ResponseEntity<Map<String, Object>> updateFamilia(HttpServletRequest request,
                                                           @PathVariable String familiaId,
                                                           @RequestBody(required = false) Map<String, Object> body) {
    return service.updateFamilia(request, familiaId, body);
  }

  @DeleteMapping("/familias/{familiaId}")
  public ResponseEntity<Map<String, Object>> deleteFamilia(HttpServletRequest request,
                                                           @PathVariable String familiaId) {
    return service.deleteFamilia(request, familiaId);
  }

  @GetMapping("/familias/{familiaId}/atributos-definicion")
  public ResponseEntity<Map<String, Object>> definiciones(@PathVariable String familiaId) {
    return service.definiciones(familiaId);
  }

  @PostMapping("/familias/{familiaId}/atributos-definicion")
  public ResponseEntity<Map<String, Object>> createDefinicion(HttpServletRequest request,
                                                              @PathVariable String familiaId,
                                                              @RequestBody(required = false) Map<String, Object> body) {
    return service.createDefinicion(request, familiaId, body);
  }

  @PatchMapping("/familias/{familiaId}/atributos-definicion/{definicionId}")
  public ResponseEntity<Map<String, Object>> updateDefinicion(HttpServletRequest request,
                                                              @PathVariable String familiaId,
                                                              @PathVariable String definicionId,
                                                              @RequestBody(required = false) Map<String, Object> body) {
    return service.updateDefinicion(request, familiaId, definicionId, body);
  }

  @DeleteMapping("/familias/{familiaId}/atributos-definicion/{definicionId}")
  public ResponseEntity<Map<String, Object>> deleteDefinicion(HttpServletRequest request,
                                                              @PathVariable String familiaId,
                                                              @PathVariable String definicionId) {
    return service.deleteDefinicion(request, familiaId, definicionId);
  }
}
