package com.appconstruct.backendjava.controller;

import com.appconstruct.backendjava.dto.request.Requests;
import com.appconstruct.backendjava.service.AdminDomainService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
  private final AdminDomainService service;

  public AdminController(AdminDomainService service) {
    this.service = service;
  }

  @GetMapping("/usuarios")
  public ResponseEntity<Map<String, Object>> adminUsuarios(HttpServletRequest request) {
    return service.adminUsuarios(request);
  }

  @PostMapping("/usuarios")
  public ResponseEntity<Map<String, Object>> adminCreateUsuario(HttpServletRequest request,
                                                                @RequestBody(required = false) Requests.AdminCreateUsuarioRequest body) {
    return service.adminCreateUsuario(request, body);
  }

  @PatchMapping("/usuarios/{usuarioId}")
  public ResponseEntity<Map<String, Object>> adminUpdateUsuario(HttpServletRequest request,
                                                                @PathVariable String usuarioId,
                                                                @RequestBody(required = false) Requests.AdminUpdateUsuarioRequest body) {
    return service.adminUpdateUsuario(request, usuarioId, body);
  }

  @DeleteMapping("/usuarios/{usuarioId}")
  public ResponseEntity<Map<String, Object>> adminDeleteUsuario(HttpServletRequest request,
                                                                @PathVariable String usuarioId) {
    return service.adminDeleteUsuario(request, usuarioId);
  }

  @GetMapping("/metricas")
  public ResponseEntity<Map<String, Object>> adminMetricas(HttpServletRequest request) {
    return service.adminMetricas(request);
  }
}
