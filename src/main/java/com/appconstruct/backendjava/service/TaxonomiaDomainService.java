package com.appconstruct.backendjava.service;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class TaxonomiaDomainService {
  private static final Logger log = LoggerFactory.getLogger(TaxonomiaDomainService.class);
  private final AppConstructFacadeService facade;

  public TaxonomiaDomainService(AppConstructFacadeService facade) {
    this.facade = facade;
    log.info("TaxonomiaDomainService inicializado.");
  }

  public ResponseEntity<Map<String, Object>> categorias() {
    log.debug("TaxonomiaDomainService.categorias invocado.");
    return facade.categorias();
  }

  public ResponseEntity<Map<String, Object>> createCategoria(HttpServletRequest request, Map<String, Object> body) {
    log.debug("TaxonomiaDomainService.createCategoria invocado.");
    return facade.createCategoria(request, body);
  }

  public ResponseEntity<Map<String, Object>> updateCategoria(HttpServletRequest request, String categoriaId, Map<String, Object> body) {
    log.debug("TaxonomiaDomainService.updateCategoria invocado. categoriaId={}", categoriaId);
    return facade.updateCategoria(request, categoriaId, body);
  }

  public ResponseEntity<Map<String, Object>> deleteCategoria(HttpServletRequest request, String categoriaId) {
    log.debug("TaxonomiaDomainService.deleteCategoria invocado. categoriaId={}", categoriaId);
    return facade.deleteCategoria(request, categoriaId);
  }

  public ResponseEntity<Map<String, Object>> subcategorias(String categoriaId) {
    log.debug("TaxonomiaDomainService.subcategorias invocado. categoriaId={}", categoriaId);
    return facade.subcategorias(categoriaId);
  }

  public ResponseEntity<Map<String, Object>> createSubcategoria(HttpServletRequest request, Map<String, Object> body) {
    log.debug("TaxonomiaDomainService.createSubcategoria invocado.");
    return facade.createSubcategoria(request, body);
  }

  public ResponseEntity<Map<String, Object>> updateSubcategoria(HttpServletRequest request, String subcategoriaId, Map<String, Object> body) {
    log.debug("TaxonomiaDomainService.updateSubcategoria invocado. subcategoriaId={}", subcategoriaId);
    return facade.updateSubcategoria(request, subcategoriaId, body);
  }

  public ResponseEntity<Map<String, Object>> deleteSubcategoria(HttpServletRequest request, String subcategoriaId) {
    log.debug("TaxonomiaDomainService.deleteSubcategoria invocado. subcategoriaId={}", subcategoriaId);
    return facade.deleteSubcategoria(request, subcategoriaId);
  }

  public ResponseEntity<Map<String, Object>> familias(String subcategoriaId) {
    log.debug("TaxonomiaDomainService.familias invocado. subcategoriaId={}", subcategoriaId);
    return facade.familias(subcategoriaId);
  }

  public ResponseEntity<Map<String, Object>> createFamilia(HttpServletRequest request, Map<String, Object> body) {
    log.debug("TaxonomiaDomainService.createFamilia invocado.");
    return facade.createFamilia(request, body);
  }

  public ResponseEntity<Map<String, Object>> updateFamilia(HttpServletRequest request, String familiaId, Map<String, Object> body) {
    log.debug("TaxonomiaDomainService.updateFamilia invocado. familiaId={}", familiaId);
    return facade.updateFamilia(request, familiaId, body);
  }

  public ResponseEntity<Map<String, Object>> deleteFamilia(HttpServletRequest request, String familiaId) {
    log.debug("TaxonomiaDomainService.deleteFamilia invocado. familiaId={}", familiaId);
    return facade.deleteFamilia(request, familiaId);
  }

  public ResponseEntity<Map<String, Object>> definiciones(String familiaId) {
    log.debug("TaxonomiaDomainService.definiciones invocado. familiaId={}", familiaId);
    return facade.definiciones(familiaId);
  }

  public ResponseEntity<Map<String, Object>> createDefinicion(HttpServletRequest request, String familiaId, Map<String, Object> body) {
    log.debug("TaxonomiaDomainService.createDefinicion invocado. familiaId={}", familiaId);
    return facade.createDefinicion(request, familiaId, body);
  }

  public ResponseEntity<Map<String, Object>> updateDefinicion(HttpServletRequest request, String familiaId, String definicionId, Map<String, Object> body) {
    log.debug("TaxonomiaDomainService.updateDefinicion invocado. familiaId={}, definicionId={}", familiaId, definicionId);
    return facade.updateDefinicion(request, familiaId, definicionId, body);
  }

  public ResponseEntity<Map<String, Object>> deleteDefinicion(HttpServletRequest request, String familiaId, String definicionId) {
    log.debug("TaxonomiaDomainService.deleteDefinicion invocado. familiaId={}, definicionId={}", familiaId, definicionId);
    return facade.deleteDefinicion(request, familiaId, definicionId);
  }
}
