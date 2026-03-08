package com.appconstruct.backendjava.service;

import com.appconstruct.backendjava.config.DatabaseUrlResolver;
import com.appconstruct.backendjava.entity.CP_Usuario;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class PostgresUsuarioPersistenceService {
  private static final Logger log = LoggerFactory.getLogger(PostgresUsuarioPersistenceService.class);

  @Value("${DATABASE_URL:}")
  private String rawDatabaseUrl;

  public CP_Usuario findByCorreo(String correo) {
    if (!isDatabaseConfigured() || isBlank(correo)) {
      return null;
    }

    try {
      DatabaseConnection database = openDatabaseConnection();
      try (Connection connection = database.connection()) {
        ensureUsuarioTable(connection, database.schema());
        return findByCorreo(connection, database.schema(), correo);
      }
    } catch (Exception ex) {
      throw new IllegalStateException("No se pudo consultar cp_usuario en PostgreSQL.", ex);
    }
  }

  public void ensureTableReady() {
    if (!isDatabaseConfigured()) {
      return;
    }

    try {
      DatabaseConnection database = openDatabaseConnection();
      try (Connection connection = database.connection()) {
        ensureUsuarioTable(connection, database.schema());
      }
    } catch (Exception ex) {
      throw new IllegalStateException("No se pudo preparar cp_usuario en PostgreSQL.", ex);
    }
  }

  public CP_Usuario upsert(CP_Usuario user) {
    if (user == null || !isDatabaseConfigured()) {
      return user;
    }
    if (isBlank(user.correo)) {
      throw new IllegalArgumentException("No se puede persistir cp_usuario sin correo.");
    }

    try {
      DatabaseConnection database = openDatabaseConnection();
      try (Connection connection = database.connection()) {
        ensureUsuarioTable(connection, database.schema());

        String persistedId = findExistingId(connection, database.schema(), user.id, user.correo);
        if (isBlank(persistedId)) {
          user.id = isBlank(user.id) ? UUID.randomUUID().toString() : user.id;
          insertUser(connection, database.schema(), user);
          log.info("PostgresUsuarioPersistenceService inserto cp_usuario. correo={}, userId={}", user.correo, user.id);
          return user;
        }

        user.id = persistedId;
        updateUser(connection, database.schema(), user);
        log.info("PostgresUsuarioPersistenceService actualizo cp_usuario. correo={}, userId={}", user.correo, user.id);
        return user;
      }
    } catch (Exception ex) {
      throw new IllegalStateException("No se pudo persistir cp_usuario en PostgreSQL.", ex);
    }
  }

  public void deleteById(String userId) {
    if (!isDatabaseConfigured() || isBlank(userId)) {
      return;
    }

    try {
      DatabaseConnection database = openDatabaseConnection();
      try (Connection connection = database.connection()) {
        ensureUsuarioTable(connection, database.schema());
        String sql = "DELETE FROM " + qualifiedTable(database.schema(), "cp_usuario") + " WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
          statement.setString(1, userId);
          statement.executeUpdate();
        }
      }
    } catch (Exception ex) {
      throw new IllegalStateException("No se pudo eliminar cp_usuario en PostgreSQL.", ex);
    }
  }

  private CP_Usuario findByCorreo(Connection connection, String schema, String correo) throws SQLException {
    String sql = "SELECT id, rol, nombre, correo, password_hash, telefono, telefono_secundario, ciudad, comuna, region, "
      + "direccion, nombre_comercial, rut, contacto_emergencia_nombre, contacto_emergencia_telefono, especialidad, "
      + "anos_experiencia, metodo_contacto_preferido, plan_suscripcion, estado_cuenta, creado_en "
      + "FROM " + qualifiedTable(schema, "cp_usuario") + " WHERE LOWER(correo) = LOWER(?) LIMIT 1";

    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, correo);
      try (ResultSet resultSet = statement.executeQuery()) {
        return resultSet.next() ? mapUser(resultSet) : null;
      }
    }
  }

  private String findExistingId(Connection connection, String schema, String userId, String correo) throws SQLException {
    if (!isBlank(userId)) {
      String sql = "SELECT id FROM " + qualifiedTable(schema, "cp_usuario") + " WHERE id = ? LIMIT 1";
      try (PreparedStatement statement = connection.prepareStatement(sql)) {
        statement.setString(1, userId);
        try (ResultSet resultSet = statement.executeQuery()) {
          if (resultSet.next()) {
            return resultSet.getString("id");
          }
        }
      }
    }

    if (isBlank(correo)) {
      return null;
    }

    String sql = "SELECT id FROM " + qualifiedTable(schema, "cp_usuario") + " WHERE LOWER(correo) = LOWER(?) LIMIT 1";
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, correo);
      try (ResultSet resultSet = statement.executeQuery()) {
        return resultSet.next() ? resultSet.getString("id") : null;
      }
    }
  }

  private void insertUser(Connection connection, String schema, CP_Usuario user) throws SQLException {
    String sql = "INSERT INTO " + qualifiedTable(schema, "cp_usuario") + " ("
      + "id, rol, nombre, correo, password_hash, telefono, telefono_secundario, ciudad, comuna, region, direccion, "
      + "nombre_comercial, rut, contacto_emergencia_nombre, contacto_emergencia_telefono, especialidad, "
      + "anos_experiencia, metodo_contacto_preferido, plan_suscripcion, estado_cuenta, creado_en"
      + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      bindUser(statement, user);
      statement.executeUpdate();
    }
  }

  private void updateUser(Connection connection, String schema, CP_Usuario user) throws SQLException {
    String sql = "UPDATE " + qualifiedTable(schema, "cp_usuario") + " SET "
      + "rol = ?, nombre = ?, correo = ?, password_hash = ?, telefono = ?, telefono_secundario = ?, ciudad = ?, "
      + "comuna = ?, region = ?, direccion = ?, nombre_comercial = ?, rut = ?, contacto_emergencia_nombre = ?, "
      + "contacto_emergencia_telefono = ?, especialidad = ?, anos_experiencia = ?, metodo_contacto_preferido = ?, "
      + "plan_suscripcion = ?, estado_cuenta = ?, creado_en = ? WHERE id = ?";

    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, user.rol);
      statement.setString(2, user.nombre);
      statement.setString(3, user.correo);
      statement.setString(4, user.passwordHash);
      statement.setString(5, user.telefono);
      statement.setString(6, user.telefonoSecundario);
      statement.setString(7, user.ciudad);
      statement.setString(8, user.comuna);
      statement.setString(9, user.region);
      statement.setString(10, user.direccion);
      statement.setString(11, user.nombreComercial);
      statement.setString(12, user.rut);
      statement.setString(13, user.contactoEmergenciaNombre);
      statement.setString(14, user.contactoEmergenciaTelefono);
      statement.setString(15, user.especialidad);
      if (user.anosExperiencia == null) {
        statement.setObject(16, null);
      } else {
        statement.setInt(16, user.anosExperiencia);
      }
      statement.setString(17, user.metodoContactoPreferido);
      statement.setString(18, user.planSuscripcion);
      statement.setString(19, user.estadoCuenta);
      statement.setString(20, user.creadoEn);
      statement.setString(21, user.id);
      statement.executeUpdate();
    }
  }

  private void bindUser(PreparedStatement statement, CP_Usuario user) throws SQLException {
    statement.setString(1, user.id);
    statement.setString(2, user.rol);
    statement.setString(3, user.nombre);
    statement.setString(4, user.correo);
    statement.setString(5, user.passwordHash);
    statement.setString(6, user.telefono);
    statement.setString(7, user.telefonoSecundario);
    statement.setString(8, user.ciudad);
    statement.setString(9, user.comuna);
    statement.setString(10, user.region);
    statement.setString(11, user.direccion);
    statement.setString(12, user.nombreComercial);
    statement.setString(13, user.rut);
    statement.setString(14, user.contactoEmergenciaNombre);
    statement.setString(15, user.contactoEmergenciaTelefono);
    statement.setString(16, user.especialidad);
    if (user.anosExperiencia == null) {
      statement.setObject(17, null);
    } else {
      statement.setInt(17, user.anosExperiencia);
    }
    statement.setString(18, user.metodoContactoPreferido);
    statement.setString(19, user.planSuscripcion);
    statement.setString(20, user.estadoCuenta);
    statement.setString(21, user.creadoEn);
  }

  private CP_Usuario mapUser(ResultSet resultSet) throws SQLException {
    CP_Usuario user = new CP_Usuario();
    user.id = resultSet.getString("id");
    user.rol = resultSet.getString("rol");
    user.nombre = resultSet.getString("nombre");
    user.correo = resultSet.getString("correo");
    user.passwordHash = resultSet.getString("password_hash");
    user.telefono = resultSet.getString("telefono");
    user.telefonoSecundario = resultSet.getString("telefono_secundario");
    user.ciudad = resultSet.getString("ciudad");
    user.comuna = resultSet.getString("comuna");
    user.region = resultSet.getString("region");
    user.direccion = resultSet.getString("direccion");
    user.nombreComercial = resultSet.getString("nombre_comercial");
    user.rut = resultSet.getString("rut");
    user.contactoEmergenciaNombre = resultSet.getString("contacto_emergencia_nombre");
    user.contactoEmergenciaTelefono = resultSet.getString("contacto_emergencia_telefono");
    user.especialidad = resultSet.getString("especialidad");
    user.anosExperiencia = resultSet.getObject("anos_experiencia") == null ? null : resultSet.getInt("anos_experiencia");
    user.metodoContactoPreferido = resultSet.getString("metodo_contacto_preferido");
    user.planSuscripcion = resultSet.getString("plan_suscripcion");
    user.estadoCuenta = resultSet.getString("estado_cuenta");
    user.creadoEn = resultSet.getString("creado_en");
    return user;
  }

  private void ensureUsuarioTable(Connection connection, String schema) throws SQLException {
    try (Statement statement = connection.createStatement()) {
      statement.execute("CREATE SCHEMA IF NOT EXISTS " + quoted(schema));
      statement.execute(
        "CREATE TABLE IF NOT EXISTS " + qualifiedTable(schema, "cp_usuario") + " ("
          + "\"id\" TEXT PRIMARY KEY,"
          + "\"rol\" TEXT,"
          + "\"nombre\" TEXT,"
          + "\"correo\" TEXT,"
          + "\"password_hash\" TEXT,"
          + "\"telefono\" TEXT,"
          + "\"telefono_secundario\" TEXT,"
          + "\"ciudad\" TEXT,"
          + "\"comuna\" TEXT,"
          + "\"region\" TEXT,"
          + "\"direccion\" TEXT,"
          + "\"nombre_comercial\" TEXT,"
          + "\"rut\" TEXT,"
          + "\"contacto_emergencia_nombre\" TEXT,"
          + "\"contacto_emergencia_telefono\" TEXT,"
          + "\"especialidad\" TEXT,"
          + "\"anos_experiencia\" INTEGER,"
          + "\"metodo_contacto_preferido\" TEXT,"
          + "\"plan_suscripcion\" TEXT,"
          + "\"estado_cuenta\" TEXT,"
          + "\"creado_en\" TEXT"
          + ")"
      );
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"rol\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"nombre\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"correo\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"password_hash\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"telefono\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"telefono_secundario\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"ciudad\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"comuna\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"region\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"direccion\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"nombre_comercial\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"rut\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"contacto_emergencia_nombre\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"contacto_emergencia_telefono\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"especialidad\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"anos_experiencia\" INTEGER");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"metodo_contacto_preferido\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"plan_suscripcion\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"estado_cuenta\" TEXT");
      statement.execute("ALTER TABLE " + qualifiedTable(schema, "cp_usuario") + " ADD COLUMN IF NOT EXISTS \"creado_en\" TEXT");
    }
  }

  private DatabaseConnection openDatabaseConnection() throws Exception {
    Class.forName("org.postgresql.Driver");
    DatabaseUrlResolver.ResolvedDatabaseUrl resolved = DatabaseUrlResolver.resolve(rawDatabaseUrl);
    Connection connection = DriverManager.getConnection(resolved.jdbcUrl(), resolved.username(), resolved.password());
    return new DatabaseConnection(connection, resolved.schema());
  }

  private boolean isDatabaseConfigured() {
    return rawDatabaseUrl != null && !rawDatabaseUrl.trim().isBlank();
  }

  private boolean isBlank(String value) {
    return value == null || value.trim().isBlank();
  }

  private String qualifiedTable(String schema, String table) {
    return quoted(schema) + "." + quoted(table);
  }

  private String quoted(String identifier) {
    return "\"" + identifier.replace("\"", "\"\"") + "\"";
  }

  private record DatabaseConnection(Connection connection, String schema) {
  }
}
