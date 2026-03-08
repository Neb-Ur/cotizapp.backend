package com.appconstruct.backendjava.service;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class BusquedaDomainService {
  private static final Logger log = LoggerFactory.getLogger(BusquedaDomainService.class);
  private final AppConstructFacadeService facade;

  public BusquedaDomainService(AppConstructFacadeService facade) {
    this.facade = facade;
    log.info("BusquedaDomainService inicializado.");
  }

  public ResponseEntity<Map<String, Object>> busqueda(String query, String categoriaId, String subcategoriaId, String familiaId, String sort) {
    log.debug("BusquedaDomainService.busqueda invocado. query={}, categoriaId={}, subcategoriaId={}, familiaId={}, sort={}",
      query, categoriaId, subcategoriaId, familiaId, sort);
    return facade.busqueda(query, categoriaId, subcategoriaId, familiaId, sort);
  }

  public ResponseEntity<Map<String, Object>> productosOpciones(String categoriaId, String subcategoriaId, String familiaId) {
    log.debug("BusquedaDomainService.productosOpciones invocado. categoriaId={}, subcategoriaId={}, familiaId={}",
      categoriaId, subcategoriaId, familiaId);
    return facade.productosOpciones(categoriaId, subcategoriaId, familiaId);
  }

  public ResponseEntity<Map<String, Object>> productosPorFamilia(String familiaId, String search) {
    log.debug("BusquedaDomainService.productosPorFamilia invocado. familiaId={}, search={}", familiaId, search);
    return facade.productosPorFamilia(familiaId, search);
  }

  public ResponseEntity<Map<String, Object>> productosPopulares(String search, String limit) {
    log.debug("BusquedaDomainService.productosPopulares invocado. search={}, limit={}", search, limit);
    return facade.productosPopulares(search, limit);
  }

  public ResponseEntity<Map<String, Object>> productoDetalle(String producto) {
    log.debug("BusquedaDomainService.productoDetalle invocado. producto={}", producto);
    return facade.productoDetalle(producto);
  }

  public ResponseEntity<Map<String, Object>> mejorOferta(String producto) {
    log.debug("BusquedaDomainService.mejorOferta invocado. producto={}", producto);
    return facade.mejorOferta(producto);
  }
}
