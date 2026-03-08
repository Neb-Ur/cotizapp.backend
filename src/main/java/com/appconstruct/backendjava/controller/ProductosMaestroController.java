package com.appconstruct.backendjava.controller;

import com.appconstruct.backendjava.dto.request.Requests;
import com.appconstruct.backendjava.service.ProductosMaestroDomainService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ProductosMaestroController {
  private final ProductosMaestroDomainService service;

  public ProductosMaestroController(ProductosMaestroDomainService service) {
    this.service = service;
  }

  @GetMapping("/productos-maestro")
  public ResponseEntity<Map<String, Object>> productosMaestro(@RequestParam(required = false) String query,
                                                              @RequestParam(required = false) String categoriaId,
                                                              @RequestParam(required = false) String subcategoriaId,
                                                              @RequestParam(required = false) String familiaId) {
    return service.productosMaestro(query, categoriaId, subcategoriaId, familiaId);
  }

  @GetMapping("/productos-maestro/paginado")
  public ResponseEntity<Map<String, Object>> productosMaestroPaginado(@RequestParam(required = false) String query,
                                                                      @RequestParam(required = false) String categoriaId,
                                                                      @RequestParam(required = false) String subcategoriaId,
                                                                      @RequestParam(required = false) String familiaId,
                                                                      @RequestParam(required = false) String excludeProductoMaestroIds,
                                                                      @RequestParam(required = false) Integer page,
                                                                      @RequestParam(required = false) Integer size) {
    return service.productosMaestroPaginado(query, categoriaId, subcategoriaId, familiaId, excludeProductoMaestroIds, page, size);
  }

  @GetMapping("/productos-maestro/{productoMaestroId}")
  public ResponseEntity<Map<String, Object>> productoMaestroDetalle(@PathVariable String productoMaestroId) {
    return service.productoMaestroDetalle(productoMaestroId);
  }

  @PostMapping("/productos-maestro")
  public ResponseEntity<Map<String, Object>> createProductoMaestro(HttpServletRequest request,
                                                                   @RequestBody(required = false) Requests.ProductoMaestroRequest body) {
    return service.createProductoMaestro(request, body);
  }

  @PatchMapping("/productos-maestro/{productoMaestroId}")
  public ResponseEntity<Map<String, Object>> updateProductoMaestro(HttpServletRequest request,
                                                                   @PathVariable String productoMaestroId,
                                                                   @RequestBody(required = false) Requests.ProductoMaestroRequest body) {
    return service.updateProductoMaestro(request, productoMaestroId, body);
  }

  @PutMapping("/productos-maestro/{productoMaestroId}/atributos")
  public ResponseEntity<Map<String, Object>> putAtributosProducto(HttpServletRequest request,
                                                                  @PathVariable String productoMaestroId,
                                                                  @RequestBody(required = false) List<Map<String, Object>> body) {
    return service.putAtributosProducto(request, productoMaestroId, body);
  }

  @DeleteMapping("/productos-maestro/{productoMaestroId}")
  public ResponseEntity<Map<String, Object>> deleteProductoMaestro(HttpServletRequest request,
                                                                   @PathVariable String productoMaestroId) {
    return service.deleteProductoMaestro(request, productoMaestroId);
  }

}
