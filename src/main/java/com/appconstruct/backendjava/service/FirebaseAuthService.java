package com.appconstruct.backendjava.service;

import com.appconstruct.backendjava.api.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class FirebaseAuthService {
  private static final Logger log = LoggerFactory.getLogger(FirebaseAuthService.class);
  private final ObjectMapper objectMapper;
  private final HttpClient httpClient;

  @Value("${firebase.web-api-key:}")
  private String webApiKey;

  @Value("${firebase.auth.base-url:https://identitytoolkit.googleapis.com/v1}")
  private String authBaseUrl;

  public FirebaseAuthService(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
    this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    log.info("FirebaseAuthService inicializado.");
  }

  public boolean isConfigured() {
    return webApiKey != null && !webApiKey.isBlank();
  }

  public FirebaseUser signIn(String email, String password) {
    log.info("FirebaseAuthService.signIn iniciado. email={}", maskEmail(email));
    ObjectNode payload = objectMapper.createObjectNode();
    payload.put("email", email);
    payload.put("password", password);
    payload.put("returnSecureToken", true);
    FirebaseUser user = parseUser(post("accounts:signInWithPassword", payload));
    log.info("FirebaseAuthService.signIn completado. email={}, uid={}", maskEmail(user.email()), user.uid());
    return user;
  }

  public FirebaseUser signUp(String email, String password, String displayName) {
    log.info("FirebaseAuthService.signUp iniciado. email={}, displayName={}", maskEmail(email), displayName);
    ObjectNode payload = objectMapper.createObjectNode();
    payload.put("email", email);
    payload.put("password", password);
    payload.put("returnSecureToken", true);

    JsonNode response = post("accounts:signUp", payload);
    String idToken = text(response, "idToken");
    if (displayName != null && !displayName.isBlank() && idToken != null && !idToken.isBlank()) {
      ObjectNode updatePayload = objectMapper.createObjectNode();
      updatePayload.put("idToken", idToken);
      updatePayload.put("displayName", displayName);
      updatePayload.put("returnSecureToken", true);
      response = post("accounts:update", updatePayload);
    }

    FirebaseUser user = parseUser(response);
    log.info("FirebaseAuthService.signUp completado. email={}, uid={}", maskEmail(user.email()), user.uid());
    return user;
  }

  private JsonNode post(String path, ObjectNode payload) {
    if (!isConfigured()) {
      throw new IllegalStateException("Firebase Auth no esta configurado.");
    }

    try {
      log.debug("FirebaseAuthService.post ejecutando request. path={}", path);
      HttpRequest request = HttpRequest.newBuilder()
        .uri(URI.create(authBaseUrl + "/" + path + "?key=" + webApiKey))
        .timeout(Duration.ofSeconds(15))
        .header("Content-Type", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload), StandardCharsets.UTF_8))
        .build();

      HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      JsonNode body = response.body() == null || response.body().isBlank()
        ? objectMapper.createObjectNode()
        : objectMapper.readTree(response.body());

      if (response.statusCode() >= 200 && response.statusCode() < 300) {
        log.debug("FirebaseAuthService.post exitoso. path={}, status={}", path, response.statusCode());
        return body;
      }

      log.warn("FirebaseAuthService.post rechazo respuesta. path={}, status={}", path, response.statusCode());
      throw mapFirebaseError(body, response.statusCode());
    } catch (IOException ex) {
      log.error("FirebaseAuthService.post fallo de I/O. path={}", path, ex);
      throw new ApiException("AUTH_PROVIDER_ERROR", "No fue posible comunicarse con Firebase Auth.", 502);
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      log.error("FirebaseAuthService.post interrumpido. path={}", path, ex);
      throw new ApiException("AUTH_PROVIDER_INTERRUPTED", "La autenticacion con Firebase fue interrumpida.", 502);
    }
  }

  private ApiException mapFirebaseError(JsonNode body, int statusCode) {
    String rawMessage = text(body.path("error"), "message");
    String code = rawMessage == null ? null : rawMessage.split(" : ", 2)[0];

    if ("INVALID_LOGIN_CREDENTIALS".equals(code) || "INVALID_PASSWORD".equals(code) || "EMAIL_NOT_FOUND".equals(code)) {
      return new ApiException("AUTH_INVALID_CREDENTIALS", "Credenciales invalidas.", 401);
    }
    if ("USER_DISABLED".equals(code)) {
      return new ApiException("AUTH_BLOCKED", "Tu cuenta esta bloqueada en Firebase.", 403);
    }
    if ("EMAIL_EXISTS".equals(code)) {
      return new ApiException("AUTH_EMAIL_EXISTS", "Ya existe una cuenta con este correo.", 409);
    }
    if (code != null && code.startsWith("WEAK_PASSWORD")) {
      return new ApiException("AUTH_WEAK_PASSWORD", "La contrasena no cumple el minimo requerido por Firebase.", 400);
    }
    if ("INVALID_EMAIL".equals(code)) {
      return new ApiException("AUTH_INVALID_PAYLOAD", "El correo no es valido.", 400);
    }
    if ("OPERATION_NOT_ALLOWED".equals(code) || "PROJECT_NOT_FOUND".equals(code) || "CONFIGURATION_NOT_FOUND".equals(code)) {
      return new ApiException("AUTH_PROVIDER_MISCONFIGURED", "Firebase Auth no esta configurado correctamente.", 500);
    }

    return new ApiException("AUTH_PROVIDER_ERROR", "Firebase Auth rechazo la solicitud.", statusCode >= 400 ? statusCode : 502);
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

  private FirebaseUser parseUser(JsonNode response) {
    String idToken = text(response, "idToken");
    return new FirebaseUser(
      text(response, "localId"),
      text(response, "email"),
      text(response, "displayName"),
      idToken,
      parseClaims(idToken)
    );
  }

  private JsonNode parseClaims(String idToken) {
    if (idToken == null || idToken.isBlank()) {
      return objectMapper.createObjectNode();
    }

    String[] segments = idToken.split("\\.");
    if (segments.length < 2) {
      return objectMapper.createObjectNode();
    }

    try {
      byte[] decoded = Base64.getUrlDecoder().decode(segments[1]);
      return objectMapper.readTree(decoded);
    } catch (Exception ex) {
      return objectMapper.createObjectNode();
    }
  }

  private String text(JsonNode node, String fieldName) {
    JsonNode value = node == null ? null : node.get(fieldName);
    if (value == null || value.isNull()) {
      return null;
    }
    String out = value.asText();
    return out == null || out.isBlank() ? null : out.trim();
  }

  public record FirebaseUser(String uid, String email, String displayName, String idToken, JsonNode claims) {
    public String claimText(String... keys) {
      if (claims == null) {
        return null;
      }
      return Arrays.stream(keys)
        .map(key -> claims.get(key))
        .filter(node -> node != null && !node.isNull())
        .map(JsonNode::asText)
        .filter(value -> value != null && !value.isBlank())
        .findFirst()
        .orElse(null);
    }
  }
}
