package com.appconstruct.backendjava.config;

import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class DatabaseUrlResolver {
  private DatabaseUrlResolver() {
  }

  public static ResolvedDatabaseUrl resolve(String rawDatabaseUrl) {
    String sanitized = stripWrappingQuotes(rawDatabaseUrl == null ? "" : rawDatabaseUrl.trim());
    if (sanitized.isBlank()) {
      throw new IllegalArgumentException("DATABASE_URL esta vacia.");
    }

    String normalized = sanitized.startsWith("jdbc:") ? sanitized.substring("jdbc:".length()) : sanitized;
    if (normalized.startsWith("postgres://")) {
      normalized = "postgresql://" + normalized.substring("postgres://".length());
    }
    if (!normalized.startsWith("postgresql://")) {
      throw new IllegalArgumentException("DATABASE_URL debe usar esquema postgresql:// o jdbc:postgresql://");
    }

    URI uri = URI.create(normalized);
    String host = Objects.requireNonNull(uri.getHost(), "DATABASE_URL no contiene host.");
    int port = uri.getPort() > 0 ? uri.getPort() : 5432;
    String path = uri.getPath();
    String database = path == null ? "" : path.replaceFirst("^/", "");
    if (database.isBlank()) {
      throw new IllegalArgumentException("DATABASE_URL no contiene nombre de base de datos.");
    }

    Credentials credentials = credentialsFromUri(uri);
    LinkedHashMap<String, String> params = flattenQuery(uri.getRawQuery());
    String schema = firstNotBlank(params.remove("currentSchema"), params.remove("schema"), "public");
    params.put("currentSchema", schema);

    if (credentials.username.isBlank() && params.containsKey("user")) {
      credentials = new Credentials(params.remove("user"), credentials.password);
    }
    if (credentials.password.isBlank() && params.containsKey("password")) {
      credentials = new Credentials(credentials.username, params.remove("password"));
    }

    String jdbcUrl = "jdbc:postgresql://" + host + ":" + port + "/" + database + toQueryString(params);
    return new ResolvedDatabaseUrl(jdbcUrl, credentials.username, credentials.password, schema);
  }

  private static Credentials credentialsFromUri(URI uri) {
    String userInfo = uri.getUserInfo();
    if (userInfo == null || userInfo.isBlank()) {
      return new Credentials("", "");
    }
    String[] parts = userInfo.split(":", 2);
    String username = decode(parts[0]);
    String password = parts.length > 1 ? decode(parts[1]) : "";
    return new Credentials(username, password);
  }

  private static String stripWrappingQuotes(String value) {
    if (value.length() >= 2) {
      boolean wrappedByDouble = value.startsWith("\"") && value.endsWith("\"");
      boolean wrappedBySingle = value.startsWith("'") && value.endsWith("'");
      if (wrappedByDouble || wrappedBySingle) {
        return value.substring(1, value.length() - 1);
      }
    }
    return value;
  }

  private static String firstNotBlank(String... values) {
    for (String value : values) {
      if (value != null && !value.isBlank()) {
        return value;
      }
    }
    return "";
  }

  private static LinkedHashMap<String, String> flattenQuery(String rawQuery) {
    LinkedHashMap<String, String> output = new LinkedHashMap<>();
    if (rawQuery == null || rawQuery.isBlank()) {
      return output;
    }

    String[] pairs = rawQuery.split("&");
    for (String pair : pairs) {
      if (pair == null || pair.isBlank()) {
        continue;
      }
      String[] split = pair.split("=", 2);
      String key = decode(split[0]);
      if (key.isBlank()) {
        continue;
      }
      String value = split.length > 1 ? decode(split[1]) : "";
      output.put(key, value);
    }
    return output;
  }

  private static String toQueryString(LinkedHashMap<String, String> params) {
    if (params.isEmpty()) {
      return "";
    }

    List<String> output = new ArrayList<>();
    for (Map.Entry<String, String> entry : params.entrySet()) {
      String key = encode(entry.getKey());
      String value = encode(entry.getValue());
      output.add(key + "=" + value);
    }
    return "?" + String.join("&", output);
  }

  private static String encode(String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8);
  }

  private static String decode(String value) {
    return URLDecoder.decode(value, StandardCharsets.UTF_8);
  }

  private record Credentials(String username, String password) {
  }

  public record ResolvedDatabaseUrl(String jdbcUrl, String username, String password, String schema) {
  }
}
