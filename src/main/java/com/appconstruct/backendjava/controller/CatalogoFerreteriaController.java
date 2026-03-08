package com.appconstruct.backendjava.controller;

import com.appconstruct.backendjava.dto.request.Requests;
import com.appconstruct.backendjava.service.CatalogoFerreteriaDomainService;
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
public class CatalogoFerreteriaController {
  private final CatalogoFerreteriaDomainService service;

  public CatalogoFerreteriaController(CatalogoFerreteriaDomainService service) {
    this.service = service;
  }

  @GetMapping("/ferreterias/by-owner/{usuarioDuenoId}")
  public ResponseEntity<Map<String, Object>> getFerreteriaByOwner(HttpServletRequest request,
                                                                  @PathVariable String usuarioDuenoId) {
    return service.getFerreteriaByOwner(request, usuarioDuenoId);
  }

  @GetMapping("/ferreterias/{ferreteriaId}/catalogo")
  public ResponseEntity<Map<String, Object>> getCatalogoFerreteria(HttpServletRequest request,
                                                                   @PathVariable String ferreteriaId,
                                                                   @RequestParam(required = false) String query,
                                                                   @RequestParam(required = false) String categoriaId,
                                                                   @RequestParam(required = false) String subcategoriaId,
                                                                   @RequestParam(required = false) String familiaId) {
    return service.getCatalogoFerreteria(request, ferreteriaId, query, categoriaId, subcategoriaId, familiaId);
  }

  @PostMapping("/ferreterias/{ferreteriaId}/catalogo")
  public ResponseEntity<Map<String, Object>> vincularCatalogo(HttpServletRequest request,
                                                              @PathVariable String ferreteriaId,
                                                              @RequestBody(required = false) Requests.VincularCatalogoRequest body) {
    return service.vincularCatalogo(request, ferreteriaId, body);
  }

  @PatchMapping("/ferreterias/{ferreteriaId}/catalogo/{productoFerreteriaId}")
  public ResponseEntity<Map<String, Object>> updateCatalogoFerreteria(HttpServletRequest request,
                                                                      @PathVariable String ferreteriaId,
                                                                      @PathVariable String productoFerreteriaId,
                                                                      @RequestBody(required = false) Requests.UpdateProductoFerreteriaRequest body) {
    return service.updateCatalogoFerreteria(request, ferreteriaId, productoFerreteriaId, body);
  }

  @DeleteMapping("/ferreterias/{ferreteriaId}/catalogo/{productoFerreteriaId}")
  public ResponseEntity<Map<String, Object>> deleteCatalogoFerreteria(HttpServletRequest request,
                                                                      @PathVariable String ferreteriaId,
                                                                      @PathVariable String productoFerreteriaId) {
    return service.deleteCatalogoFerreteria(request, ferreteriaId, productoFerreteriaId);
  }
}
