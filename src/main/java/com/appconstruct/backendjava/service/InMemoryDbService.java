package com.appconstruct.backendjava.service;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.appconstruct.backendjava.entity.CP_AtributoProductoMaestro;
import com.appconstruct.backendjava.entity.CP_Categoria;
import com.appconstruct.backendjava.entity.CP_Cotizacion;
import com.appconstruct.backendjava.entity.CP_DefinicionAtributoFamilia;
import com.appconstruct.backendjava.entity.CP_Familia;
import com.appconstruct.backendjava.entity.CP_Ferreteria;
import com.appconstruct.backendjava.entity.CP_ItemCotizacion;
import com.appconstruct.backendjava.entity.CP_ProductoFerreteria;
import com.appconstruct.backendjava.entity.CP_ProductoMaestro;
import com.appconstruct.backendjava.entity.CP_Proyecto;
import com.appconstruct.backendjava.entity.CP_ProyectoItem;
import com.appconstruct.backendjava.entity.CP_SolicitudCreacionProducto;
import com.appconstruct.backendjava.entity.CP_Subcategoria;
import com.appconstruct.backendjava.entity.CP_Usuario;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class InMemoryDbService {
  private static final Logger log = LoggerFactory.getLogger(InMemoryDbService.class);
  private static final List<Path> BOOTSTRAP_USERS_PATH_CANDIDATES = List.of(
    Path.of("data", "bootstrap-users.json"),
    Path.of("..", "backend-java", "data", "bootstrap-users.json")
  );
  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper()
    .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
  public final List<CP_Usuario> usuarios = new ArrayList<>();
  public final List<CP_Ferreteria> ferreterias = new ArrayList<>();
  public final List<CP_Categoria> categorias = new ArrayList<>();
  public final List<CP_Subcategoria> subcategorias = new ArrayList<>();
  public final List<CP_Familia> familias = new ArrayList<>();
  public final List<CP_DefinicionAtributoFamilia> definicionesAtributoFamilia = new ArrayList<>();
  public final List<CP_ProductoMaestro> productosMaestro = new ArrayList<>();
  public final List<CP_AtributoProductoMaestro> atributosProductoMaestro = new ArrayList<>();
  public final List<CP_ProductoFerreteria> productosFerreteria = new ArrayList<>();
  public final List<CP_SolicitudCreacionProducto> solicitudesCreacionProducto = new ArrayList<>();
  public final List<CP_Proyecto> proyectos = new ArrayList<>();
  public final List<CP_ProyectoItem> proyectoItems = new ArrayList<>();
  public final List<CP_Cotizacion> cotizaciones = new ArrayList<>();
  public final List<CP_ItemCotizacion> itemsCotizacion = new ArrayList<>();
  public final List<SessionState> sesiones = new ArrayList<>();

  public InMemoryDbService() {
    log.info("InMemoryDbService inicializando seed en memoria.");
    seed();
    loadBootstrapUsers();
    log.info("InMemoryDbService seed completado. usuarios={}, ferreterias={}, categorias={}, productosMaestro={}, productosFerreteria={}",
      usuarios.size(),
      ferreterias.size(),
      categorias.size(),
      productosMaestro.size(),
      productosFerreteria.size());
  }

  public String nowIso() {
    return Instant.now().toString();
  }

  public String uuid() {
    return UUID.randomUUID().toString();
  }

  public SessionState createSession(String usuarioId) {
    log.debug("InMemoryDbService.createSession invocado. usuarioId={}", usuarioId);
    SessionState sesion = new SessionState();
    sesion.token = "mock-" + uuid();
    sesion.usuarioId = usuarioId;
    sesion.creadaEn = nowIso();
    sesiones.add(sesion);
    return sesion;
  }

  public SessionState getSession(String token) {
    log.debug("InMemoryDbService.getSession invocado.");
    for (SessionState item : sesiones) {
      if (item.token.equals(token)) {
        return item;
      }
    }
    return null;
  }

  public void revokeSession(String token) {
    log.debug("InMemoryDbService.revokeSession invocado.");
    sesiones.removeIf(item -> item.token.equals(token));
  }

  public Map<String, Object> toPublicUser(CP_Usuario usuario) {
    Map<String, Object> map = new LinkedHashMap<>();
    map.put("id", usuario.id);
    map.put("rol", usuario.rol);
    map.put("nombre", usuario.nombre);
    map.put("correo", usuario.correo);
    map.put("telefono", usuario.telefono);
    map.put("telefonoSecundario", usuario.telefonoSecundario);
    map.put("ciudad", usuario.ciudad);
    map.put("comuna", usuario.comuna);
    map.put("region", usuario.region);
    map.put("direccion", usuario.direccion);
    map.put("nombreComercial", usuario.nombreComercial);
    map.put("rut", usuario.rut);
    map.put("contactoEmergenciaNombre", usuario.contactoEmergenciaNombre);
    map.put("contactoEmergenciaTelefono", usuario.contactoEmergenciaTelefono);
    map.put("especialidad", usuario.especialidad);
    map.put("anosExperiencia", usuario.anosExperiencia);
    map.put("metodoContactoPreferido", usuario.metodoContactoPreferido);
    map.put("planSuscripcion", usuario.planSuscripcion);
    map.put("estadoCuenta", usuario.estadoCuenta);
    map.put("creadoEn", usuario.creadoEn);
    return map;
  }

  private void seed() {
    String adminId = uuid();
    String maestroId = uuid();
    String userFerreteriaId = uuid();
    String ferreteriaId = uuid();

    usuarios.add(usuario(adminId, "admin", "Admin Demo", "admin@demo.cl", "123456", "+56911111111", "Santiago", "Santiago", "Av. Admin 1", "premium", "activo"));
    usuarios.add(usuario(maestroId, "maestro", "Maestro Demo", "maestro@demo.cl", "123456", "+56922222222", "Santiago", "Maipu", "Pasaje Obra 22", "pro", "activo"));
    usuarios.add(usuario(userFerreteriaId, "ferreteria", "Ferreteria Demo", "ferreteria@demo.cl", "123456", "+56933333333", "Santiago", "Pudahuel", "Av. Ferre 123", "pro", "activo"));

    CP_Ferreteria ferreteria = new CP_Ferreteria();
    ferreteria.id = ferreteriaId;
    ferreteria.usuarioDuenoId = userFerreteriaId;
    ferreteria.nombreComercial = "Ferreteria Demo";
    ferreteria.rut = "76.123.456-7";
    ferreteria.estado = "activo";
    ferreteria.creadoEn = nowIso();
    ferreterias.add(ferreteria);

    String catConstruccion = uuid();
    String catTerminaciones = uuid();
    categorias.add(categoria(catConstruccion, "Construccion"));
    categorias.add(categoria(catTerminaciones, "Terminaciones"));

    String subCortinas = uuid();
    String subFijaciones = uuid();
    String subSanitarios = uuid();
    subcategorias.add(subcategoria(subCortinas, catTerminaciones, "Cortinas"));
    subcategorias.add(subcategoria(subFijaciones, catConstruccion, "Fijaciones"));
    subcategorias.add(subcategoria(subSanitarios, catTerminaciones, "Sanitarios"));

    String famCortinas = uuid();
    String famTornillos = uuid();
    String famTazasBano = uuid();
    familias.add(familia(famCortinas, subCortinas, "Cortinas Blackout"));
    familias.add(familia(famTornillos, subFijaciones, "Tornillos Zincados"));
    familias.add(familia(famTazasBano, subSanitarios, "Tazas de bano"));

    String defColor = uuid();
    String defAncho = uuid();
    String defLargo = uuid();
    String defDiametro = uuid();
    String defTipoDescarga = uuid();

    definicionesAtributoFamilia.add(definicion(defColor, famCortinas, "color", "Color", "seleccion", true, true, List.of("Blanco", "Beige", "Gris"), 1));
    definicionesAtributoFamilia.add(definicion(defAncho, famCortinas, "ancho_cm", "Ancho (cm)", "numero", true, true, List.of(), 2));
    definicionesAtributoFamilia.add(definicion(defLargo, famCortinas, "largo_cm", "Largo (cm)", "numero", true, true, List.of(), 3));
    definicionesAtributoFamilia.add(definicion(defDiametro, famTornillos, "diametro_mm", "Diametro (mm)", "numero", true, true, List.of(), 1));
    definicionesAtributoFamilia.add(definicion(defTipoDescarga, famTazasBano, "tipo_descarga", "Tipo de descarga", "seleccion", true, true, List.of("Dual", "Simple"), 1));

    String prodCortina = uuid();
    String prodTornillo = uuid();
    String prodTaza = uuid();

    productosMaestro.add(productoMaestro(prodCortina, catTerminaciones, subCortinas, famCortinas, "Cortina Blackout Premium", "DecoHome", "Cortina blackout para dormitorio", "Bloquea luz y mejora aislacion termica.", "https://example.com/cortina.jpg"));
    productosMaestro.add(productoMaestro(prodTornillo, catConstruccion, subFijaciones, famTornillos, "Tornillo Zincado Rosca Madera", "FixPro", "Uso general en madera", "Alta resistencia a la corrosion.", "https://example.com/tornillo.jpg"));
    productosMaestro.add(productoMaestro(prodTaza, catTerminaciones, subSanitarios, famTazasBano, "Taza de Bano Dual Flush", "Hydra", "Taza de bano con doble descarga", "Incluye sistema ahorrador de agua.", "https://example.com/taza.jpg"));

    atributosProductoMaestro.add(atributoProducto(prodCortina, defColor, null, null, null, "Blanco"));
    atributosProductoMaestro.add(atributoProducto(prodCortina, defAncho, null, 140.0, null, null));
    atributosProductoMaestro.add(atributoProducto(prodCortina, defLargo, null, 220.0, null, null));
    atributosProductoMaestro.add(atributoProducto(prodTornillo, defDiametro, null, 4.0, null, null));
    atributosProductoMaestro.add(atributoProducto(prodTaza, defTipoDescarga, null, null, null, "Dual"));

    productosFerreteria.add(productoFerreteria(ferreteriaId, prodCortina, "FER-COR-001", "7801234567001", 34990, 12, true, true));
    productosFerreteria.add(productoFerreteria(ferreteriaId, prodTornillo, "FER-TOR-001", "7809876543001", 120, 320, true, true));

    CP_SolicitudCreacionProducto solicitud = new CP_SolicitudCreacionProducto();
    solicitud.id = uuid();
    solicitud.ferreteriaId = ferreteriaId;
    solicitud.usuarioSolicitanteId = userFerreteriaId;
    solicitud.usuarioAdminId = null;
    solicitud.nombreProducto = "Canaleta PVC 2m";
    solicitud.codigoBarras = "7801112223334";
    solicitud.cantidadReferencia = 10;
    solicitud.precioReferencia = 4500;
    solicitud.estado = "pendiente";
    solicitud.productoMaestroSugeridoId = null;
    solicitud.notasAdmin = "";
    solicitud.fechaCreacion = nowIso();
    solicitud.fechaResolucion = null;
    solicitudesCreacionProducto.add(solicitud);
  }

  private void loadBootstrapUsers() {
    Path bootstrapUsersPath = resolveBootstrapUsersPath();
    if (bootstrapUsersPath == null) {
      log.info("InMemoryDbService no encontro bootstrap de usuarios. user.dir={}", Paths.get("").toAbsolutePath());
      return;
    }

    try {
      BootstrapUsersFile file = OBJECT_MAPPER.readValue(Files.readString(bootstrapUsersPath), BootstrapUsersFile.class);
      if (file == null || file.users == null || file.users.isEmpty()) {
        log.info("InMemoryDbService bootstrap sin usuarios en {}.", bootstrapUsersPath);
        return;
      }

      int loaded = 0;
      for (BootstrapUser item : file.users) {
        if (!upsertBootstrapUser(item)) {
          continue;
        }
        loaded++;
      }
      log.info("InMemoryDbService bootstrap de usuarios aplicado. archivo={}, usuariosProcesados={}", bootstrapUsersPath, loaded);
    } catch (IOException ex) {
      log.error("InMemoryDbService no pudo cargar bootstrap de usuarios desde {}.", bootstrapUsersPath, ex);
    }
  }

  private Path resolveBootstrapUsersPath() {
    for (Path candidate : BOOTSTRAP_USERS_PATH_CANDIDATES) {
      if (Files.exists(candidate)) {
        return candidate;
      }
    }
    return null;
  }

  private boolean upsertBootstrapUser(BootstrapUser item) {
    String correo = normalize(item == null ? null : item.correo);
    String rol = normalize(item == null ? null : item.rol);
    String nombre = normalize(item == null ? null : item.nombre);

    if (correo == null || rol == null || nombre == null) {
      log.warn("InMemoryDbService ignora usuario bootstrap invalido. correo={}, rol={}", correo, rol);
      return false;
    }

    if (!List.of("admin", "maestro", "ferreteria").contains(rol)) {
      log.warn("InMemoryDbService ignora usuario bootstrap con rol invalido. correo={}, rol={}", correo, rol);
      return false;
    }

    CP_Usuario existing = usuarios.stream()
      .filter(user -> user.correo != null && user.correo.equalsIgnoreCase(correo))
      .findFirst()
      .orElse(null);

    if (existing == null) {
      existing = new CP_Usuario();
      existing.id = uuid();
      existing.creadoEn = nowIso();
      usuarios.add(0, existing);
      log.info("InMemoryDbService crea usuario bootstrap. correo={}, rol={}", correo, rol);
    } else {
      log.info("InMemoryDbService actualiza usuario bootstrap existente. correo={}, rol={}", correo, rol);
    }

    existing.rol = rol;
    existing.nombre = nombre;
    existing.correo = correo.toLowerCase();
    existing.passwordHash = normalize(item.password) == null ? existing.passwordHash : item.password;
    existing.telefono = defaultString(item.telefono);
    existing.telefonoSecundario = defaultNullableString(item.telefonoSecundario);
    existing.ciudad = defaultString(item.ciudad);
    existing.comuna = defaultString(item.comuna);
    existing.region = defaultNullableString(item.region);
    existing.direccion = defaultString(item.direccion);
    existing.nombreComercial = defaultNullableString(item.nombreComercial);
    existing.rut = defaultNullableString(item.rut);
    existing.contactoEmergenciaNombre = defaultNullableString(item.contactoEmergenciaNombre);
    existing.contactoEmergenciaTelefono = defaultNullableString(item.contactoEmergenciaTelefono);
    existing.especialidad = defaultNullableString(item.especialidad);
    existing.anosExperiencia = item.anosExperiencia;
    existing.metodoContactoPreferido = defaultNullableString(item.metodoContactoPreferido);
    existing.planSuscripcion = normalize(item.planSuscripcion) == null ? "basico" : item.planSuscripcion;
    existing.estadoCuenta = normalize(item.estadoCuenta) == null ? "activo" : item.estadoCuenta;

    if ("ferreteria".equals(rol)) {
      upsertBootstrapFerreteria(existing, item);
    }

    return true;
  }

  private void upsertBootstrapFerreteria(CP_Usuario user, BootstrapUser item) {
    CP_Ferreteria existing = ferreterias.stream()
      .filter(ferreteria -> Objects.equals(ferreteria.usuarioDuenoId, user.id))
      .findFirst()
      .orElse(null);

    if (existing == null) {
      existing = new CP_Ferreteria();
      existing.id = uuid();
      existing.usuarioDuenoId = user.id;
      existing.creadoEn = nowIso();
      ferreterias.add(0, existing);
      log.info("InMemoryDbService crea ferreteria bootstrap. userId={}, ferreteriaId={}", user.id, existing.id);
    }

    existing.nombreComercial = normalize(item.nombreComercial) == null ? user.nombre : item.nombreComercial;
    existing.rut = defaultString(item.rut);
    existing.estado = normalize(item.estadoFerreteria) == null ? "activo" : item.estadoFerreteria;
  }

  private CP_Usuario usuario(String id, String rol, String nombre, String correo, String passwordHash,
                             String telefono, String ciudad, String comuna, String direccion,
                             String plan, String estado) {
    CP_Usuario u = new CP_Usuario();
    u.id = id;
    u.rol = rol;
    u.nombre = nombre;
    u.correo = correo;
    u.passwordHash = passwordHash;
    u.telefono = telefono;
    u.ciudad = ciudad;
    u.comuna = comuna;
    u.direccion = direccion;
    u.planSuscripcion = plan;
    u.estadoCuenta = estado;
    u.creadoEn = nowIso();
    return u;
  }

  private CP_Categoria categoria(String id, String nombre) {
    CP_Categoria c = new CP_Categoria();
    c.id = id;
    c.nombre = nombre;
    return c;
  }

  private CP_Subcategoria subcategoria(String id, String categoriaId, String nombre) {
    CP_Subcategoria s = new CP_Subcategoria();
    s.id = id;
    s.categoriaId = categoriaId;
    s.nombre = nombre;
    return s;
  }

  private CP_Familia familia(String id, String subcategoriaId, String nombre) {
    CP_Familia f = new CP_Familia();
    f.id = id;
    f.subcategoriaId = subcategoriaId;
    f.nombre = nombre;
    return f;
  }

  private CP_DefinicionAtributoFamilia definicion(String id, String familiaId, String codigo, String etiqueta,
                                                  String tipoDato, boolean esFiltrable,
                                                  boolean esObligatorio, List<String> opciones, int orden) {
    CP_DefinicionAtributoFamilia d = new CP_DefinicionAtributoFamilia();
    d.id = id;
    d.familiaId = familiaId;
    d.codigo = codigo;
    d.etiqueta = etiqueta;
    d.tipoDato = tipoDato;
    d.esFiltrable = esFiltrable;
    d.esObligatorio = esObligatorio;
    d.opcionesJson = new ArrayList<>(opciones);
    d.orden = orden;
    return d;
  }

  private CP_ProductoMaestro productoMaestro(String id, String categoriaId, String subcategoriaId, String familiaId,
                                             String nombre, String marca, String descCorta, String descLarga,
                                             String imagen) {
    CP_ProductoMaestro p = new CP_ProductoMaestro();
    p.id = id;
    p.categoriaId = categoriaId;
    p.subcategoriaId = subcategoriaId;
    p.familiaId = familiaId;
    p.nombre = nombre;
    p.marca = marca;
    p.descripcionCorta = descCorta;
    p.descripcionLarga = descLarga;
    p.imagenPrincipalUrl = imagen;
    p.galeriaJson = new ArrayList<>();
    p.estado = "activo";
    p.creadoEn = nowIso();
    return p;
  }

  private CP_AtributoProductoMaestro atributoProducto(String productoMaestroId, String definicionAtributoId,
                                                      String valorTexto, Double valorNumero,
                                                      Boolean valorBooleano, String valorOpcion) {
    CP_AtributoProductoMaestro a = new CP_AtributoProductoMaestro();
    a.id = uuid();
    a.productoMaestroId = productoMaestroId;
    a.definicionAtributoId = definicionAtributoId;
    a.valorTexto = valorTexto;
    a.valorNumero = valorNumero;
    a.valorBooleano = valorBooleano;
    a.valorOpcion = valorOpcion;
    return a;
  }

  private CP_ProductoFerreteria productoFerreteria(String ferreteriaId, String productoMaestroId, String sku,
                                                    String codigoBarras, double precio, int stock, boolean activo,
                                                    boolean publicado) {
    CP_ProductoFerreteria p = new CP_ProductoFerreteria();
    p.id = uuid();
    p.ferreteriaId = ferreteriaId;
    p.productoMaestroId = productoMaestroId;
    p.skuFerreteria = sku;
    p.codigoBarras = codigoBarras;
    p.precio = precio;
    p.stock = stock;
    p.activo = activo;
    p.publicado = publicado;
    p.creadoEn = nowIso();
    p.actualizadoEn = nowIso();
    return p;
  }

  private String normalize(String value) {
    if (value == null) {
      return null;
    }
    String output = value.trim();
    return output.isEmpty() ? null : output;
  }

  private String defaultString(String value) {
    return normalize(value) == null ? "" : value.trim();
  }

  private String defaultNullableString(String value) {
    return normalize(value) == null ? null : value.trim();
  }

  public static class BootstrapUsersFile {
    public List<BootstrapUser> users = new ArrayList<>();
  }

  public static class BootstrapUser {
    public String rol;
    public String nombre;
    public String correo;
    public String password;
    public String telefono;
    public String telefonoSecundario;
    public String ciudad;
    public String comuna;
    public String region;
    public String direccion;
    public String planSuscripcion;
    public String estadoCuenta;
    public String nombreComercial;
    public String rut;
    public String contactoEmergenciaNombre;
    public String contactoEmergenciaTelefono;
    public String especialidad;
    public Integer anosExperiencia;
    public String metodoContactoPreferido;
    public String estadoFerreteria;
  }

  public static class SessionState {
    public String token;
    public String usuarioId;
    public String creadaEn;
  }
}
