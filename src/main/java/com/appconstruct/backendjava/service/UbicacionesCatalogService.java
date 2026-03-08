package com.appconstruct.backendjava.service;

import com.appconstruct.backendjava.config.DatabaseUrlResolver;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class UbicacionesCatalogService {
  private static final Logger log = LoggerFactory.getLogger(UbicacionesCatalogService.class);
  private static final List<Path> CATALOG_PATH_CANDIDATES = List.of(
    Path.of("data", "chile-locations.json"),
    Path.of("..", "backend-java", "data", "chile-locations.json")
  );
  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper()
    .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

  @Value("${DATABASE_URL:}")
  private String rawDatabaseUrl;

  private volatile LocationsFile fallbackCatalog;

  public List<LocationOption> regiones(String query) {
    List<LocationOption> databaseResults = queryRegionsFromDatabase(query);
    if (!databaseResults.isEmpty()) {
      return databaseResults;
    }

    String filter = lower(query);
    return loadFallbackCatalog().regions.stream()
      .filter(item -> matches(item.name, filter))
      .sorted(Comparator.comparing(LocationOption::name))
      .toList();
  }

  public List<LocationOption> ciudades(String regionId, String query) {
    String normalizedRegionId = normalize(regionId);
    if (normalizedRegionId == null) {
      return List.of();
    }

    List<LocationOption> databaseResults = queryCitiesFromDatabase(normalizedRegionId, query);
    if (!databaseResults.isEmpty()) {
      return databaseResults;
    }

    String filter = lower(query);
    return loadFallbackCatalog().cities.stream()
      .filter(item -> normalizedRegionId.equals(item.regionId))
      .filter(item -> matches(item.name, filter))
      .sorted(Comparator.comparing(LocationOption::name))
      .toList();
  }

  public List<LocationOption> comunas(String cityId, String query) {
    String normalizedCityId = normalize(cityId);
    if (normalizedCityId == null) {
      return List.of();
    }

    List<LocationOption> databaseResults = queryCommunesFromDatabase(normalizedCityId, query);
    if (!databaseResults.isEmpty()) {
      return databaseResults;
    }

    String filter = lower(query);
    return loadFallbackCatalog().communes.stream()
      .filter(item -> normalizedCityId.equals(item.cityId))
      .filter(item -> matches(item.name, filter))
      .sorted(Comparator.comparing(LocationOption::name))
      .toList();
  }

  public boolean isValidSelection(String regionName, String cityName, String communeName) {
    String normalizedRegionName = normalize(regionName);
    String normalizedCityName = normalize(cityName);
    String normalizedCommuneName = normalize(communeName);
    if (normalizedRegionName == null || normalizedCityName == null || normalizedCommuneName == null) {
      return false;
    }

    Boolean databaseResult = validateSelectionInDatabase(normalizedRegionName, normalizedCityName, normalizedCommuneName);
    if (databaseResult != null) {
      return databaseResult;
    }

    LocationsFile fallback = loadFallbackCatalog();
    LocationOption region = fallback.regions.stream()
      .filter(item -> equalsIgnoreCase(item.name, normalizedRegionName))
      .findFirst()
      .orElse(null);
    if (region == null) {
      return false;
    }

    LocationOption city = fallback.cities.stream()
      .filter(item -> region.id.equals(item.regionId) && equalsIgnoreCase(item.name, normalizedCityName))
      .findFirst()
      .orElse(null);
    if (city == null) {
      return false;
    }

    return fallback.communes.stream()
      .anyMatch(item -> city.id.equals(item.cityId) && equalsIgnoreCase(item.name, normalizedCommuneName));
  }

  private List<LocationOption> queryRegionsFromDatabase(String query) {
    if (!isDatabaseConfigured()) {
      return List.of();
    }

    String sql = "SELECT id, nombre FROM cp_region WHERE (? IS NULL OR LOWER(nombre) LIKE ?) ORDER BY nombre";
    String filter = likeParam(query);
    return executeQuery(sql, statement -> {
      statement.setString(1, filter == null ? null : filter);
      statement.setString(2, filter);
    }, resultSet -> new LocationOption(
      resultSet.getString("id"),
      resultSet.getString("nombre"),
      null,
      null
    ));
  }

  private List<LocationOption> queryCitiesFromDatabase(String regionId, String query) {
    if (!isDatabaseConfigured()) {
      return List.of();
    }

    String sql = "SELECT id, nombre, region_id FROM cp_ciudad WHERE region_id = ? AND (? IS NULL OR LOWER(nombre) LIKE ?) ORDER BY nombre";
    String filter = likeParam(query);
    return executeQuery(sql, statement -> {
      statement.setString(1, regionId);
      statement.setString(2, filter == null ? null : filter);
      statement.setString(3, filter);
    }, resultSet -> new LocationOption(
      resultSet.getString("id"),
      resultSet.getString("nombre"),
      resultSet.getString("region_id"),
      null
    ));
  }

  private List<LocationOption> queryCommunesFromDatabase(String cityId, String query) {
    if (!isDatabaseConfigured()) {
      return List.of();
    }

    String sql = "SELECT id, nombre, region_id, ciudad_id FROM cp_comuna WHERE ciudad_id = ? AND (? IS NULL OR LOWER(nombre) LIKE ?) ORDER BY nombre";
    String filter = likeParam(query);
    return executeQuery(sql, statement -> {
      statement.setString(1, cityId);
      statement.setString(2, filter == null ? null : filter);
      statement.setString(3, filter);
    }, resultSet -> new LocationOption(
      resultSet.getString("id"),
      resultSet.getString("nombre"),
      resultSet.getString("region_id"),
      resultSet.getString("ciudad_id")
    ));
  }

  private Boolean validateSelectionInDatabase(String regionName, String cityName, String communeName) {
    if (!isDatabaseConfigured()) {
      return null;
    }

    String sql = "SELECT 1 "
      + "FROM cp_region r "
      + "JOIN cp_ciudad c ON c.region_id = r.id "
      + "JOIN cp_comuna m ON m.region_id = r.id AND m.ciudad_id = c.id "
      + "WHERE LOWER(r.nombre) = ? AND LOWER(c.nombre) = ? AND LOWER(m.nombre) = ? "
      + "LIMIT 1";

    try (Connection connection = openConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, lower(regionName));
      statement.setString(2, lower(cityName));
      statement.setString(3, lower(communeName));
      try (ResultSet resultSet = statement.executeQuery()) {
        return resultSet.next();
      }
    } catch (Exception ex) {
      log.warn("UbicacionesCatalogService no pudo validar ubicacion en PostgreSQL. Se usa fallback.", ex);
      return null;
    }
  }

  private <T> List<T> executeQuery(String sql, StatementConfigurer configurer, ResultMapper<T> mapper) {
    try (Connection connection = openConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      configurer.configure(statement);
      try (ResultSet resultSet = statement.executeQuery()) {
        List<T> output = new ArrayList<>();
        while (resultSet.next()) {
          output.add(mapper.map(resultSet));
        }
        return output;
      }
    } catch (Exception ex) {
      log.warn("UbicacionesCatalogService no pudo consultar PostgreSQL. Se usa fallback.", ex);
      return List.of();
    }
  }

  private Connection openConnection() throws SQLException {
    DatabaseUrlResolver.ResolvedDatabaseUrl resolved = DatabaseUrlResolver.resolve(rawDatabaseUrl);
    return DriverManager.getConnection(resolved.jdbcUrl(), resolved.username(), resolved.password());
  }

  private boolean isDatabaseConfigured() {
    return rawDatabaseUrl != null && !rawDatabaseUrl.trim().isBlank();
  }

  private LocationsFile loadFallbackCatalog() {
    LocationsFile current = fallbackCatalog;
    if (current != null) {
      return current;
    }

    synchronized (this) {
      if (fallbackCatalog != null) {
        return fallbackCatalog;
      }

      for (Path candidate : CATALOG_PATH_CANDIDATES) {
        if (!Files.exists(candidate)) {
          continue;
        }
        try {
          fallbackCatalog = OBJECT_MAPPER.readValue(Files.readString(candidate), LocationsFile.class);
          log.info("UbicacionesCatalogService cargo catalogo fallback desde {}.", candidate);
          return fallbackCatalog;
        } catch (IOException ex) {
          log.error("UbicacionesCatalogService no pudo leer catalogo fallback desde {}.", candidate, ex);
        }
      }

      fallbackCatalog = new LocationsFile();
      fallbackCatalog.regions = List.of();
      fallbackCatalog.cities = List.of();
      fallbackCatalog.communes = List.of();
      return fallbackCatalog;
    }
  }

  private boolean matches(String value, String filter) {
    if (filter == null) {
      return true;
    }
    return lower(value).contains(filter);
  }

  private boolean equalsIgnoreCase(String left, String right) {
    return lower(left).equals(lower(right));
  }

  private String likeParam(String value) {
    String normalized = normalize(value);
    return normalized == null ? null : "%" + lower(normalized) + "%";
  }

  private String normalize(String value) {
    if (value == null) {
      return null;
    }
    String output = value.trim();
    return output.isEmpty() ? null : output;
  }

  private String lower(String value) {
    String normalized = normalize(value);
    return normalized == null ? null : normalized.toLowerCase(Locale.ROOT);
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class LocationsFile {
    public List<LocationOption> regions = List.of();
    public List<LocationOption> cities = List.of();
    public List<LocationOption> communes = List.of();
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class LocationOption {
    public String id;
    public String name;
    public String regionId;
    public String cityId;

    public LocationOption() {
    }

    public LocationOption(String id, String name, String regionId, String cityId) {
      this.id = id;
      this.name = name;
      this.regionId = regionId;
      this.cityId = cityId;
    }

    public String id() {
      return id;
    }

    public String name() {
      return name;
    }
  }

  @FunctionalInterface
  private interface StatementConfigurer {
    void configure(PreparedStatement statement) throws SQLException;
  }

  @FunctionalInterface
  private interface ResultMapper<T> {
    T map(ResultSet resultSet) throws SQLException;
  }
}
