package com.appconstruct.backendjava.service;

import com.appconstruct.backendjava.config.DatabaseUrlResolver;
import com.appconstruct.backendjava.entity.CP_AtributoProductoMaestro;
import com.appconstruct.backendjava.entity.CP_Categoria;
import com.appconstruct.backendjava.entity.CP_DefinicionAtributoFamilia;
import com.appconstruct.backendjava.entity.CP_Familia;
import com.appconstruct.backendjava.entity.CP_ProductoMaestro;
import com.appconstruct.backendjava.entity.CP_Subcategoria;
import com.appconstruct.backendjava.repository.InMemoryRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;

@Service
@Order(20)
public class PostgresCatalogBootstrapService implements ApplicationRunner {
  private static final Logger log = LoggerFactory.getLogger(PostgresCatalogBootstrapService.class);
  private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() {};

  private final InMemoryRepository db;
  private final ObjectMapper objectMapper = new ObjectMapper();

  @Value("${DATABASE_URL:}")
  private String rawDatabaseUrl;

  public PostgresCatalogBootstrapService(InMemoryRepository db) {
    this.db = db;
  }

  @Override
  public void run(ApplicationArguments args) throws Exception {
    if (!isDatabaseConfigured()) {
      return;
    }

    DatabaseRows rows = loadRowsFromDatabase();
    if (!rows.hasAnyData()) {
      log.info("PostgresCatalogBootstrapService no encontro taxonomia ni productos maestro en PostgreSQL. Se mantiene seed en memoria.");
      return;
    }

    db.categorias.clear();
    db.categorias.addAll(rows.categorias);
    db.subcategorias.clear();
    db.subcategorias.addAll(rows.subcategorias);
    db.familias.clear();
    db.familias.addAll(rows.familias);
    db.definicionesAtributoFamilia.clear();
    db.definicionesAtributoFamilia.addAll(rows.definiciones);
    db.productosMaestro.clear();
    db.productosMaestro.addAll(rows.productos);
    db.atributosProductoMaestro.clear();
    db.atributosProductoMaestro.addAll(rows.atributos);

    log.info(
      "PostgresCatalogBootstrapService cargo catalogo desde PostgreSQL. categorias={}, subcategorias={}, familias={}, definiciones={}, productos={}, atributos={}",
      db.categorias.size(),
      db.subcategorias.size(),
      db.familias.size(),
      db.definicionesAtributoFamilia.size(),
      db.productosMaestro.size(),
      db.atributosProductoMaestro.size()
    );
  }

  private DatabaseRows loadRowsFromDatabase() throws Exception {
    try (Connection connection = openConnection()) {
      DatabaseRows rows = new DatabaseRows();
      rows.categorias = queryCategorias(connection);
      rows.subcategorias = querySubcategorias(connection);
      rows.familias = queryFamilias(connection);
      rows.definiciones = queryDefiniciones(connection);
      rows.productos = queryProductos(connection);
      rows.atributos = queryAtributos(connection);
      return rows;
    }
  }

  private List<CP_Categoria> queryCategorias(Connection connection) throws Exception {
    String sql = "SELECT id, nombre FROM cp_categoria ORDER BY nombre";
    try (PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet resultSet = statement.executeQuery()) {
      List<CP_Categoria> rows = new ArrayList<>();
      while (resultSet.next()) {
        CP_Categoria item = new CP_Categoria();
        item.id = resultSet.getString("id");
        item.nombre = resultSet.getString("nombre");
        rows.add(item);
      }
      return rows;
    }
  }

  private List<CP_Subcategoria> querySubcategorias(Connection connection) throws Exception {
    String sql = "SELECT id, categoria_id, nombre FROM cp_subcategoria ORDER BY nombre";
    try (PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet resultSet = statement.executeQuery()) {
      List<CP_Subcategoria> rows = new ArrayList<>();
      while (resultSet.next()) {
        CP_Subcategoria item = new CP_Subcategoria();
        item.id = resultSet.getString("id");
        item.categoriaId = resultSet.getString("categoria_id");
        item.nombre = resultSet.getString("nombre");
        rows.add(item);
      }
      return rows;
    }
  }

  private List<CP_Familia> queryFamilias(Connection connection) throws Exception {
    String sql = "SELECT id, subcategoria_id, nombre FROM cp_familia ORDER BY nombre";
    try (PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet resultSet = statement.executeQuery()) {
      List<CP_Familia> rows = new ArrayList<>();
      while (resultSet.next()) {
        CP_Familia item = new CP_Familia();
        item.id = resultSet.getString("id");
        item.subcategoriaId = resultSet.getString("subcategoria_id");
        item.nombre = resultSet.getString("nombre");
        rows.add(item);
      }
      return rows;
    }
  }

  private List<CP_DefinicionAtributoFamilia> queryDefiniciones(Connection connection) throws Exception {
    String sql = "SELECT id, familia_id, codigo, etiqueta, tipo_dato, es_filtrable, es_obligatorio, opciones_json, orden "
      + "FROM cp_definicion_atributo_familia ORDER BY familia_id, orden, etiqueta";
    try (PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet resultSet = statement.executeQuery()) {
      List<CP_DefinicionAtributoFamilia> rows = new ArrayList<>();
      while (resultSet.next()) {
        CP_DefinicionAtributoFamilia item = new CP_DefinicionAtributoFamilia();
        item.id = resultSet.getString("id");
        item.familiaId = resultSet.getString("familia_id");
        item.codigo = resultSet.getString("codigo");
        item.etiqueta = resultSet.getString("etiqueta");
        item.tipoDato = resultSet.getString("tipo_dato");
        item.esFiltrable = resultSet.getBoolean("es_filtrable");
        item.esObligatorio = resultSet.getBoolean("es_obligatorio");
        item.opcionesJson = parseJsonArray(resultSet.getString("opciones_json"));
        item.orden = resultSet.getInt("orden");
        rows.add(item);
      }
      return rows;
    }
  }

  private List<CP_ProductoMaestro> queryProductos(Connection connection) throws Exception {
    String sql = "SELECT id, categoria_id, subcategoria_id, familia_id, nombre, marca, descripcion_corta, descripcion_larga, "
      + "imagen_principal_url, galeria_json, estado, creado_en FROM cp_producto_maestro ORDER BY nombre";
    try (PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet resultSet = statement.executeQuery()) {
      List<CP_ProductoMaestro> rows = new ArrayList<>();
      while (resultSet.next()) {
        CP_ProductoMaestro item = new CP_ProductoMaestro();
        item.id = resultSet.getString("id");
        item.categoriaId = resultSet.getString("categoria_id");
        item.subcategoriaId = resultSet.getString("subcategoria_id");
        item.familiaId = resultSet.getString("familia_id");
        item.nombre = resultSet.getString("nombre");
        item.marca = resultSet.getString("marca");
        item.descripcionCorta = resultSet.getString("descripcion_corta");
        item.descripcionLarga = resultSet.getString("descripcion_larga");
        item.imagenPrincipalUrl = resultSet.getString("imagen_principal_url");
        item.galeriaJson = parseJsonArray(resultSet.getString("galeria_json"));
        item.estado = resultSet.getString("estado");
        item.creadoEn = resultSet.getString("creado_en");
        rows.add(item);
      }
      return rows;
    }
  }

  private List<CP_AtributoProductoMaestro> queryAtributos(Connection connection) throws Exception {
    String sql = "SELECT id, producto_maestro_id, definicion_atributo_id, valor_texto, valor_numero, valor_booleano, valor_opcion "
      + "FROM cp_atributo_producto_maestro ORDER BY producto_maestro_id";
    try (PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet resultSet = statement.executeQuery()) {
      List<CP_AtributoProductoMaestro> rows = new ArrayList<>();
      while (resultSet.next()) {
        CP_AtributoProductoMaestro item = new CP_AtributoProductoMaestro();
        item.id = resultSet.getString("id");
        item.productoMaestroId = resultSet.getString("producto_maestro_id");
        item.definicionAtributoId = resultSet.getString("definicion_atributo_id");
        item.valorTexto = resultSet.getString("valor_texto");
        item.valorNumero = resultSet.getObject("valor_numero") == null ? null : resultSet.getDouble("valor_numero");
        item.valorBooleano = resultSet.getObject("valor_booleano") == null ? null : resultSet.getBoolean("valor_booleano");
        item.valorOpcion = resultSet.getString("valor_opcion");
        rows.add(item);
      }
      return rows;
    }
  }

  private List<String> parseJsonArray(String rawJson) {
    if (rawJson == null || rawJson.isBlank()) {
      return new ArrayList<>();
    }
    try {
      return objectMapper.readValue(rawJson, STRING_LIST);
    } catch (Exception ex) {
      log.warn("PostgresCatalogBootstrapService no pudo parsear jsonb de arreglo. Se devuelve vacio.");
      return new ArrayList<>();
    }
  }

  private Connection openConnection() throws Exception {
    Class.forName("org.postgresql.Driver");
    DatabaseUrlResolver.ResolvedDatabaseUrl resolved = DatabaseUrlResolver.resolve(rawDatabaseUrl);
    return DriverManager.getConnection(resolved.jdbcUrl(), resolved.username(), resolved.password());
  }

  private boolean isDatabaseConfigured() {
    return rawDatabaseUrl != null && !rawDatabaseUrl.trim().isBlank();
  }

  private static class DatabaseRows {
    private List<CP_Categoria> categorias = List.of();
    private List<CP_Subcategoria> subcategorias = List.of();
    private List<CP_Familia> familias = List.of();
    private List<CP_DefinicionAtributoFamilia> definiciones = List.of();
    private List<CP_ProductoMaestro> productos = List.of();
    private List<CP_AtributoProductoMaestro> atributos = List.of();

    private boolean hasAnyData() {
      return !categorias.isEmpty()
        || !subcategorias.isEmpty()
        || !familias.isEmpty()
        || !definiciones.isEmpty()
        || !productos.isEmpty()
        || !atributos.isEmpty();
    }
  }
}
