package com.appconstruct.backendjava.controller;

import com.appconstruct.backendjava.dto.request.Requests;
import com.appconstruct.backendjava.service.AuthDomainService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
  private final AuthDomainService service;

  public AuthController(AuthDomainService service) {
    this.service = service;
  }

  @PostMapping("/login")
  public ResponseEntity<Map<String, Object>> login(@RequestBody(required = false) Requests.LoginRequest body) {
    return service.login(body);
  }

  @PostMapping("/register")
  public ResponseEntity<Map<String, Object>> register(@RequestBody(required = false) Requests.RegisterRequest body) {
    return service.register(body);
  }

  @GetMapping("/me")
  public ResponseEntity<Map<String, Object>> me(HttpServletRequest request) {
    return service.me(request);
  }

  @PatchMapping("/me")
  public ResponseEntity<Map<String, Object>> updateMe(HttpServletRequest request,
                                                      @RequestBody(required = false) Requests.UpdateProfileRequest body) {
    return service.updateMe(request, body);
  }

  @PostMapping("/logout")
  public ResponseEntity<Map<String, Object>> logout(HttpServletRequest request) {
    return service.logout(request);
  }
}
