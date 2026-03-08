package com.appconstruct.backendjava.service;

import com.appconstruct.backendjava.dto.request.Requests;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class ProductosMaestroDomainService {
  private static final Logger log = LoggerFactory.getLogger(ProductosMaestroDomainService.class);
  private final AppConstructFacadeService facade;

  public ProductosMaestroDomainService(AppConstructFacadeService facade) {
    this.facade = facade;
    log.info("ProductosMaestroDomainService inicializado.");
  }

  public ResponseEntity<Map<String, Object>> productosMaestro(String query, String categoriaId, String subcategoriaId, String familiaId) {
    log.debug("ProductosMaestroDomainService.productosMaestro invocado. query={}, categoriaId={}, subcategoriaId={}, familiaId={}",
      query, categoriaId, subcategoriaId, familiaId);
    return facade.productosMaestro(query, categoriaId, subcategoriaId, familiaId);
  }

  public ResponseEntity<Map<String, Object>> productosMaestroPaginado(String query,
                                                                      String categoriaId,
                                                                      String subcategoriaId,
                                                                      String familiaId,
                                                                      String excludeProductoMaestroIds,
                                                                      Integer page,
                                                                      Integer size) {
    log.debug("ProductosMaestroDomainService.productosMaestroPaginado invocado. query={}, categoriaId={}, subcategoriaId={}, familiaId={}, page={}, size={}",
      query, categoriaId, subcategoriaId, familiaId, page, size);
    return facade.productosMaestroPaginado(query, categoriaId, subcategoriaId, familiaId, excludeProductoMaestroIds, page, size);
  }

  public ResponseEntity<Map<String, Object>> productoMaestroDetalle(String productoMaestroId) {
    log.debug("ProductosMaestroDomainService.productoMaestroDetalle invocado. productoMaestroId={}", productoMaestroId);
    return facade.productoMaestroDetalle(productoMaestroId);
  }

  public ResponseEntity<Map<String, Object>> createProductoMaestro(HttpServletRequest request, Requests.ProductoMaestroRequest body) {
    log.debug("ProductosMaestroDomainService.createProductoMaestro invocado.");
    return facade.createProductoMaestro(request, body);
  }

  public ResponseEntity<Map<String, Object>> updateProductoMaestro(HttpServletRequest request, String productoMaestroId, Requests.ProductoMaestroRequest body) {
    log.debug("ProductosMaestroDomainService.updateProductoMaestro invocado. productoMaestroId={}", productoMaestroId);
    return facade.updateProductoMaestro(request, productoMaestroId, body);
  }

  public ResponseEntity<Map<String, Object>> putAtributosProducto(HttpServletRequest request, String productoMaestroId, List<Map<String, Object>> body) {
    log.debug("ProductosMaestroDomainService.putAtributosProducto invocado. productoMaestroId={}, atributos={}",
      productoMaestroId,
      body == null ? 0 : body.size());
    return facade.putAtributosProducto(request, productoMaestroId, body);
  }

  public ResponseEntity<Map<String, Object>> deleteProductoMaestro(HttpServletRequest request, String productoMaestroId) {
    log.debug("ProductosMaestroDomainService.deleteProductoMaestro invocado. productoMaestroId={}", productoMaestroId);
    return facade.deleteProductoMaestro(request, productoMaestroId);
  }
}
