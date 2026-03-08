package com.appconstruct.backendjava.service;

import com.appconstruct.backendjava.dto.request.Requests;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class AdminDomainService {
  private static final Logger log = LoggerFactory.getLogger(AdminDomainService.class);
  private final AppConstructFacadeService facade;

  public AdminDomainService(AppConstructFacadeService facade) {
    this.facade = facade;
    log.info("AdminDomainService inicializado.");
  }

  public ResponseEntity<Map<String, Object>> adminUsuarios(HttpServletRequest request) {
    log.debug("AdminDomainService.adminUsuarios invocado.");
    return facade.adminUsuarios(request);
  }

  public ResponseEntity<Map<String, Object>> adminCreateUsuario(HttpServletRequest request, Requests.AdminCreateUsuarioRequest body) {
    log.debug("AdminDomainService.adminCreateUsuario invocado.");
    return facade.adminCreateUsuario(request, body);
  }

  public ResponseEntity<Map<String, Object>> adminUpdateUsuario(HttpServletRequest request, String usuarioId, Requests.AdminUpdateUsuarioRequest body) {
    log.debug("AdminDomainService.adminUpdateUsuario invocado. usuarioId={}", usuarioId);
    return facade.adminUpdateUsuario(request, usuarioId, body);
  }

  public ResponseEntity<Map<String, Object>> adminDeleteUsuario(HttpServletRequest request, String usuarioId) {
    log.debug("AdminDomainService.adminDeleteUsuario invocado. usuarioId={}", usuarioId);
    return facade.adminDeleteUsuario(request, usuarioId);
  }

  public ResponseEntity<Map<String, Object>> adminMetricas(HttpServletRequest request) {
    log.debug("AdminDomainService.adminMetricas invocado.");
    return facade.adminMetricas(request);
  }
}
