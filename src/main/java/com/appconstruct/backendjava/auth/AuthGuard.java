package com.appconstruct.backendjava.auth;

import com.appconstruct.backendjava.api.ApiException;
import com.appconstruct.backendjava.entity.CP_Usuario;
import com.appconstruct.backendjava.repository.InMemoryRepository;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import org.springframework.stereotype.Component;

@Component
public class AuthGuard {
  private final InMemoryRepository db;

  public AuthGuard(InMemoryRepository db) {
    this.db = db;
  }

  public String getTokenFromRequest(HttpServletRequest request) {
    String value = request.getHeader("authorization");
    if (value == null || value.isBlank()) {
      value = request.getHeader("Authorization");
    }
    if (value == null || value.isBlank()) {
      return null;
    }
    String[] split = value.split(" ");
    if (split.length < 2 || !"bearer".equalsIgnoreCase(split[0]) || split[1].isBlank()) {
      return null;
    }
    return split[1].trim();
  }

  public String requireAuth(HttpServletRequest request) {
    String token = getTokenFromRequest(request);
    if (token == null) {
      throw new ApiException("AUTH_REQUIRED", "Debes iniciar sesion.", 401);
    }

    InMemoryRepository.SessionState session = db.getSession(token);
    if (session == null) {
      throw new ApiException("AUTH_INVALID_TOKEN", "Token invalido o expirado.", 401);
    }

    return session.usuarioId;
  }

  public CP_Usuario requireRole(HttpServletRequest request, String... roles) {
    String userId = requireAuth(request);
    CP_Usuario user = db.usuarios.stream().filter(item -> item.id.equals(userId)).findFirst().orElse(null);
    if (user == null) {
      throw new ApiException("AUTH_NOT_FOUND", "Usuario no encontrado.", 401);
    }

    boolean allowed = Arrays.stream(roles).anyMatch(r -> r.equals(user.rol));
    if (!allowed) {
      throw new ApiException("AUTH_FORBIDDEN", "No tienes permisos para esta accion.", 403);
    }

    return user;
  }
}
