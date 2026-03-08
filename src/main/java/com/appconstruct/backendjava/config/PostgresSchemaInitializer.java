package com.appconstruct.backendjava.config;

import com.appconstruct.backendjava.entity.CP_AtributoProductoMaestro;
import com.appconstruct.backendjava.entity.CP_Categoria;
import com.appconstruct.backendjava.entity.CP_Ciudad;
import com.appconstruct.backendjava.entity.CP_Cotizacion;
import com.appconstruct.backendjava.entity.CP_Comuna;
import com.appconstruct.backendjava.entity.CP_DefinicionAtributoFamilia;
import com.appconstruct.backendjava.entity.CP_Familia;
import com.appconstruct.backendjava.entity.CP_Ferreteria;
import com.appconstruct.backendjava.entity.CP_ItemCotizacion;
import com.appconstruct.backendjava.entity.CP_ProductoFerreteria;
import com.appconstruct.backendjava.entity.CP_ProductoMaestro;
import com.appconstruct.backendjava.entity.CP_Proyecto;
import com.appconstruct.backendjava.entity.CP_ProyectoItem;
import com.appconstruct.backendjava.entity.CP_Region;
import com.appconstruct.backendjava.entity.CP_SolicitudCreacionProducto;
import com.appconstruct.backendjava.entity.CP_Subcategoria;
import com.appconstruct.backendjava.entity.CP_Usuario;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(10)
public class PostgresSchemaInitializer implements ApplicationRunner {
  private static final Logger log = LoggerFactory.getLogger(PostgresSchemaInitializer.class);

  private static final List<Class<?>> ENTITY_CLASSES = List.of(
    CP_Usuario.class,
    CP_Ferreteria.class,
    CP_Region.class,
    CP_Ciudad.class,
    CP_Comuna.class,
    CP_Categoria.class,
    CP_Subcategoria.class,
    CP_Familia.class,
    CP_DefinicionAtributoFamilia.class,
    CP_ProductoMaestro.class,
    CP_AtributoProductoMaestro.class,
    CP_ProductoFerreteria.class,
    CP_SolicitudCreacionProducto.class,
    CP_Proyecto.class,
    CP_ProyectoItem.class,
    CP_Cotizacion.class,
    CP_ItemCotizacion.class
  );

  private static final List<String> REMOVED_ENTITY_SIMPLE_NAMES = List.of(
    "CP_AtributoVarianteMaestra",
    "CP_VarianteProductoFerreteria",
    "CP_VarianteProductoMaestro",
    "CP_LoteImportacionCatalogo",
    "CP_FilaImportacionCatalogo",
    "CP_SolicitudValidacionCatalogo",
    "CP_UsuarioPersistido",
    "CP_SesionAuth"
  );

  @Value("${DATABASE_URL:}")
  private String rawDatabaseUrl;

  @Override
  public void run(ApplicationArguments args) throws Exception {
    if (rawDatabaseUrl == null || rawDatabaseUrl.trim().isBlank()) {
      log.info("DATABASE_URL no definida. Se omite inicializacion de PostgreSQL.");
      return;
    }

    Class.forName("org.postgresql.Driver");
    DatabaseUrlResolver.ResolvedDatabaseUrl resolved = DatabaseUrlResolver.resolve(rawDatabaseUrl);

    try (Connection connection = DriverManager.getConnection(
      resolved.jdbcUrl(),
      resolved.username(),
      resolved.password()
    )) {
      ensureSchema(connection, resolved.schema());
      dropRemovedTablesIfPresent(connection, resolved.schema());
      for (Class<?> entityClass : ENTITY_CLASSES) {
        createTableIfMissing(connection, resolved.schema(), entityClass);
      }
      log.info("Inicializacion PostgreSQL completada. Tablas verificadas: {}", ENTITY_CLASSES.size());
    }
  }

  private void dropRemovedTablesIfPresent(Connection connection, String schema) throws SQLException {
    Set<String> tableNames = new LinkedHashSet<>();
    for (String entityName : REMOVED_ENTITY_SIMPLE_NAMES) {
      tableNames.add(toSnakeCase(entityName));
      tableNames.add(toLegacySnakeCase(entityName));
    }
    for (String tableName : tableNames) {
      if (!tableExists(connection, schema, tableName)) {
        continue;
      }
      String sql = "DROP TABLE IF EXISTS " + qualifiedTable(schema, tableName) + " CASCADE";
      try (Statement statement = connection.createStatement()) {
        statement.execute(sql);
        log.info("Tabla obsoleta eliminada: {}", tableName);
      }
    }
  }

  private void ensureSchema(Connection connection, String schema) throws SQLException {
    try (Statement statement = connection.createStatement()) {
      statement.execute("CREATE SCHEMA IF NOT EXISTS " + quotedIdentifier(schema));
    }
  }

  private void createTableIfMissing(Connection connection, String schema, Class<?> entityClass) throws SQLException {
    String tableName = toSnakeCase(entityClass.getSimpleName());
    String legacyTableName = toLegacySnakeCase(entityClass.getSimpleName());
    renameLegacyTableIfPresent(connection, schema, legacyTableName, tableName);

    List<Field> fields = Arrays.stream(entityClass.getFields())
      .filter(field -> Modifier.isPublic(field.getModifiers()) && !Modifier.isStatic(field.getModifiers()))
      .sorted(fieldComparator())
      .toList();

    if (fields.isEmpty()) {
      return;
    }

    String primaryField = resolvePrimaryField(fields);
    List<String> columns = new ArrayList<>();
    for (Field field : fields) {
      columns.add(buildColumnDefinition(field, primaryField));
    }

    String sql = "CREATE TABLE IF NOT EXISTS " + qualifiedTable(schema, tableName)
      + " (\n  " + String.join(",\n  ", columns) + "\n)";

    try (Statement statement = connection.createStatement()) {
      statement.execute(sql);
    }
  }

  private void renameLegacyTableIfPresent(Connection connection, String schema, String legacyTableName, String tableName)
    throws SQLException {
    if (legacyTableName.equals(tableName)) {
      return;
    }
    if (!tableExists(connection, schema, legacyTableName)) {
      return;
    }
    if (tableExists(connection, schema, tableName)) {
      log.warn("Se omite renombre de tabla legacy {} -> {} porque la tabla destino ya existe.", legacyTableName, tableName);
      return;
    }

    String sql = "ALTER TABLE " + qualifiedTable(schema, legacyTableName) + " RENAME TO " + quotedIdentifier(tableName);
    try (Statement statement = connection.createStatement()) {
      statement.execute(sql);
      log.info("Tabla legacy renombrada: {} -> {}", legacyTableName, tableName);
    }
  }

  private boolean tableExists(Connection connection, String schema, String tableName) throws SQLException {
    String sql = "SELECT 1 FROM information_schema.tables WHERE table_schema = ? AND table_name = ? LIMIT 1";
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, schema);
      statement.setString(2, tableName);
      try (ResultSet resultSet = statement.executeQuery()) {
        return resultSet.next();
      }
    }
  }

  private Comparator<Field> fieldComparator() {
    return Comparator
      .comparingInt((Field field) -> {
        if ("id".equals(field.getName())) {
          return 0;
        }
        if ("token".equals(field.getName())) {
          return 1;
        }
        return 2;
      })
      .thenComparing(Field::getName);
  }

  private String buildColumnDefinition(Field field, String primaryField) {
    String columnName = toSnakeCase(field.getName());
    String sqlType = sqlTypeForField(field);
    StringBuilder output = new StringBuilder();
    output.append(quotedIdentifier(columnName)).append(" ").append(sqlType);

    if (field.getName().equals(primaryField)) {
      output.append(" PRIMARY KEY");
    }

    if (List.class.isAssignableFrom(field.getType())) {
      output.append(" NOT NULL DEFAULT '[]'::jsonb");
    }

    return output.toString();
  }

  private String resolvePrimaryField(List<Field> fields) {
    boolean hasId = fields.stream().anyMatch(field -> "id".equals(field.getName()));
    if (hasId) {
      return "id";
    }
    boolean hasToken = fields.stream().anyMatch(field -> "token".equals(field.getName()));
    if (hasToken) {
      return "token";
    }
    return "";
  }

  private String sqlTypeForField(Field field) {
    Class<?> type = field.getType();
    if (String.class.equals(type)) {
      return "TEXT";
    }
    if (Integer.class.equals(type) || int.class.equals(type)) {
      return "INTEGER";
    }
    if (Long.class.equals(type) || long.class.equals(type)) {
      return "BIGINT";
    }
    if (Double.class.equals(type) || double.class.equals(type)) {
      return "DOUBLE PRECISION";
    }
    if (Boolean.class.equals(type) || boolean.class.equals(type)) {
      return "BOOLEAN";
    }
    if (List.class.isAssignableFrom(type)) {
      return "JSONB";
    }
    return "TEXT";
  }

  private String qualifiedTable(String schema, String table) {
    return quotedIdentifier(schema) + "." + quotedIdentifier(table);
  }

  private String quotedIdentifier(String identifier) {
    return "\"" + identifier.replace("\"", "\"\"") + "\"";
  }

  private String toSnakeCase(String input) {
    StringBuilder output = new StringBuilder();
    for (int i = 0; i < input.length(); i++) {
      char current = input.charAt(i);
      if (Character.isUpperCase(current)
        && i > 0
        && (Character.isLowerCase(input.charAt(i - 1)) || Character.isDigit(input.charAt(i - 1)))) {
        output.append('_');
      }
      output.append(Character.toLowerCase(current));
    }
    return output.toString();
  }

  private String toLegacySnakeCase(String input) {
    StringBuilder output = new StringBuilder();
    for (int i = 0; i < input.length(); i++) {
      char current = input.charAt(i);
      if (Character.isUpperCase(current) && i > 0 && input.charAt(i - 1) != '_') {
        output.append('_');
      }
      output.append(Character.toLowerCase(current));
    }
    return output.toString();
  }
}
