package com.appconstruct.backendjava.service;

import com.appconstruct.backendjava.dto.request.Requests;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class AuthDomainService {
  private static final Logger log = LoggerFactory.getLogger(AuthDomainService.class);
  private final AppConstructFacadeService facade;

  public AuthDomainService(AppConstructFacadeService facade) {
    this.facade = facade;
    log.info("AuthDomainService inicializado.");
  }

  public ResponseEntity<Map<String, Object>> login(Requests.LoginRequest body) {
    log.debug("AuthDomainService.login invocado. correo={}", maskEmail(body == null ? null : body.correo));
    return facade.login(body);
  }

  public ResponseEntity<Map<String, Object>> register(Requests.RegisterRequest body) {
    log.debug("AuthDomainService.register invocado. correo={}, rol={}",
      maskEmail(body == null ? null : body.correo),
      body == null ? null : body.rol);
    return facade.register(body);
  }

  public ResponseEntity<Map<String, Object>> me(HttpServletRequest request) {
    log.debug("AuthDomainService.me invocado.");
    return facade.me(request);
  }

  public ResponseEntity<Map<String, Object>> updateMe(HttpServletRequest request, Requests.UpdateProfileRequest body) {
    log.debug("AuthDomainService.updateMe invocado.");
    return facade.updateMe(request, body);
  }

  public ResponseEntity<Map<String, Object>> logout(HttpServletRequest request) {
    log.debug("AuthDomainService.logout invocado.");
    return facade.logout(request);
  }

  private String maskEmail(String email) {
    if (email == null || email.isBlank() || !email.contains("@")) {
      return email;
    }
    String[] parts = email.trim().split("@", 2);
    if (parts[0].length() <= 2) {
      return "***@" + parts[1];
    }
    return parts[0].substring(0, 2) + "***@" + parts[1];
  }
}
