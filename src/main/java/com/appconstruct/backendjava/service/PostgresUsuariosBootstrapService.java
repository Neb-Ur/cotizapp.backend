package com.appconstruct.backendjava.service;

import com.appconstruct.backendjava.config.DatabaseUrlResolver;
import com.appconstruct.backendjava.entity.CP_Ferreteria;
import com.appconstruct.backendjava.entity.CP_Usuario;
import com.appconstruct.backendjava.repository.InMemoryRepository;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;

@Service
@Order(15)
public class PostgresUsuariosBootstrapService implements ApplicationRunner {
  private static final Logger log = LoggerFactory.getLogger(PostgresUsuariosBootstrapService.class);

  private final InMemoryRepository db;
  private final PostgresUsuarioPersistenceService usuarioPersistenceService;

  @Value("${DATABASE_URL:}")
  private String rawDatabaseUrl;

  public PostgresUsuariosBootstrapService(InMemoryRepository db,
                                          PostgresUsuarioPersistenceService usuarioPersistenceService) {
    this.db = db;
    this.usuarioPersistenceService = usuarioPersistenceService;
  }

  @Override
  public void run(ApplicationArguments args) throws Exception {
    if (!isDatabaseConfigured()) {
      return;
    }

    DatabaseRows rows = loadRowsFromDatabase();
    if (rows.usuarios.isEmpty() && rows.ferreterias.isEmpty()) {
      log.info("PostgresUsuariosBootstrapService no encontro usuarios ni ferreterias en PostgreSQL. Se mantiene seed en memoria.");
      return;
    }

    for (CP_Usuario user : rows.usuarios) {
      db.usuarios.removeIf(item -> Objects.equals(item.id, user.id) || sameEmail(item.correo, user.correo));
      db.usuarios.add(user);
    }

    for (CP_Ferreteria ferreteria : rows.ferreterias) {
      db.ferreterias.removeIf(item -> Objects.equals(item.id, ferreteria.id) || Objects.equals(item.usuarioDuenoId, ferreteria.usuarioDuenoId));
      db.ferreterias.add(ferreteria);
    }

    log.info("PostgresUsuariosBootstrapService cargo usuarios desde PostgreSQL. usuarios={}, ferreterias={}",
      rows.usuarios.size(),
      rows.ferreterias.size());
  }

  private DatabaseRows loadRowsFromDatabase() throws Exception {
    try (Connection connection = openConnection()) {
      DatabaseRows rows = new DatabaseRows();
      rows.usuarios = queryUsuarios(connection);
      rows.ferreterias = queryFerreterias(connection);
      return rows;
    }
  }

  private List<CP_Usuario> queryUsuarios(Connection connection) throws Exception {
    String sql = "SELECT id, rol, nombre, correo, password_hash, telefono, telefono_secundario, ciudad, comuna, region, "
      + "direccion, nombre_comercial, rut, contacto_emergencia_nombre, contacto_emergencia_telefono, especialidad, "
      + "anos_experiencia, metodo_contacto_preferido, plan_suscripcion, estado_cuenta, creado_en "
      + "FROM cp_usuario ORDER BY creado_en NULLS LAST, correo";
    try (PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet resultSet = statement.executeQuery()) {
      List<CP_Usuario> rows = new ArrayList<>();
      while (resultSet.next()) {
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
        rows.add(user);
      }
      return rows;
    }
  }

  private List<CP_Ferreteria> queryFerreterias(Connection connection) throws Exception {
    String sql = "SELECT id, usuario_dueno_id, nombre_comercial, rut, estado, creado_en FROM cp_ferreteria ORDER BY creado_en NULLS LAST, nombre_comercial";
    try (PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet resultSet = statement.executeQuery()) {
      List<CP_Ferreteria> rows = new ArrayList<>();
      while (resultSet.next()) {
        CP_Ferreteria ferreteria = new CP_Ferreteria();
        ferreteria.id = resultSet.getString("id");
        ferreteria.usuarioDuenoId = resultSet.getString("usuario_dueno_id");
        ferreteria.nombreComercial = resultSet.getString("nombre_comercial");
        ferreteria.rut = resultSet.getString("rut");
        ferreteria.estado = resultSet.getString("estado");
        ferreteria.creadoEn = resultSet.getString("creado_en");
        rows.add(ferreteria);
      }
      return rows;
    }
  }

  private Connection openConnection() throws Exception {
    Class.forName("org.postgresql.Driver");
    DatabaseUrlResolver.ResolvedDatabaseUrl resolved = DatabaseUrlResolver.resolve(rawDatabaseUrl);
    usuarioPersistenceService.ensureTableReady();
    return DriverManager.getConnection(resolved.jdbcUrl(), resolved.username(), resolved.password());
  }

  private boolean sameEmail(String left, String right) {
    if (left == null || right == null) {
      return false;
    }
    return left.equalsIgnoreCase(right);
  }

  private boolean isDatabaseConfigured() {
    return rawDatabaseUrl != null && !rawDatabaseUrl.trim().isBlank();
  }

  private static class DatabaseRows {
    private List<CP_Usuario> usuarios = List.of();
    private List<CP_Ferreteria> ferreterias = List.of();
  }
}
