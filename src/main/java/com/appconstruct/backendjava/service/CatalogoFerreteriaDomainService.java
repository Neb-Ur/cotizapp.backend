package com.appconstruct.backendjava.service;

import com.appconstruct.backendjava.dto.request.Requests;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class CatalogoFerreteriaDomainService {
  private static final Logger log = LoggerFactory.getLogger(CatalogoFerreteriaDomainService.class);
  private final AppConstructFacadeService facade;

  public CatalogoFerreteriaDomainService(AppConstructFacadeService facade) {
    this.facade = facade;
    log.info("CatalogoFerreteriaDomainService inicializado.");
  }

  public ResponseEntity<Map<String, Object>> getFerreteriaByOwner(HttpServletRequest request, String usuarioDuenoId) {
    log.debug("CatalogoFerreteriaDomainService.getFerreteriaByOwner invocado. usuarioDuenoId={}", usuarioDuenoId);
    return facade.getFerreteriaByOwner(request, usuarioDuenoId);
  }

  public ResponseEntity<Map<String, Object>> getCatalogoFerreteria(HttpServletRequest request, String ferreteriaId, String query,
                                                                    String categoriaId, String subcategoriaId, String familiaId) {
    log.debug("CatalogoFerreteriaDomainService.getCatalogoFerreteria invocado. ferreteriaId={}, query={}, categoriaId={}, subcategoriaId={}, familiaId={}",
      ferreteriaId, query, categoriaId, subcategoriaId, familiaId);
    return facade.getCatalogoFerreteria(request, ferreteriaId, query, categoriaId, subcategoriaId, familiaId);
  }

  public ResponseEntity<Map<String, Object>> vincularCatalogo(HttpServletRequest request, String ferreteriaId, Requests.VincularCatalogoRequest body) {
    log.debug("CatalogoFerreteriaDomainService.vincularCatalogo invocado. ferreteriaId={}", ferreteriaId);
    return facade.vincularCatalogo(request, ferreteriaId, body);
  }

  public ResponseEntity<Map<String, Object>> updateCatalogoFerreteria(HttpServletRequest request, String ferreteriaId,
                                                                       String productoFerreteriaId, Requests.UpdateProductoFerreteriaRequest body) {
    log.debug("CatalogoFerreteriaDomainService.updateCatalogoFerreteria invocado. ferreteriaId={}, productoFerreteriaId={}",
      ferreteriaId, productoFerreteriaId);
    return facade.updateCatalogoFerreteria(request, ferreteriaId, productoFerreteriaId, body);
  }

  public ResponseEntity<Map<String, Object>> deleteCatalogoFerreteria(HttpServletRequest request, String ferreteriaId, String productoFerreteriaId) {
    log.debug("CatalogoFerreteriaDomainService.deleteCatalogoFerreteria invocado. ferreteriaId={}, productoFerreteriaId={}",
      ferreteriaId, productoFerreteriaId);
    return facade.deleteCatalogoFerreteria(request, ferreteriaId, productoFerreteriaId);
  }
}
