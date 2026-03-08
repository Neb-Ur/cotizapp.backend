package com.appconstruct.backendjava.tools;

import com.appconstruct.backendjava.config.DatabaseUrlResolver;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class UpsertCpUsuarioCli {
  private UpsertCpUsuarioCli() {
  }

  public static void main(String[] args) throws Exception {
    Map<String, String> env = loadEnvFile();
    SeedUser user = resolveUser(args, env);
    String rawDatabaseUrl = firstNotBlank(System.getenv("DATABASE_URL"), env.get("DATABASE_URL"));
    if (rawDatabaseUrl == null) {
      throw new IllegalStateException("DATABASE_URL no esta definido.");
    }

    DatabaseUrlResolver.ResolvedDatabaseUrl resolved = DatabaseUrlResolver.resolve(rawDatabaseUrl);
    Class.forName("org.postgresql.Driver");

    try (Connection connection = DriverManager.getConnection(
      resolved.jdbcUrl(),
      resolved.username(),
      resolved.password()
    )) {
      ensureTable(connection, resolved.schema());
      String existingId = findUserIdByCorreo(connection, resolved.schema(), user.correo());
      if (existingId == null) {
        insertUser(connection, resolved.schema(), user);
        System.out.println("cp_usuario insertado: " + user.correo() + " (" + user.rol() + ")");
        return;
      }

      updateUser(connection, resolved.schema(), existingId, user);
      System.out.println("cp_usuario actualizado: " + user.correo() + " (" + user.rol() + ")");
    }
  }

  private static SeedUser resolveUser(String[] args, Map<String, String> env) {
    String key = args.length == 0 ? "admin" : normalize(args[0]);
    if (!"admin".equals(key)) {
      throw new IllegalArgumentException("Solo esta soportado el usuario admin por ahora.");
    }

    return new SeedUser(
      "admin",
      "Ruben Andres Admin",
      "rubenandres462@gmail.com",
      firstNotBlank(System.getenv("BOOTSTRAP_ADMIN_PASSWORD"), env.get("BOOTSTRAP_ADMIN_PASSWORD"), "Admin123!"),
      "+56911111111",
      "Santiago",
      "Santiago",
      "Av. Admin 462",
      "premium",
      "activo"
    );
  }

  private static void ensureTable(Connection connection, String schema) throws SQLException {
    try (Statement statement = connection.createStatement()) {
      statement.execute("CREATE SCHEMA IF NOT EXISTS " + quoted(schema));
      statement.execute(
        "CREATE TABLE IF NOT EXISTS " + qualifiedTable(schema, "cp_usuario") + " ("
          + "\"id\" TEXT PRIMARY KEY,"
          + "\"ciudad\" TEXT,"
          + "\"comuna\" TEXT,"
          + "\"correo\" TEXT,"
          + "\"creado_en\" TEXT,"
          + "\"direccion\" TEXT,"
          + "\"estado_cuenta\" TEXT,"
          + "\"nombre\" TEXT,"
          + "\"password_hash\" TEXT,"
          + "\"plan_suscripcion\" TEXT,"
          + "\"rol\" TEXT,"
          + "\"telefono\" TEXT"
          + ")"
      );
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"ciudad\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"comuna\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"correo\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"creado_en\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"direccion\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"estado_cuenta\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"nombre\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"password_hash\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"plan_suscripcion\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"rol\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"telefono\" TEXT");
    }
  }

  private static String findUserIdByCorreo(Connection connection, String schema, String correo) throws SQLException {
    String sql = "SELECT id FROM " + qualifiedTable(schema, "cp_usuario") + " WHERE LOWER(correo) = LOWER(?) LIMIT 1";
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, correo);
      try (ResultSet resultSet = statement.executeQuery()) {
        return resultSet.next() ? resultSet.getString("id") : null;
      }
    }
  }

  private static void insertUser(Connection connection, String schema, SeedUser user) throws SQLException {
    String sql = "INSERT INTO " + qualifiedTable(schema, "cp_usuario")
      + " (id, rol, nombre, correo, password_hash, telefono, ciudad, comuna, direccion, plan_suscripcion, estado_cuenta, creado_en)"
      + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, UUID.randomUUID().toString());
      statement.setString(2, user.rol());
      statement.setString(3, user.nombre());
      statement.setString(4, user.correo());
      statement.setString(5, user.password());
      statement.setString(6, user.telefono());
      statement.setString(7, user.ciudad());
      statement.setString(8, user.comuna());
      statement.setString(9, user.direccion());
      statement.setString(10, user.planSuscripcion());
      statement.setString(11, user.estadoCuenta());
      statement.setString(12, Instant.now().toString());
      statement.executeUpdate();
    }
  }

  private static void updateUser(Connection connection, String schema, String id, SeedUser user) throws SQLException {
    String sql = "UPDATE " + qualifiedTable(schema, "cp_usuario")
      + " SET rol = ?, nombre = ?, correo = ?, password_hash = ?, telefono = ?, ciudad = ?, comuna = ?, direccion = ?,"
      + " plan_suscripcion = ?, estado_cuenta = ? WHERE id = ?";

    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, user.rol());
      statement.setString(2, user.nombre());
      statement.setString(3, user.correo());
      statement.setString(4, user.password());
      statement.setString(5, user.telefono());
      statement.setString(6, user.ciudad());
      statement.setString(7, user.comuna());
      statement.setString(8, user.direccion());
      statement.setString(9, user.planSuscripcion());
      statement.setString(10, user.estadoCuenta());
      statement.setString(11, id);
      statement.executeUpdate();
    }
  }

  private static Map<String, String> loadEnvFile() throws IOException {
    for (Path candidate : List.of(
      Path.of(".env"),
      Path.of("../backend-java/.env"),
      Path.of("backend-java/.env")
    )) {
      if (Files.exists(candidate)) {
        return parseDotEnv(Files.readString(candidate));
      }
    }
    return Map.of();
  }

  private static Map<String, String> parseDotEnv(String content) {
    Map<String, String> output = new LinkedHashMap<>();
    for (String rawLine : content.split("\\R")) {
      String line = rawLine.trim();
      if (line.isEmpty() || line.startsWith("#")) {
        continue;
      }
      int separator = line.indexOf('=');
      if (separator < 0) {
        continue;
      }
      String key = line.substring(0, separator).trim();
      String value = stripWrappingQuotes(line.substring(separator + 1).trim());
      output.put(key, value);
    }
    return output;
  }

  private static String stripWrappingQuotes(String value) {
    if (value.length() >= 2) {
      boolean doubleQuoted = value.startsWith("\"") && value.endsWith("\"");
      boolean singleQuoted = value.startsWith("'") && value.endsWith("'");
      if (doubleQuoted || singleQuoted) {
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
    return null;
  }

  private static String normalize(String value) {
    return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
  }

  private static String qualifiedTable(String schema, String table) {
    return quoted(schema) + "." + quoted(table);
  }

  private static String quoted(String identifier) {
    return "\"" + identifier.replace("\"", "\"\"") + "\"";
  }

  private record SeedUser(
    String rol,
    String nombre,
    String correo,
    String password,
    String telefono,
    String ciudad,
    String comuna,
    String direccion,
    String planSuscripcion,
    String estadoCuenta
  ) {
  }
}
