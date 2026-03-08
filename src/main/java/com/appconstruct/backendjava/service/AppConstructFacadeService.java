package com.appconstruct.backendjava.service;

import com.appconstruct.backendjava.api.ApiException;
import com.appconstruct.backendjava.api.ApiResponses;
import com.appconstruct.backendjava.auth.AuthGuard;
import com.appconstruct.backendjava.dto.request.Requests;
import com.appconstruct.backendjava.dto.response.Responses;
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
import com.appconstruct.backendjava.repository.InMemoryRepository;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class AppConstructFacadeService {
  private static final Logger log = LoggerFactory.getLogger(AppConstructFacadeService.class);
  private final InMemoryRepository db;
  private final AuthGuard auth;
  private final FirebaseAuthService firebaseAuth;
  private final PostgresUsuarioPersistenceService usuarioPersistence;
  private final UbicacionesCatalogService ubicacionesCatalogService;

  @Value("${app.service-name:appconstruct-backend}")
  private String serviceName;

  @Value("${app.data.mode:in-memory}")
  private String dataMode;

  @Value("${firebase.default-role:maestro}")
  private String firebaseDefaultRole;

  public AppConstructFacadeService(InMemoryRepository db,
                                   AuthGuard auth,
                                   FirebaseAuthService firebaseAuth,
                                   PostgresUsuarioPersistenceService usuarioPersistence,
                                   UbicacionesCatalogService ubicacionesCatalogService) {
    this.db = db;
    this.auth = auth;
    this.firebaseAuth = firebaseAuth;
    this.usuarioPersistence = usuarioPersistence;
    this.ubicacionesCatalogService = ubicacionesCatalogService;
    log.info("AppConstructFacadeService inicializado. firebaseConfigured={}", firebaseAuth.isConfigured());
  }

  public ResponseEntity<Map<String, Object>> health() {
    log.debug("AppConstructFacadeService.health procesando.");
    Responses.HealthResponse data = new Responses.HealthResponse();
    data.status = "ok";
    data.service = serviceName;
    data.mode = dataMode;
    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> login(Requests.LoginRequest body) {
    Requests.LoginRequest payload = body == null ? new Requests.LoginRequest() : body;
    String correo = normalize(payload.correo);
    String password = normalize(payload.password);
    log.info("AppConstructFacadeService.login iniciado. correo={}, firebaseConfigured={}", maskEmail(correo), firebaseAuth.isConfigured());

    if (correo == null || password == null || !isEmail(correo)) {
      log.warn("AppConstructFacadeService.login payload invalido. correo={}", maskEmail(correo));
      throw new ApiException("AUTH_INVALID_PAYLOAD", "Payload invalido para login.", 400);
    }

    CP_Usuario user = findOrLoadUserByEmail(correo);

    if (firebaseAuth.isConfigured()) {
      try {
        FirebaseAuthService.FirebaseUser firebaseUser = firebaseAuth.signIn(correo, password);
        user = findOrLoadUserByEmail(correo);
        if (user == null) {
          log.info("AppConstructFacadeService.login usuario no existe localmente. Se aprovisiona desde Firebase. correo={}", maskEmail(correo));
          user = provisionUserFromFirebase(firebaseUser);
        } else {
          log.debug("AppConstructFacadeService.login sincronizando usuario local desde Firebase. userId={}", user.id);
          syncLocalUserFromFirebase(user, firebaseUser);
        }
      } catch (ApiException ex) {
        log.warn("AppConstructFacadeService.login fallo en Firebase. Se intenta fallback local. correo={}, code={}",
          maskEmail(correo),
          ex.getCode());
        user = findUserByCredentials(correo, password);
        if (user == null) {
          log.warn("AppConstructFacadeService.login sin coincidencia local luego de fallo Firebase. correo={}", maskEmail(correo));
          throw ex;
        }
        log.info("AppConstructFacadeService.login resuelto por fallback local. userId={}", user.id);
      }
    } else {
      log.debug("AppConstructFacadeService.login usando autenticacion local.");
      user = findUserByCredentials(correo, password);
    }

    if (user == null) {
      log.warn("AppConstructFacadeService.login credenciales invalidas. correo={}", maskEmail(correo));
      throw new ApiException("AUTH_INVALID_CREDENTIALS", "Credenciales invalidas.", 401);
    }

    if ("bloqueado".equals(user.estadoCuenta)) {
      log.warn("AppConstructFacadeService.login cuenta bloqueada. userId={}", user.id);
      throw new ApiException("AUTH_BLOCKED", "Tu cuenta esta bloqueada.", 403);
    }

    var sesion = db.createSession(user.id);
    Responses.AuthUserResponse authUser = toAuthUserResponse(user.id);
    if (authUser == null) {
      throw new ApiException("AUTH_USER_NOT_FOUND", "No se encontro el usuario.", 404);
    }

    Responses.AuthTokenResponse data = new Responses.AuthTokenResponse();
    data.token = sesion.token;
    data.usuario = authUser;
    log.info("AppConstructFacadeService.login completado. userId={}, rol={}", user.id, user.rol);
    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> register(Requests.RegisterRequest body) {
    Requests.RegisterRequest payload = body == null ? new Requests.RegisterRequest() : body;

    String rol = normalize(payload.rol);
    String nombre = normalize(payload.nombre);
    String correo = normalize(payload.correo);
    String password = normalize(payload.password);
    String telefono = normalize(payload.telefono);
    String telefonoSecundario = normalize(payload.telefonoSecundario);
    String ciudad = normalize(payload.ciudad);
    String comuna = normalize(payload.comuna);
    String region = normalize(payload.region);
    String direccion = normalize(payload.direccion);
    String nombreComercial = normalize(payload.nombreComercial);
    String rut = normalize(payload.rut);
    String contactoEmergenciaNombre = normalize(payload.contactoEmergenciaNombre);
    String contactoEmergenciaTelefono = normalize(payload.contactoEmergenciaTelefono);
    String especialidad = normalize(payload.especialidad);
    Integer anosExperiencia = payload.anosExperiencia;
    String metodoContactoPreferido = lower(normalize(payload.metodoContactoPreferido));
    log.info("AppConstructFacadeService.register iniciado. correo={}, rol={}", maskEmail(correo), rol);

    if (rol == null || nombre == null || nombre.length() < 3 || correo == null || password == null || password.length() < 6
      || telefono == null || telefono.length() < 8
      || (telefonoSecundario != null && telefonoSecundario.length() < 8)
      || region == null
      || ciudad == null
      || comuna == null
      || direccion == null
      || (contactoEmergenciaTelefono != null && contactoEmergenciaTelefono.length() < 8)
      || (anosExperiencia != null && anosExperiencia < 0)
      || (metodoContactoPreferido != null && !isPreferredContactMethod(metodoContactoPreferido))) {
      log.warn("AppConstructFacadeService.register payload invalido. correo={}, rol={}", maskEmail(correo), rol);
      throw new ApiException("AUTH_INVALID_PAYLOAD", "Payload invalido para registro.", 400);
    }

    if (!ubicacionesCatalogService.isValidSelection(region, ciudad, comuna)) {
      throw new ApiException("AUTH_INVALID_LOCATION", "La region, ciudad y comuna no coinciden con el catalogo disponible.", 400);
    }

    if (!Arrays.asList("maestro", "ferreteria").contains(rol)
      || !isEmail(correo)
      || ("ferreteria".equals(rol) && (nombreComercial == null || rut == null))) {
      throw new ApiException("AUTH_INVALID_PAYLOAD", "Payload invalido para registro.", 400);
    }

    boolean exists = db.usuarios.stream().anyMatch(item -> item.correo.equalsIgnoreCase(correo))
      || usuarioPersistence.findByCorreo(correo) != null;
    if (exists) {
      log.warn("AppConstructFacadeService.register correo ya existe localmente. correo={}", maskEmail(correo));
      throw new ApiException("AUTH_EMAIL_EXISTS", "Ya existe una cuenta con este correo.", 409);
    }

    FirebaseAuthService.FirebaseUser firebaseUser = null;
    if (firebaseAuth.isConfigured()) {
      log.debug("AppConstructFacadeService.register creando usuario en Firebase. correo={}", maskEmail(correo));
      firebaseUser = firebaseAuth.signUp(correo.toLowerCase(), password, nombre);
    }

    CP_Usuario user = new CP_Usuario();
    user.id = db.uuid();
    user.rol = rol;
    user.nombre = nombre;
    user.correo = correo.toLowerCase();
    user.passwordHash = firebaseAuth.isConfigured() ? "" : password;
    user.telefono = telefono;
    user.telefonoSecundario = telefonoSecundario;
    user.ciudad = ciudad;
    user.comuna = comuna;
    user.region = region;
    user.direccion = direccion;
    user.nombreComercial = "ferreteria".equals(rol) ? ((nombreComercial == null || nombreComercial.isBlank()) ? nombre : nombreComercial) : null;
    user.rut = rut;
    user.contactoEmergenciaNombre = contactoEmergenciaNombre;
    user.contactoEmergenciaTelefono = contactoEmergenciaTelefono;
    user.especialidad = especialidad;
    user.anosExperiencia = anosExperiencia;
    user.metodoContactoPreferido = "maestro".equals(rol)
      ? (metodoContactoPreferido == null ? "whatsapp" : metodoContactoPreferido)
      : null;
    user.planSuscripcion = "basico";
    user.estadoCuenta = firebaseUser == null ? "pendiente" : "activo";
    user.creadoEn = db.nowIso();
    usuarioPersistence.upsert(user);
    putUserInMemory(user);

    if ("ferreteria".equals(rol)) {
      log.debug("AppConstructFacadeService.register sincronizando ferreteria asociada. userId={}", user.id);
      ensureFerreteriaForUser(user);
    }

    var sesion = db.createSession(user.id);
    Responses.AuthUserResponse authUser = toAuthUserResponse(user.id);

    Responses.AuthTokenResponse data = new Responses.AuthTokenResponse();
    data.token = sesion.token;
    data.usuario = authUser;
    log.info("AppConstructFacadeService.register completado. userId={}, rol={}", user.id, rol);
    return ApiResponses.ok(data, HttpStatus.CREATED);
  }

  public ResponseEntity<Map<String, Object>> me(HttpServletRequest request) {
    String userId = auth.requireAuth(request);
    log.debug("AppConstructFacadeService.me invocado. userId={}", userId);
    Responses.AuthUserResponse authUser = toAuthUserResponse(userId);
    if (authUser == null) {
      throw new ApiException("AUTH_USER_NOT_FOUND", "No se encontro el usuario autenticado.", 404);
    }
    return ApiResponses.ok(authUser);
  }

  public ResponseEntity<Map<String, Object>> updateMe(HttpServletRequest request, Requests.UpdateProfileRequest body) {
    String userId = auth.requireAuth(request);
    log.info("AppConstructFacadeService.updateMe iniciado. userId={}", userId);
    Requests.UpdateProfileRequest payload = body == null ? new Requests.UpdateProfileRequest() : body;

    CP_Usuario user = findUser(userId);
    if (user == null) {
      throw new ApiException("AUTH_USER_NOT_FOUND", "No se encontro el usuario autenticado.", 404);
    }

    if (payload.nombre != null) {
      String value = normalize(payload.nombre);
      if (value == null || value.length() < 3) {
        throw new ApiException("AUTH_INVALID_PAYLOAD", "Payload invalido para actualizar perfil.", 400);
      }
      user.nombre = value;
    }
    if (payload.telefono != null) {
      String value = normalize(payload.telefono);
      if (value == null || value.length() < 8) {
        throw new ApiException("AUTH_INVALID_PAYLOAD", "Payload invalido para actualizar perfil.", 400);
      }
      user.telefono = value;
    }
    if (payload.telefonoSecundario != null) {
      String value = normalize(payload.telefonoSecundario);
      if (value != null && value.length() < 8) {
        throw new ApiException("AUTH_INVALID_PAYLOAD", "Payload invalido para actualizar perfil.", 400);
      }
      user.telefonoSecundario = value;
    }
    if (payload.ciudad != null) {
      String value = normalize(payload.ciudad);
      if (value == null) {
        throw new ApiException("AUTH_INVALID_PAYLOAD", "Payload invalido para actualizar perfil.", 400);
      }
      user.ciudad = value;
    }
    if (payload.comuna != null) {
      String value = normalize(payload.comuna);
      if (value == null) {
        throw new ApiException("AUTH_INVALID_PAYLOAD", "Payload invalido para actualizar perfil.", 400);
      }
      user.comuna = value;
    }
    if (payload.region != null) {
      user.region = normalize(payload.region);
    }
    if (payload.direccion != null) {
      String value = normalize(payload.direccion);
      if (value == null) {
        throw new ApiException("AUTH_INVALID_PAYLOAD", "Payload invalido para actualizar perfil.", 400);
      }
      user.direccion = value;
    }
    if (payload.nombreComercial != null) {
      String value = normalize(payload.nombreComercial);
      if ("ferreteria".equals(user.rol) && value == null) {
        throw new ApiException("AUTH_INVALID_PAYLOAD", "Payload invalido para actualizar perfil.", 400);
      }
      user.nombreComercial = value;
    }
    if (payload.rut != null) {
      String value = normalize(payload.rut);
      if ("ferreteria".equals(user.rol) && value == null) {
        throw new ApiException("AUTH_INVALID_PAYLOAD", "Payload invalido para actualizar perfil.", 400);
      }
      user.rut = value;
    }
    if (payload.contactoEmergenciaNombre != null) {
      user.contactoEmergenciaNombre = normalize(payload.contactoEmergenciaNombre);
    }
    if (payload.contactoEmergenciaTelefono != null) {
      String value = normalize(payload.contactoEmergenciaTelefono);
      if (value != null && value.length() < 8) {
        throw new ApiException("AUTH_INVALID_PAYLOAD", "Payload invalido para actualizar perfil.", 400);
      }
      user.contactoEmergenciaTelefono = value;
    }
    if (payload.especialidad != null) {
      user.especialidad = normalize(payload.especialidad);
    }
    if (payload.anosExperiencia != null) {
      if (payload.anosExperiencia < 0) {
        throw new ApiException("AUTH_INVALID_PAYLOAD", "Payload invalido para actualizar perfil.", 400);
      }
      user.anosExperiencia = payload.anosExperiencia;
    }
    if (payload.metodoContactoPreferido != null) {
      String value = lower(normalize(payload.metodoContactoPreferido));
      if (value == null || !isPreferredContactMethod(value)) {
        throw new ApiException("AUTH_INVALID_PAYLOAD", "Payload invalido para actualizar perfil.", 400);
      }
      user.metodoContactoPreferido = value;
    }
    if (payload.planSuscripcion != null) {
      String value = normalize(payload.planSuscripcion);
      if (!Arrays.asList("basico", "pro", "premium").contains(value)) {
        throw new ApiException("AUTH_INVALID_PAYLOAD", "Payload invalido para actualizar perfil.", 400);
      }
      user.planSuscripcion = value;
    }

    ensureFerreteriaForUser(user);
    usuarioPersistence.upsert(user);

    log.info("AppConstructFacadeService.updateMe completado. userId={}", user.id);
    return ApiResponses.ok(toAuthUserResponse(user.id));
  }

  public ResponseEntity<Map<String, Object>> logout(HttpServletRequest request) {
    String userId = auth.requireAuth(request);
    log.info("AppConstructFacadeService.logout iniciado. userId={}", userId);
    String token = auth.getTokenFromRequest(request);
    if (token != null) {
      db.revokeSession(token);
    }
    Responses.SuccessFlagResponse data = new Responses.SuccessFlagResponse();
    data.success = true;
    log.info("AppConstructFacadeService.logout completado. userId={}", userId);
    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> adminUsuarios(HttpServletRequest request) {
    auth.requireRole(request, "admin");

    List<Responses.AuthUserResponse> users = db.usuarios.stream()
      .map(user -> toAuthUserResponse(user.id))
      .filter(Objects::nonNull)
      .sorted(Comparator.comparing(item -> asString(item.nombre)))
      .collect(Collectors.toList());

    return ApiResponses.ok(users);
  }

  public ResponseEntity<Map<String, Object>> adminCreateUsuario(HttpServletRequest request,
                                                                 Requests.AdminCreateUsuarioRequest body) {
    auth.requireRole(request, "admin");
    Requests.AdminCreateUsuarioRequest payload = body == null ? new Requests.AdminCreateUsuarioRequest() : body;

    String rol = normalize(payload.rol);
    String nombre = normalize(payload.nombre);
    String correo = lower(normalize(payload.correo));
    String password = normalize(payload.password);
    String telefono = normalize(payload.telefono);
    String ciudad = normalize(payload.ciudad);
    String comuna = normalize(payload.comuna);
    String direccion = normalize(payload.direccion);
    String plan = normalize(payload.planSuscripcion);
    String estado = normalize(payload.estadoCuenta);

    if (!Arrays.asList("admin", "maestro", "ferreteria").contains(rol)
      || nombre == null || nombre.length() < 2
      || correo == null || !isEmail(correo)
      || password == null || password.length() < 6
      || telefono == null || telefono.length() < 8
      || ciudad == null
      || comuna == null
      || direccion == null
      || (plan != null && !Arrays.asList("basico", "pro", "premium").contains(plan))
      || (estado != null && !Arrays.asList("activo", "bloqueado", "pendiente").contains(estado))) {
      throw new ApiException("ADMIN_USUARIO_INVALID_PAYLOAD", "Payload invalido para crear usuario.", 400);
    }

    if (findUserByEmail(correo) != null || usuarioPersistence.findByCorreo(correo) != null) {
      throw new ApiException("ADMIN_USUARIO_EMAIL_EXISTS", "Ya existe un usuario con ese correo.", 409);
    }

    CP_Usuario user = new CP_Usuario();
    user.id = db.uuid();
    user.rol = rol;
    user.nombre = nombre;
    user.correo = correo;
    user.passwordHash = password;
    user.telefono = telefono;
    user.nombreComercial = normalize(payload.nombreComercial);
    user.rut = normalize(payload.rut);
    user.ciudad = ciudad;
    user.comuna = comuna;
    user.direccion = direccion;
    user.planSuscripcion = plan == null ? ("admin".equals(rol) ? "premium" : "basico") : plan;
    user.estadoCuenta = estado == null ? "activo" : estado;
    user.creadoEn = db.nowIso();
    usuarioPersistence.upsert(user);
    putUserInMemory(user);

    if ("ferreteria".equals(rol)) {
      if (normalize(user.nombreComercial) == null) {
        user.nombreComercial = nombre;
      }
      ensureFerreteriaForUser(user);
      usuarioPersistence.upsert(user);
    }

    return ApiResponses.ok(toAuthUserResponse(user.id), HttpStatus.CREATED);
  }

  public ResponseEntity<Map<String, Object>> adminUpdateUsuario(HttpServletRequest request, String usuarioId,
                                                                 Requests.AdminUpdateUsuarioRequest body) {
    auth.requireRole(request, "admin");
    Requests.AdminUpdateUsuarioRequest payload = body == null ? new Requests.AdminUpdateUsuarioRequest() : body;

    CP_Usuario user = findUser(usuarioId);
    if (user == null) {
      throw new ApiException("ADMIN_USUARIO_NOT_FOUND", "No existe el usuario indicado.", 404);
    }

    if (payload.planSuscripcion != null) {
      String value = normalize(payload.planSuscripcion);
      if (!Arrays.asList("basico", "pro", "premium").contains(value)) {
        throw new ApiException("ADMIN_USUARIO_INVALID_PAYLOAD", "Payload invalido para actualizar usuario.", 400);
      }
      user.planSuscripcion = value;
    }
    if (payload.rol != null) {
      String value = normalize(payload.rol);
      if (!Arrays.asList("admin", "maestro", "ferreteria").contains(value)) {
        throw new ApiException("ADMIN_USUARIO_INVALID_PAYLOAD", "Payload invalido para actualizar usuario.", 400);
      }
      syncFerreteriaForRoleChange(user, value);
      user.rol = value;
    }
    if (payload.estadoCuenta != null) {
      String value = normalize(payload.estadoCuenta);
      if (!Arrays.asList("activo", "bloqueado", "pendiente").contains(value)) {
        throw new ApiException("ADMIN_USUARIO_INVALID_PAYLOAD", "Payload invalido para actualizar usuario.", 400);
      }
      user.estadoCuenta = value;
    }
    if (payload.nombre != null) {
      String value = normalize(payload.nombre);
      if (value == null || value.length() < 2) {
        throw new ApiException("ADMIN_USUARIO_INVALID_PAYLOAD", "Payload invalido para actualizar usuario.", 400);
      }
      user.nombre = value;
    }
    if (payload.telefono != null) {
      String value = normalize(payload.telefono);
      if (value == null || value.length() < 8) {
        throw new ApiException("ADMIN_USUARIO_INVALID_PAYLOAD", "Payload invalido para actualizar usuario.", 400);
      }
      user.telefono = value;
    }
    if (payload.ciudad != null) {
      String value = normalize(payload.ciudad);
      if (value == null) {
        throw new ApiException("ADMIN_USUARIO_INVALID_PAYLOAD", "Payload invalido para actualizar usuario.", 400);
      }
      user.ciudad = value;
    }
    if (payload.comuna != null) {
      String value = normalize(payload.comuna);
      if (value == null) {
        throw new ApiException("ADMIN_USUARIO_INVALID_PAYLOAD", "Payload invalido para actualizar usuario.", 400);
      }
      user.comuna = value;
    }
    if (payload.direccion != null) {
      String value = normalize(payload.direccion);
      if (value == null) {
        throw new ApiException("ADMIN_USUARIO_INVALID_PAYLOAD", "Payload invalido para actualizar usuario.", 400);
      }
      user.direccion = value;
    }

    ensureFerreteriaForUser(user);
    usuarioPersistence.upsert(user);

    return ApiResponses.ok(toAuthUserResponse(user.id));
  }

  public ResponseEntity<Map<String, Object>> adminDeleteUsuario(HttpServletRequest request, String usuarioId) {
    String adminUserId = auth.requireRole(request, "admin").id;

    CP_Usuario user = findUser(usuarioId);
    if (user == null) {
      throw new ApiException("ADMIN_USUARIO_NOT_FOUND", "No existe el usuario indicado.", 404);
    }
    if (Objects.equals(adminUserId, usuarioId)) {
      throw new ApiException("ADMIN_USUARIO_SELF_DELETE_FORBIDDEN", "No puedes eliminar tu propio usuario admin.", 409);
    }

    CP_Ferreteria ferreteria = db.ferreterias.stream()
      .filter(item -> Objects.equals(item.usuarioDuenoId, usuarioId))
      .findFirst()
      .orElse(null);

    if (ferreteria != null) {
      String ferreteriaId = ferreteria.id;
      db.productosFerreteria.removeIf(item -> Objects.equals(item.ferreteriaId, ferreteriaId));
      db.solicitudesCreacionProducto.removeIf(item -> Objects.equals(item.ferreteriaId, ferreteriaId));
      db.ferreterias.removeIf(item -> Objects.equals(item.id, ferreteriaId));
    }

    db.proyectos.stream()
      .filter(item -> Objects.equals(item.usuarioMaestroId, usuarioId))
      .map(item -> item.id)
      .collect(Collectors.toList())
      .forEach(this::deleteProjectData);
    db.proyectos.removeIf(item -> Objects.equals(item.usuarioMaestroId, usuarioId));

    usuarioPersistence.deleteById(usuarioId);
    db.sesiones.removeIf(item -> Objects.equals(item.usuarioId, usuarioId));
    db.usuarios.removeIf(item -> Objects.equals(item.id, usuarioId));

    Responses.DeleteFlagResponse data = new Responses.DeleteFlagResponse();
    data.deleted = true;
    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> adminMetricas(HttpServletRequest request) {
    auth.requireRole(request, "admin");

    long now = Instant.now().toEpochMilli();
    int totalUsuarios = db.usuarios.size();
    int nuevosUsuarios = (int) db.usuarios.stream().filter(u -> {
      try {
        long created = Instant.parse(u.creadoEn).toEpochMilli();
        return created >= (now - (30L * 24 * 60 * 60 * 1000));
      } catch (Exception ex) {
        return false;
      }
    }).count();

    int usuariosPago = (int) db.usuarios.stream().filter(u -> "pro".equals(u.planSuscripcion) || "premium".equals(u.planSuscripcion)).count();
    int usuariosActivos = (int) db.usuarios.stream().filter(u -> "activo".equals(u.estadoCuenta)).count();
    int maestros = (int) db.usuarios.stream().filter(u -> "maestro".equals(u.rol)).count();
    int ferreterias = (int) db.usuarios.stream().filter(u -> "ferreteria".equals(u.rol)).count();
    List<Map<String, Object>> projects = db.proyectos.stream().map(this::buildProjectSummary).collect(Collectors.toList());

    Map<String, Object> data = new LinkedHashMap<>();
    data.put("totalUsuarios", totalUsuarios);
    data.put("nuevosUsuarios", nuevosUsuarios);
    data.put("usuariosPago", usuariosPago);
    data.put("usuariosActivos", usuariosActivos);
    data.put("maestros", maestros);
    data.put("ferreterias", ferreterias);
    data.put("cotizaciones", projects.size());
    data.put("cotizacionesRechazadas", projects.stream().filter(item -> "rechazada".equals(asString(item.get("status")))).count());
    data.put("cotizacionesAceptadas", projects.stream().filter(item -> "aceptada".equals(asString(item.get("status")))).count());
    data.put("productosMaestro", db.productosMaestro.size());
    data.put("solicitudesPendientes", db.solicitudesCreacionProducto.stream().filter(s -> "pendiente".equals(s.estado)).count());
    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> categorias() {
    return ApiResponses.ok(db.categorias);
  }

  public ResponseEntity<Map<String, Object>> createCategoria(HttpServletRequest request, Map<String, Object> body) {
    auth.requireRole(request, "admin");
    String nombre = optionalString(body, "nombre");
    if (nombre == null || nombre.length() < 2) {
      throw new ApiException("TAXONOMIA_INVALID_PAYLOAD", "Payload invalido para categoria.", 400);
    }
    boolean duplicated = db.categorias.stream().anyMatch(item -> item.nombre.equalsIgnoreCase(nombre));
    if (duplicated) {
      throw new ApiException("TAXONOMIA_DUPLICATED_CATEGORY", "Ya existe una categoria con ese nombre.", 409);
    }

    CP_Categoria created = new CP_Categoria();
    created.id = db.uuid();
    created.nombre = nombre;
    db.categorias.add(created);
    return ApiResponses.ok(created, HttpStatus.CREATED);
  }

  public ResponseEntity<Map<String, Object>> updateCategoria(HttpServletRequest request, String categoriaId, Map<String, Object> body) {
    auth.requireRole(request, "admin");
    CP_Categoria target = db.categorias.stream().filter(item -> item.id.equals(categoriaId)).findFirst().orElse(null);
    if (target == null) {
      throw new ApiException("TAXONOMIA_CATEGORIA_NOT_FOUND", "No existe la categoria indicada.", 404);
    }

    String nombre = optionalString(body, "nombre");
    if (nombre == null || nombre.length() < 2) {
      throw new ApiException("TAXONOMIA_INVALID_PAYLOAD", "Payload invalido para categoria.", 400);
    }

    boolean duplicated = db.categorias.stream()
      .anyMatch(item -> !item.id.equals(categoriaId) && item.nombre.equalsIgnoreCase(nombre));
    if (duplicated) {
      throw new ApiException("TAXONOMIA_DUPLICATED_CATEGORY", "Ya existe una categoria con ese nombre.", 409);
    }

    target.nombre = nombre;
    return ApiResponses.ok(target);
  }

  public ResponseEntity<Map<String, Object>> deleteCategoria(HttpServletRequest request, String categoriaId) {
    auth.requireRole(request, "admin");
    boolean exists = db.categorias.stream().anyMatch(item -> item.id.equals(categoriaId));
    if (!exists) {
      throw new ApiException("TAXONOMIA_CATEGORIA_NOT_FOUND", "No existe la categoria indicada.", 404);
    }
    boolean hasDependencies = db.subcategorias.stream().anyMatch(item -> item.categoriaId.equals(categoriaId))
      || db.productosMaestro.stream().anyMatch(item -> item.categoriaId.equals(categoriaId));
    if (hasDependencies) {
      throw new ApiException("TAXONOMIA_CATEGORY_IN_USE", "La categoria tiene subcategorias o productos asociados.", 409);
    }
    db.categorias.removeIf(item -> item.id.equals(categoriaId));
    Responses.DeleteFlagResponse data = new Responses.DeleteFlagResponse();
    data.deleted = true;
    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> subcategorias(String categoriaId) {
    String value = normalize(categoriaId);
    List<CP_Subcategoria> data = value == null
      ? db.subcategorias
      : db.subcategorias.stream().filter(item -> item.categoriaId.equals(value)).collect(Collectors.toList());
    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> createSubcategoria(HttpServletRequest request, Map<String, Object> body) {
    auth.requireRole(request, "admin");
    String categoriaId = optionalString(body, "categoriaId");
    String nombre = optionalString(body, "nombre");
    if (!isUuid(categoriaId) || nombre == null || nombre.length() < 2) {
      throw new ApiException("TAXONOMIA_INVALID_PAYLOAD", "Payload invalido para subcategoria.", 400);
    }
    boolean categoriaExists = db.categorias.stream().anyMatch(item -> item.id.equals(categoriaId));
    if (!categoriaExists) {
      throw new ApiException("TAXONOMIA_CATEGORIA_NOT_FOUND", "No existe la categoria indicada.", 404);
    }
    boolean duplicated = db.subcategorias.stream()
      .anyMatch(item -> item.categoriaId.equals(categoriaId) && item.nombre.equalsIgnoreCase(nombre));
    if (duplicated) {
      throw new ApiException("TAXONOMIA_DUPLICATED_SUBCATEGORY", "Ya existe una subcategoria con ese nombre.", 409);
    }

    CP_Subcategoria created = new CP_Subcategoria();
    created.id = db.uuid();
    created.categoriaId = categoriaId;
    created.nombre = nombre;
    db.subcategorias.add(created);
    return ApiResponses.ok(created, HttpStatus.CREATED);
  }

  public ResponseEntity<Map<String, Object>> updateSubcategoria(HttpServletRequest request, String subcategoriaId, Map<String, Object> body) {
    auth.requireRole(request, "admin");
    CP_Subcategoria target = db.subcategorias.stream().filter(item -> item.id.equals(subcategoriaId)).findFirst().orElse(null);
    if (target == null) {
      throw new ApiException("TAXONOMIA_SUBCATEGORIA_NOT_FOUND", "No existe la subcategoria indicada.", 404);
    }

    String categoriaId = body != null && body.containsKey("categoriaId") ? optionalString(body, "categoriaId") : target.categoriaId;
    String nombre = body != null && body.containsKey("nombre") ? optionalString(body, "nombre") : target.nombre;
    if (!isUuid(categoriaId) || nombre == null || nombre.length() < 2) {
      throw new ApiException("TAXONOMIA_INVALID_PAYLOAD", "Payload invalido para subcategoria.", 400);
    }
    boolean categoriaExists = db.categorias.stream().anyMatch(item -> item.id.equals(categoriaId));
    if (!categoriaExists) {
      throw new ApiException("TAXONOMIA_CATEGORIA_NOT_FOUND", "No existe la categoria indicada.", 404);
    }
    boolean duplicated = db.subcategorias.stream()
      .anyMatch(item -> !item.id.equals(subcategoriaId) && item.categoriaId.equals(categoriaId) && item.nombre.equalsIgnoreCase(nombre));
    if (duplicated) {
      throw new ApiException("TAXONOMIA_DUPLICATED_SUBCATEGORY", "Ya existe una subcategoria con ese nombre.", 409);
    }

    target.categoriaId = categoriaId;
    target.nombre = nombre;
    return ApiResponses.ok(target);
  }

  public ResponseEntity<Map<String, Object>> deleteSubcategoria(HttpServletRequest request, String subcategoriaId) {
    auth.requireRole(request, "admin");
    boolean exists = db.subcategorias.stream().anyMatch(item -> item.id.equals(subcategoriaId));
    if (!exists) {
      throw new ApiException("TAXONOMIA_SUBCATEGORIA_NOT_FOUND", "No existe la subcategoria indicada.", 404);
    }
    boolean hasDependencies = db.familias.stream().anyMatch(item -> item.subcategoriaId.equals(subcategoriaId))
      || db.productosMaestro.stream().anyMatch(item -> item.subcategoriaId.equals(subcategoriaId));
    if (hasDependencies) {
      throw new ApiException("TAXONOMIA_SUBCATEGORY_IN_USE", "La subcategoria tiene familias o productos asociados.", 409);
    }
    db.subcategorias.removeIf(item -> item.id.equals(subcategoriaId));
    Responses.DeleteFlagResponse data = new Responses.DeleteFlagResponse();
    data.deleted = true;
    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> familias(String subcategoriaId) {
    String value = normalize(subcategoriaId);
    List<CP_Familia> data = value == null
      ? db.familias
      : db.familias.stream().filter(item -> item.subcategoriaId.equals(value)).collect(Collectors.toList());
    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> createFamilia(HttpServletRequest request, Map<String, Object> body) {
    auth.requireRole(request, "admin");
    String subcategoriaId = optionalString(body, "subcategoriaId");
    String nombre = optionalString(body, "nombre");
    if (!isUuid(subcategoriaId) || nombre == null || nombre.length() < 2) {
      throw new ApiException("TAXONOMIA_INVALID_PAYLOAD", "Payload invalido para familia.", 400);
    }
    boolean subcategoriaExists = db.subcategorias.stream().anyMatch(item -> item.id.equals(subcategoriaId));
    if (!subcategoriaExists) {
      throw new ApiException("TAXONOMIA_SUBCATEGORIA_NOT_FOUND", "No existe la subcategoria indicada.", 404);
    }
    boolean duplicated = db.familias.stream()
      .anyMatch(item -> item.subcategoriaId.equals(subcategoriaId) && item.nombre.equalsIgnoreCase(nombre));
    if (duplicated) {
      throw new ApiException("TAXONOMIA_DUPLICATED_FAMILY", "Ya existe una familia con ese nombre.", 409);
    }

    CP_Familia created = new CP_Familia();
    created.id = db.uuid();
    created.subcategoriaId = subcategoriaId;
    created.nombre = nombre;
    db.familias.add(created);
    return ApiResponses.ok(created, HttpStatus.CREATED);
  }

  public ResponseEntity<Map<String, Object>> updateFamilia(HttpServletRequest request, String familiaId, Map<String, Object> body) {
    auth.requireRole(request, "admin");
    CP_Familia target = db.familias.stream().filter(item -> item.id.equals(familiaId)).findFirst().orElse(null);
    if (target == null) {
      throw new ApiException("TAXONOMIA_FAMILIA_NOT_FOUND", "No existe la familia indicada.", 404);
    }

    String subcategoriaId = body != null && body.containsKey("subcategoriaId") ? optionalString(body, "subcategoriaId") : target.subcategoriaId;
    String nombre = body != null && body.containsKey("nombre") ? optionalString(body, "nombre") : target.nombre;
    if (!isUuid(subcategoriaId) || nombre == null || nombre.length() < 2) {
      throw new ApiException("TAXONOMIA_INVALID_PAYLOAD", "Payload invalido para familia.", 400);
    }
    boolean subcategoriaExists = db.subcategorias.stream().anyMatch(item -> item.id.equals(subcategoriaId));
    if (!subcategoriaExists) {
      throw new ApiException("TAXONOMIA_SUBCATEGORIA_NOT_FOUND", "No existe la subcategoria indicada.", 404);
    }
    boolean duplicated = db.familias.stream()
      .anyMatch(item -> !item.id.equals(familiaId) && item.subcategoriaId.equals(subcategoriaId) && item.nombre.equalsIgnoreCase(nombre));
    if (duplicated) {
      throw new ApiException("TAXONOMIA_DUPLICATED_FAMILY", "Ya existe una familia con ese nombre.", 409);
    }

    target.subcategoriaId = subcategoriaId;
    target.nombre = nombre;
    return ApiResponses.ok(target);
  }

  public ResponseEntity<Map<String, Object>> deleteFamilia(HttpServletRequest request, String familiaId) {
    auth.requireRole(request, "admin");
    boolean exists = db.familias.stream().anyMatch(item -> item.id.equals(familiaId));
    if (!exists) {
      throw new ApiException("TAXONOMIA_FAMILIA_NOT_FOUND", "No existe la familia indicada.", 404);
    }
    boolean hasDependencies = db.definicionesAtributoFamilia.stream().anyMatch(item -> item.familiaId.equals(familiaId))
      || db.productosMaestro.stream().anyMatch(item -> item.familiaId.equals(familiaId));
    if (hasDependencies) {
      throw new ApiException("TAXONOMIA_FAMILY_IN_USE", "La familia tiene definiciones o productos asociados.", 409);
    }
    db.familias.removeIf(item -> item.id.equals(familiaId));
    Responses.DeleteFlagResponse data = new Responses.DeleteFlagResponse();
    data.deleted = true;
    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> definiciones(String familiaId) {
    List<CP_DefinicionAtributoFamilia> data = db.definicionesAtributoFamilia.stream()
      .filter(item -> item.familiaId.equals(familiaId))
      .sorted(Comparator.comparingInt((CP_DefinicionAtributoFamilia item) -> item.orden).thenComparing(item -> item.etiqueta))
      .collect(Collectors.toList());
    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> createDefinicion(HttpServletRequest request, String familiaId, Map<String, Object> body) {
    auth.requireRole(request, "admin");

    boolean familiaExists = db.familias.stream().anyMatch(item -> item.id.equals(familiaId));
    if (!familiaExists) {
      throw new ApiException("TAXONOMIA_FAMILIA_NOT_FOUND", "No existe la familia indicada.", 404);
    }

    Map<String, Object> payload = nonNullBody(body);
    CP_DefinicionAtributoFamilia created = parseDefinicionPayload(payload, false,
      "TAXONOMIA_INVALID_PAYLOAD", "Payload invalido para definicion de atributo.");

    boolean duplicated = db.definicionesAtributoFamilia.stream().anyMatch(
      item -> item.familiaId.equals(familiaId) && item.codigo.equalsIgnoreCase(created.codigo));
    if (duplicated) {
      throw new ApiException("TAXONOMIA_DUPLICATED_CODE", "Ya existe una definicion con ese codigo.", 409);
    }

    created.id = db.uuid();
    created.familiaId = familiaId;
    if (created.orden == 0) {
      created.orden = db.definicionesAtributoFamilia.size() + 1;
    }
    db.definicionesAtributoFamilia.add(created);
    return ApiResponses.ok(created, HttpStatus.CREATED);
  }

  public ResponseEntity<Map<String, Object>> updateDefinicion(HttpServletRequest request, String familiaId,
                                                               String definicionId, Map<String, Object> body) {
    auth.requireRole(request, "admin");

    CP_DefinicionAtributoFamilia target = db.definicionesAtributoFamilia.stream()
      .filter(item -> item.id.equals(definicionId) && item.familiaId.equals(familiaId))
      .findFirst()
      .orElse(null);

    if (target == null) {
      throw new ApiException("TAXONOMIA_DEFINITION_NOT_FOUND", "No existe la definicion indicada.", 404);
    }

    Map<String, Object> payload = nonNullBody(body);
    parseDefinicionPayload(payload, true, "TAXONOMIA_INVALID_PAYLOAD", "Payload invalido para actualizar definicion.");

    if (payload.containsKey("codigo")) {
      target.codigo = optionalString(payload, "codigo");
    }
    if (payload.containsKey("etiqueta")) {
      target.etiqueta = optionalString(payload, "etiqueta");
    }
    if (payload.containsKey("tipoDato")) {
      target.tipoDato = optionalString(payload, "tipoDato");
    }
    if (payload.containsKey("esFiltrable")) {
      target.esFiltrable = optionalBoolean(payload, "esFiltrable");
    }
    if (payload.containsKey("esObligatorio")) {
      target.esObligatorio = optionalBoolean(payload, "esObligatorio");
    }
    if (payload.containsKey("opcionesJson")) {
      target.opcionesJson = asStringList(payload.get("opcionesJson"));
    }
    if (payload.containsKey("orden")) {
      target.orden = optionalInt(payload, "orden");
    }

    return ApiResponses.ok(target);
  }

  public ResponseEntity<Map<String, Object>> deleteDefinicion(HttpServletRequest request, String familiaId, String definicionId) {
    auth.requireRole(request, "admin");

    CP_DefinicionAtributoFamilia target = db.definicionesAtributoFamilia.stream()
      .filter(item -> item.id.equals(definicionId) && item.familiaId.equals(familiaId))
      .findFirst()
      .orElse(null);

    if (target == null) {
      throw new ApiException("TAXONOMIA_DEFINITION_NOT_FOUND", "No existe la definicion indicada.", 404);
    }

    boolean inUse = db.atributosProductoMaestro.stream().anyMatch(item -> item.definicionAtributoId.equals(definicionId));
    if (inUse) {
      throw new ApiException("TAXONOMIA_DEFINITION_IN_USE", "La definicion tiene atributos de producto asociados.", 409);
    }

    db.definicionesAtributoFamilia.removeIf(item -> item.id.equals(definicionId));
    Responses.DeleteFlagResponse data = new Responses.DeleteFlagResponse();
    data.deleted = true;
    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> productosMaestro(String query, String categoriaId, String subcategoriaId,
                                                               String familiaId) {
    String q = lower(normalize(query));
    String categoria = normalize(categoriaId);
    String subcategoria = normalize(subcategoriaId);
    String familia = normalize(familiaId);

    List<CP_ProductoMaestro> data = db.productosMaestro.stream()
      .filter(item -> q == null || item.nombre.toLowerCase().contains(q) || item.marca.toLowerCase().contains(q))
      .filter(item -> categoria == null || item.categoriaId.equals(categoria))
      .filter(item -> subcategoria == null || item.subcategoriaId.equals(subcategoria))
      .filter(item -> familia == null || item.familiaId.equals(familia))
      .sorted(Comparator.comparing(item -> item.nombre))
      .collect(Collectors.toList());

    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> productosMaestroPaginado(String query,
                                                                      String categoriaId,
                                                                      String subcategoriaId,
                                                                      String familiaId,
                                                                      String excludeProductoMaestroIds,
                                                                      Integer page,
                                                                      Integer size) {
    String q = lower(normalize(query));
    String categoria = normalize(categoriaId);
    String subcategoria = normalize(subcategoriaId);
    String familia = normalize(familiaId);
    Set<String> excludedIds = splitCsv(excludeProductoMaestroIds).stream()
      .map(this::normalize)
      .filter(Objects::nonNull)
      .collect(Collectors.toSet());

    List<CP_ProductoMaestro> filtered = db.productosMaestro.stream()
      .filter(item -> q == null || item.nombre.toLowerCase().contains(q) || item.marca.toLowerCase().contains(q))
      .filter(item -> categoria == null || item.categoriaId.equals(categoria))
      .filter(item -> subcategoria == null || item.subcategoriaId.equals(subcategoria))
      .filter(item -> familia == null || item.familiaId.equals(familia))
      .filter(item -> !excludedIds.contains(item.id))
      .sorted(Comparator.comparing(item -> item.nombre))
      .collect(Collectors.toList());

    int safeSize = size == null ? 25 : Math.min(Math.max(size, 1), 100);
    int total = filtered.size();
    int totalPages = Math.max(1, (int) Math.ceil(total / (double) safeSize));
    int safePage = page == null ? 1 : Math.min(Math.max(page, 1), totalPages);
    int fromIndex = Math.min((safePage - 1) * safeSize, total);
    int toIndex = Math.min(fromIndex + safeSize, total);

    Map<String, Object> data = new LinkedHashMap<>();
    data.put("items", filtered.subList(fromIndex, toIndex));
    data.put("page", safePage);
    data.put("size", safeSize);
    data.put("total", total);
    data.put("totalPages", totalPages);
    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> productoMaestroDetalle(String productoMaestroId) {
    Map<String, Object> detalle = buildDetalleProductoMaestro(productoMaestroId);
    if (detalle == null) {
      throw new ApiException("PRODUCTO_MAESTRO_NOT_FOUND", "No existe el producto maestro.", 404);
    }
    return ApiResponses.ok(detalle);
  }

  public ResponseEntity<Map<String, Object>> createProductoMaestro(HttpServletRequest request,
                                                                    Requests.ProductoMaestroRequest body) {
    auth.requireRole(request, "admin");
    Requests.ProductoMaestroRequest payload = body == null ? new Requests.ProductoMaestroRequest() : body;

    if (!isUuid(normalize(payload.categoriaId)) || !isUuid(normalize(payload.subcategoriaId)) || !isUuid(normalize(payload.familiaId))
      || normalize(payload.nombre) == null || normalize(payload.nombre).length() < 2
      || normalize(payload.marca) == null || (payload.estado != null && !Arrays.asList("activo", "inactivo").contains(normalize(payload.estado)))) {
      throw new ApiException("PRODUCTO_MAESTRO_INVALID_PAYLOAD", "Payload invalido para crear producto maestro.", 400);
    }

    CP_ProductoMaestro created = new CP_ProductoMaestro();
    created.id = db.uuid();
    created.categoriaId = normalize(payload.categoriaId);
    created.subcategoriaId = normalize(payload.subcategoriaId);
    created.familiaId = normalize(payload.familiaId);
    created.nombre = normalize(payload.nombre);
    created.marca = normalize(payload.marca);
    created.descripcionCorta = normalize(payload.descripcionCorta) == null ? "" : normalize(payload.descripcionCorta);
    created.descripcionLarga = normalize(payload.descripcionLarga) == null ? "" : normalize(payload.descripcionLarga);
    created.imagenPrincipalUrl = normalize(payload.imagenPrincipalUrl) == null ? "" : normalize(payload.imagenPrincipalUrl);
    created.galeriaJson = payload.galeriaJson == null ? new ArrayList<>() : payload.galeriaJson;
    created.estado = normalize(payload.estado) == null ? "activo" : normalize(payload.estado);
    created.creadoEn = db.nowIso();

    db.productosMaestro.add(created);
    return ApiResponses.ok(created, HttpStatus.CREATED);
  }

  public ResponseEntity<Map<String, Object>> updateProductoMaestro(HttpServletRequest request, String productoMaestroId,
                                                                    Requests.ProductoMaestroRequest body) {
    auth.requireRole(request, "admin");
    Requests.ProductoMaestroRequest payload = body == null ? new Requests.ProductoMaestroRequest() : body;

    CP_ProductoMaestro target = db.productosMaestro.stream().filter(item -> item.id.equals(productoMaestroId)).findFirst().orElse(null);
    if (target == null) {
      throw new ApiException("PRODUCTO_MAESTRO_NOT_FOUND", "No existe el producto maestro.", 404);
    }

    if (payload.categoriaId != null) {
      if (!isUuid(normalize(payload.categoriaId))) {
        throw new ApiException("PRODUCTO_MAESTRO_INVALID_PAYLOAD", "Payload invalido para actualizar producto maestro.", 400);
      }
      target.categoriaId = normalize(payload.categoriaId);
    }
    if (payload.subcategoriaId != null) {
      if (!isUuid(normalize(payload.subcategoriaId))) {
        throw new ApiException("PRODUCTO_MAESTRO_INVALID_PAYLOAD", "Payload invalido para actualizar producto maestro.", 400);
      }
      target.subcategoriaId = normalize(payload.subcategoriaId);
    }
    if (payload.familiaId != null) {
      if (!isUuid(normalize(payload.familiaId))) {
        throw new ApiException("PRODUCTO_MAESTRO_INVALID_PAYLOAD", "Payload invalido para actualizar producto maestro.", 400);
      }
      target.familiaId = normalize(payload.familiaId);
    }
    if (payload.nombre != null) {
      String value = normalize(payload.nombre);
      if (value == null || value.length() < 2) {
        throw new ApiException("PRODUCTO_MAESTRO_INVALID_PAYLOAD", "Payload invalido para actualizar producto maestro.", 400);
      }
      target.nombre = value;
    }
    if (payload.marca != null) {
      String value = normalize(payload.marca);
      if (value == null) {
        throw new ApiException("PRODUCTO_MAESTRO_INVALID_PAYLOAD", "Payload invalido para actualizar producto maestro.", 400);
      }
      target.marca = value;
    }
    if (payload.descripcionCorta != null) target.descripcionCorta = normalize(payload.descripcionCorta);
    if (payload.descripcionLarga != null) target.descripcionLarga = normalize(payload.descripcionLarga);
    if (payload.imagenPrincipalUrl != null) target.imagenPrincipalUrl = normalize(payload.imagenPrincipalUrl);
    if (payload.galeriaJson != null) target.galeriaJson = payload.galeriaJson;
    if (payload.estado != null) {
      String value = normalize(payload.estado);
      if (!Arrays.asList("activo", "inactivo").contains(value)) {
        throw new ApiException("PRODUCTO_MAESTRO_INVALID_PAYLOAD", "Payload invalido para actualizar producto maestro.", 400);
      }
      target.estado = value;
    }

    return ApiResponses.ok(target);
  }

  public ResponseEntity<Map<String, Object>> putAtributosProducto(HttpServletRequest request, String productoMaestroId,
                                                                   List<Map<String, Object>> body) {
    auth.requireRole(request, "admin");

    List<Map<String, Object>> payload = body == null ? List.of() : body;
    validateAtributosPayload(payload, "PRODUCTO_MAESTRO_INVALID_ATTRIBUTES", "Payload invalido para atributos de producto.");

    boolean exists = db.productosMaestro.stream().anyMatch(item -> item.id.equals(productoMaestroId));
    if (!exists) {
      throw new ApiException("PRODUCTO_MAESTRO_NOT_FOUND", "No existe el producto maestro.", 404);
    }

    db.atributosProductoMaestro.removeIf(item -> item.productoMaestroId.equals(productoMaestroId));

    for (Map<String, Object> item : payload) {
      CP_AtributoProductoMaestro atr = new CP_AtributoProductoMaestro();
      atr.id = db.uuid();
      atr.productoMaestroId = productoMaestroId;
      atr.definicionAtributoId = requiredUuid(item, "definicionAtributoId", "PRODUCTO_MAESTRO_INVALID_ATTRIBUTES", "Payload invalido para atributos de producto.");
      atr.valorTexto = nullableString(item.get("valorTexto"));
      atr.valorNumero = nullableDouble(item.get("valorNumero"));
      atr.valorBooleano = nullableBoolean(item.get("valorBooleano"));
      atr.valorOpcion = nullableString(item.get("valorOpcion"));
      db.atributosProductoMaestro.add(atr);
    }

    List<CP_AtributoProductoMaestro> response = db.atributosProductoMaestro.stream()
      .filter(item -> item.productoMaestroId.equals(productoMaestroId))
      .collect(Collectors.toList());

    return ApiResponses.ok(response);
  }

  public ResponseEntity<Map<String, Object>> deleteProductoMaestro(HttpServletRequest request, String productoMaestroId) {
    auth.requireRole(request, "admin");

    boolean exists = db.productosMaestro.stream().anyMatch(item -> item.id.equals(productoMaestroId));
    if (!exists) {
      throw new ApiException("PRODUCTO_MAESTRO_NOT_FOUND", "No existe el producto maestro.", 404);
    }

    boolean inUse = db.productosFerreteria.stream().anyMatch(item -> item.productoMaestroId.equals(productoMaestroId))
      || db.solicitudesCreacionProducto.stream().anyMatch(item -> Objects.equals(item.productoMaestroSugeridoId, productoMaestroId));
    if (inUse) {
      throw new ApiException("PRODUCTO_MAESTRO_IN_USE", "El producto maestro tiene catalogos o solicitudes asociadas.", 409);
    }

    db.atributosProductoMaestro.removeIf(item -> item.productoMaestroId.equals(productoMaestroId));
    db.productosMaestro.removeIf(item -> item.id.equals(productoMaestroId));

    Responses.DeleteFlagResponse data = new Responses.DeleteFlagResponse();
    data.deleted = true;
    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> getFerreteriaByOwner(HttpServletRequest request, String usuarioDuenoId) {
    auth.requireAuth(request);
    CP_Ferreteria row = db.ferreterias.stream().filter(item -> item.usuarioDuenoId.equals(usuarioDuenoId)).findFirst().orElse(null);
    if (row == null) {
      throw new ApiException("FERRETERIA_NOT_FOUND", "No existe ferreteria para el usuario indicado.", 404);
    }
    return ApiResponses.ok(row);
  }

  public ResponseEntity<Map<String, Object>> getCatalogoFerreteria(HttpServletRequest request, String ferreteriaId,
                                                                    String query, String categoriaId,
                                                                    String subcategoriaId, String familiaId) {
    auth.requireAuth(request);

    String q = lower(normalize(query));
    String categoria = normalize(categoriaId);
    String subcategoria = normalize(subcategoriaId);
    String familia = normalize(familiaId);

    List<Map<String, Object>> rows = db.productosFerreteria.stream()
      .filter(item -> item.ferreteriaId.equals(ferreteriaId))
      .map(item -> buildCatalogRow(item.id))
      .filter(Objects::nonNull)
      .filter(item -> {
        CP_ProductoMaestro pm = (CP_ProductoMaestro) item.get("productoMaestro");
        String sku = asString(item.get("skuFerreteria")).toLowerCase();
        boolean textOk = q == null || pm.nombre.toLowerCase().contains(q) || pm.marca.toLowerCase().contains(q) || sku.contains(q);
        boolean categoryOk = categoria == null || pm.categoriaId.equals(categoria);
        boolean subcategoryOk = subcategoria == null || pm.subcategoriaId.equals(subcategoria);
        boolean familyOk = familia == null || pm.familiaId.equals(familia);
        return textOk && categoryOk && subcategoryOk && familyOk;
      })
      .sorted(Comparator.comparing(item -> ((CP_ProductoMaestro) item.get("productoMaestro")).nombre))
      .collect(Collectors.toList());

    return ApiResponses.ok(rows);
  }

  public ResponseEntity<Map<String, Object>> vincularCatalogo(HttpServletRequest request, String ferreteriaId,
                                                               Requests.VincularCatalogoRequest body) {
    auth.requireRole(request, "ferreteria", "admin");

    Requests.VincularCatalogoRequest payload = body == null ? new Requests.VincularCatalogoRequest() : body;
    String productoMaestroId = normalize(payload.productoMaestroId);
    String skuFerreteria = normalize(payload.skuFerreteria);
    String codigoBarras = nullableString(payload.codigoBarras);
    Double precio = payload.precio;
    Integer stock = payload.stock;

    if (productoMaestroId == null || !isUuid(productoMaestroId) || skuFerreteria == null || skuFerreteria.length() < 2
      || precio == null || precio <= 0 || stock == null || stock < 0) {
      throw new ApiException("CATALOGO_INVALID_PAYLOAD", "Payload invalido para vincular producto.", 400);
    }

    CP_Ferreteria ferreteria = db.ferreterias.stream().filter(item -> item.id.equals(ferreteriaId)).findFirst().orElse(null);
    if (ferreteria == null) {
      throw new ApiException("FERRETERIA_NOT_FOUND", "No existe la ferreteria indicada.", 404);
    }

    CP_ProductoMaestro productoMaestro = db.productosMaestro.stream().filter(item -> item.id.equals(productoMaestroId)).findFirst().orElse(null);
    if (productoMaestro == null) {
      throw new ApiException("PRODUCTO_MAESTRO_NOT_FOUND", "No existe el producto maestro indicado.", 404);
    }

    CP_ProductoFerreteria exists = db.productosFerreteria.stream()
      .filter(item -> item.ferreteriaId.equals(ferreteriaId) && item.productoMaestroId.equals(productoMaestro.id))
      .findFirst().orElse(null);
    if (exists != null) {
      throw new ApiException("CATALOGO_ALREADY_LINKED", "El producto ya esta vinculado en la ferreteria.", 409);
    }

    CP_ProductoFerreteria created = new CP_ProductoFerreteria();
    created.id = db.uuid();
    created.ferreteriaId = ferreteriaId;
    created.productoMaestroId = productoMaestro.id;
    created.skuFerreteria = skuFerreteria;
    created.codigoBarras = codigoBarras;
    created.precio = precio;
    created.stock = stock;
    created.activo = payload.activo == null || payload.activo;
    created.publicado = payload.publicado == null || payload.publicado;
    created.creadoEn = db.nowIso();
    created.actualizadoEn = db.nowIso();

    db.productosFerreteria.add(created);
    return ApiResponses.ok(buildCatalogRow(created.id), HttpStatus.CREATED);
  }

  public ResponseEntity<Map<String, Object>> updateCatalogoFerreteria(HttpServletRequest request, String ferreteriaId,
                                                                       String productoFerreteriaId,
                                                                       Requests.UpdateProductoFerreteriaRequest body) {
    auth.requireRole(request, "ferreteria", "admin");
    Requests.UpdateProductoFerreteriaRequest payload = body == null ? new Requests.UpdateProductoFerreteriaRequest() : body;

    CP_ProductoFerreteria target = db.productosFerreteria.stream()
      .filter(item -> item.id.equals(productoFerreteriaId) && item.ferreteriaId.equals(ferreteriaId))
      .findFirst()
      .orElse(null);

    if (target == null) {
      throw new ApiException("CATALOGO_NOT_FOUND", "No existe el producto en el catalogo de la ferreteria.", 404);
    }

    if (payload.skuFerreteria != null) {
      String value = normalize(payload.skuFerreteria);
      if (value == null || value.length() < 2) {
        throw new ApiException("CATALOGO_INVALID_PAYLOAD", "Payload invalido para actualizar catalogo de ferreteria.", 400);
      }
      target.skuFerreteria = value;
    }
    if (payload.codigoBarras != null) target.codigoBarras = nullableString(payload.codigoBarras);
    if (payload.precio != null) {
      if (payload.precio <= 0) {
        throw new ApiException("CATALOGO_INVALID_PAYLOAD", "Payload invalido para actualizar catalogo de ferreteria.", 400);
      }
      target.precio = payload.precio;
    }
    if (payload.stock != null) {
      if (payload.stock < 0) {
        throw new ApiException("CATALOGO_INVALID_PAYLOAD", "Payload invalido para actualizar catalogo de ferreteria.", 400);
      }
      target.stock = payload.stock;
    }
    if (payload.activo != null) target.activo = payload.activo;
    if (payload.publicado != null) target.publicado = payload.publicado;
    target.actualizadoEn = db.nowIso();

    return ApiResponses.ok(buildCatalogRow(target.id));
  }

  public ResponseEntity<Map<String, Object>> deleteCatalogoFerreteria(HttpServletRequest request, String ferreteriaId,
                                                                       String productoFerreteriaId) {
    auth.requireRole(request, "ferreteria", "admin");

    int index = -1;
    for (int i = 0; i < db.productosFerreteria.size(); i += 1) {
      CP_ProductoFerreteria item = db.productosFerreteria.get(i);
      if (item.id.equals(productoFerreteriaId) && item.ferreteriaId.equals(ferreteriaId)) {
        index = i;
        break;
      }
    }

    if (index < 0) {
      throw new ApiException("CATALOGO_NOT_FOUND", "No existe el producto en el catalogo de la ferreteria.", 404);
    }

    db.productosFerreteria.remove(index);
    Responses.DeleteFlagResponse data = new Responses.DeleteFlagResponse();
    data.deleted = true;
    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> createSolicitudCreacion(HttpServletRequest request, String ferreteriaId,
                                                                      Requests.SolicitudCreacionProductoRequest body) {
    auth.requireRole(request, "ferreteria", "admin");
    Requests.SolicitudCreacionProductoRequest payload = body == null
      ? new Requests.SolicitudCreacionProductoRequest()
      : body;

    String nombreProducto = normalize(payload.nombreProducto);
    String codigoBarras = normalize(payload.codigoBarras);

    if (nombreProducto == null || nombreProducto.length() < 3
      || codigoBarras == null || codigoBarras.length() < 8
      || payload.cantidadReferencia == null || payload.cantidadReferencia <= 0
      || payload.precioReferencia == null || payload.precioReferencia <= 0) {
      throw new ApiException("SOLICITUD_INVALID_PAYLOAD", "Payload invalido para solicitud de creacion.", 400);
    }

    CP_Ferreteria ferreteria = db.ferreterias.stream().filter(item -> item.id.equals(ferreteriaId)).findFirst().orElse(null);
    if (ferreteria == null) {
      throw new ApiException("FERRETERIA_NOT_FOUND", "No existe la ferreteria indicada.", 404);
    }

    String authUserId = auth.requireAuth(request);

    CP_SolicitudCreacionProducto created = new CP_SolicitudCreacionProducto();
    created.id = db.uuid();
    created.ferreteriaId = ferreteria.id;
    created.usuarioSolicitanteId = authUserId;
    created.usuarioAdminId = null;
    created.nombreProducto = nombreProducto;
    created.codigoBarras = codigoBarras;
    created.cantidadReferencia = payload.cantidadReferencia;
    created.precioReferencia = payload.precioReferencia;
    created.estado = "pendiente";
    created.productoMaestroSugeridoId = null;
    created.notasAdmin = "";
    created.fechaCreacion = db.nowIso();
    created.fechaResolucion = null;

    db.solicitudesCreacionProducto.add(created);
    return ApiResponses.ok(created, HttpStatus.CREATED);
  }

  public ResponseEntity<Map<String, Object>> getSolicitudesCreacion(HttpServletRequest request, String estado,
                                                                     String ferreteriaId) {
    auth.requireRole(request, "admin");

    String estadoFilter = normalize(estado);
    String ferreteriaFilter = normalize(ferreteriaId);

    List<CP_SolicitudCreacionProducto> data = db.solicitudesCreacionProducto.stream()
      .filter(item -> estadoFilter == null || item.estado.equals(estadoFilter))
      .filter(item -> ferreteriaFilter == null || item.ferreteriaId.equals(ferreteriaFilter))
      .sorted((a, b) -> safeString(b.fechaCreacion).compareTo(safeString(a.fechaCreacion)))
      .collect(Collectors.toList());

    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> resolverSolicitudCreacion(HttpServletRequest request, String solicitudId,
                                                                        Requests.ResolverSolicitudCreacionRequest body) {
    auth.requireRole(request, "admin");
    Requests.ResolverSolicitudCreacionRequest payload = body == null
      ? new Requests.ResolverSolicitudCreacionRequest()
      : body;

    String accion = normalize(payload.accion);
    if (accion == null || (!"aprobar".equals(accion) && !"rechazar".equals(accion))) {
      throw new ApiException("SOLICITUD_INVALID_PAYLOAD", "Payload invalido para resolver solicitud.", 400);
    }

    CP_SolicitudCreacionProducto target = db.solicitudesCreacionProducto.stream()
      .filter(item -> item.id.equals(solicitudId))
      .findFirst()
      .orElse(null);

    if (target == null) {
      throw new ApiException("SOLICITUD_NOT_FOUND", "No existe la solicitud indicada.", 404);
    }

    if (!"pendiente".equals(target.estado)) {
      throw new ApiException("SOLICITUD_ALREADY_RESOLVED", "La solicitud ya fue resuelta.", 409);
    }

    target.estado = "aprobar".equals(accion) ? "aprobada" : "rechazada";
    target.usuarioAdminId = auth.requireAuth(request);
    target.productoMaestroSugeridoId = isUuid(normalize(payload.productoMaestroSugeridoId))
      ? normalize(payload.productoMaestroSugeridoId)
      : null;
    target.notasAdmin = normalize(payload.notaAdmin) == null ? "" : normalize(payload.notaAdmin);
    target.fechaResolucion = db.nowIso();

    return ApiResponses.ok(target);
  }

  public ResponseEntity<Map<String, Object>> busqueda(String query, String categoriaId, String subcategoriaId,
                                                       String familiaId, String sort) {
    String q = lower(normalize(query));
    String categoria = normalize(categoriaId);
    String subcategoria = normalize(subcategoriaId);
    String familia = normalize(familiaId);
    String sortValue = normalize(sort) == null ? "precio" : normalize(sort);

    List<Map<String, Object>> rows = toSearchRows().stream()
      .filter(item -> q == null || asString(item.get("productName")).toLowerCase().contains(q) || asString(item.get("sku")).toLowerCase().contains(q))
      .filter(item -> categoria == null || categoria.equals(item.get("categoryId")))
      .filter(item -> subcategoria == null || subcategoria.equals(item.get("subcategoryId")))
      .filter(item -> familia == null || familia.equals(item.get("familyId")))
      .collect(Collectors.toList());

    rows.sort((a, b) -> {
      if ("cercania".equals(sortValue)) return Double.compare(asDouble(a.get("distanceKm")), asDouble(b.get("distanceKm")));
      if ("balance".equals(sortValue)) return Double.compare(asDouble(a.get("balanceScore")), asDouble(b.get("balanceScore")));
      return Double.compare(asDouble(a.get("price")), asDouble(b.get("price")));
    });

    return ApiResponses.ok(rows);
  }

  public ResponseEntity<Map<String, Object>> productosOpciones(String categoriaId, String subcategoriaId,
                                                                String familiaId) {
    String categoria = normalize(categoriaId);
    String subcategoria = normalize(subcategoriaId);
    String familia = normalize(familiaId);

    List<String> values = toSearchRows().stream()
      .filter(item -> categoria == null || categoria.equals(item.get("categoryId")))
      .filter(item -> subcategoria == null || subcategoria.equals(item.get("subcategoryId")))
      .filter(item -> familia == null || familia.equals(item.get("familyId")))
      .map(item -> asString(item.get("productName")))
      .distinct()
      .sorted()
      .collect(Collectors.toList());

    return ApiResponses.ok(values);
  }

  public ResponseEntity<Map<String, Object>> productosPorFamilia(String familiaId, String search) {
    String familia = normalize(familiaId);
    String searchValue = lower(normalize(search));

    List<Map<String, Object>> rows = toSearchRows().stream()
      .filter(item -> familia.equals(item.get("familyId")))
      .filter(item -> searchValue == null || asString(item.get("productName")).toLowerCase().contains(searchValue))
      .collect(Collectors.toList());

    Map<String, Map<String, Object>> grouped = new LinkedHashMap<>();
    for (Map<String, Object> row : rows) {
      String productName = asString(row.get("productName"));
      Map<String, Object> current = grouped.get(productName);
      if (current == null) {
        current = new LinkedHashMap<>();
        current.put("productName", productName);
        current.put("minPrice", asDouble(row.get("price")));
        current.put("maxPrice", asDouble(row.get("price")));
        current.put("sellers", new ArrayList<String>());
        grouped.put(productName, current);
      }
      current.put("minPrice", Math.min(asDouble(current.get("minPrice")), asDouble(row.get("price"))));
      current.put("maxPrice", Math.max(asDouble(current.get("maxPrice")), asDouble(row.get("price"))));
      @SuppressWarnings("unchecked")
      List<String> sellers = (List<String>) current.get("sellers");
      if (!sellers.contains(asString(row.get("storeName")))) {
        sellers.add(asString(row.get("storeName")));
      }
    }

    List<Map<String, Object>> response = grouped.values().stream().map(item -> {
      Map<String, Object> out = new LinkedHashMap<>();
      out.put("productName", item.get("productName"));
      out.put("minPrice", item.get("minPrice"));
      out.put("maxPrice", item.get("maxPrice"));
      @SuppressWarnings("unchecked")
      List<String> sellers = (List<String>) item.get("sellers");
      out.put("storeCount", sellers.size());
      out.put("sellers", sellers);
      return out;
    }).collect(Collectors.toList());

    return ApiResponses.ok(response);
  }

  public ResponseEntity<Map<String, Object>> productosPopulares(String search, String limit) {
    String searchValue = lower(normalize(search));
    int limitValue = parseInt(limit, 12);

    Map<String, Map<String, Object>> grouped = new LinkedHashMap<>();
    for (Map<String, Object> row : toSearchRows()) {
      String productName = asString(row.get("productName"));
      if (searchValue != null && !productName.toLowerCase().contains(searchValue)) {
        continue;
      }
      Map<String, Object> current = grouped.get(productName);
      if (current == null) {
        current = new LinkedHashMap<>();
        current.put("productName", productName);
        current.put("score", 0.0);
        current.put("minPrice", asDouble(row.get("price")));
        current.put("maxPrice", asDouble(row.get("price")));
        current.put("sellers", new ArrayList<String>());
        grouped.put(productName, current);
      }
      current.put("score", asDouble(current.get("score")) + asDouble(row.get("stock")));
      current.put("minPrice", Math.min(asDouble(current.get("minPrice")), asDouble(row.get("price"))));
      current.put("maxPrice", Math.max(asDouble(current.get("maxPrice")), asDouble(row.get("price"))));
      @SuppressWarnings("unchecked")
      List<String> sellers = (List<String>) current.get("sellers");
      if (!sellers.contains(asString(row.get("storeName")))) {
        sellers.add(asString(row.get("storeName")));
      }
    }

    List<Map<String, Object>> response = grouped.values().stream()
      .sorted((a, b) -> Double.compare(asDouble(b.get("score")), asDouble(a.get("score"))))
      .limit(Math.max(1, limitValue))
      .map(item -> {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("productName", item.get("productName"));
        out.put("minPrice", item.get("minPrice"));
        out.put("maxPrice", item.get("maxPrice"));
        @SuppressWarnings("unchecked")
        List<String> sellers = (List<String>) item.get("sellers");
        out.put("storeCount", sellers.size());
        out.put("sellers", sellers);
        return out;
      })
      .collect(Collectors.toList());

    return ApiResponses.ok(response);
  }

  public ResponseEntity<Map<String, Object>> productoDetalle(String producto) {
    String product = lower(normalize(producto));
    List<Map<String, Object>> rows = toSearchRows().stream()
      .filter(item -> asString(item.get("productName")).toLowerCase().equals(product))
      .collect(Collectors.toList());

    if (rows.isEmpty()) {
      throw new ApiException("PRODUCTO_NOT_FOUND", "No se encontro el producto solicitado.", 404);
    }

    String productoMaestroId = asString(rows.get(0).get("productoMaestroId"));
    CP_ProductoMaestro pm = db.productosMaestro.stream().filter(item -> item.id.equals(productoMaestroId)).findFirst().orElse(null);
    if (pm == null) {
      throw new ApiException("PRODUCTO_NOT_FOUND", "No se encontro el producto solicitado.", 404);
    }

    List<Map<String, Object>> stores = rows.stream().map(row -> {
      Map<String, Object> s = new LinkedHashMap<>();
      s.put("storeName", row.get("storeName"));
      s.put("price", row.get("price"));
      s.put("distanceKm", row.get("distanceKm"));
      s.put("stock", row.get("stock"));
      s.put("sku", row.get("sku"));
      s.put("productoFerreteriaId", row.get("productoFerreteriaId"));
      return s;
    }).sorted(Comparator.comparingDouble(item -> asDouble(item.get("price")))).collect(Collectors.toList());

    Map<String, Object> data = new LinkedHashMap<>();
    data.put("productoMaestro", pm);
    data.put("atributosProducto", db.atributosProductoMaestro.stream().filter(item -> item.productoMaestroId.equals(pm.id)).collect(Collectors.toList()));
    data.put("stores", stores);
    data.put("minPrice", stores.isEmpty() ? 0 : asDouble(stores.get(0).get("price")));
    data.put("maxPrice", stores.isEmpty() ? 0 : asDouble(stores.get(stores.size() - 1).get("price")));

    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> mejorOferta(String producto) {
    String product = lower(normalize(producto));
    List<Map<String, Object>> rows = toSearchRows().stream()
      .filter(item -> asString(item.get("productName")).toLowerCase().equals(product))
      .sorted((a, b) -> {
        int price = Double.compare(asDouble(a.get("price")), asDouble(b.get("price")));
        if (price != 0) return price;
        return Double.compare(asDouble(a.get("distanceKm")), asDouble(b.get("distanceKm")));
      })
      .collect(Collectors.toList());

    if (rows.isEmpty()) {
      return ApiResponses.ok(null);
    }

    Map<String, Object> best = new LinkedHashMap<>();
    best.put("storeName", rows.get(0).get("storeName"));
    best.put("price", rows.get(0).get("price"));
    best.put("sku", rows.get(0).get("sku"));
    best.put("productoFerreteriaId", rows.get(0).get("productoFerreteriaId"));
    return ApiResponses.ok(best);
  }

  public ResponseEntity<Map<String, Object>> proyectosMaestro(HttpServletRequest request, String maestroId) {
    requireMaestroAccess(request, maestroId);

    List<Map<String, Object>> data = db.proyectos.stream()
      .filter(item -> Objects.equals(item.usuarioMaestroId, maestroId))
      .map(this::buildProjectSummary)
      .sorted((a, b) -> asString(b.get("createdAt")).compareTo(asString(a.get("createdAt"))))
      .collect(Collectors.toList());

    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> createProyectoMaestro(HttpServletRequest request, String maestroId,
                                                                   Requests.ProyectoRequest body) {
    requireMaestroAccess(request, maestroId);
    Requests.ProyectoRequest payload = body == null ? new Requests.ProyectoRequest() : body;

    String nombre = normalize(payload.nombre);
    if (nombre == null) {
      throw new ApiException("PROYECTO_INVALID_PAYLOAD", "Payload invalido para crear proyecto.", 400);
    }

    List<Requests.ProjectItemRequest> items = sanitizeProjectItems(payload.items, "PROYECTO_INVALID_PAYLOAD",
      "Payload invalido para crear proyecto.");

    CP_Proyecto created = new CP_Proyecto();
    created.id = db.uuid();
    created.usuarioMaestroId = maestroId;
    created.nombre = nombre;
    created.direccionObra = normalize(payload.direccionObra) == null ? "" : normalize(payload.direccionObra);
    created.creadoEn = db.nowIso();
    db.proyectos.add(0, created);

    replaceProjectItems(created.id, items);
    return ApiResponses.ok(buildProjectSummary(created), HttpStatus.CREATED);
  }

  public ResponseEntity<Map<String, Object>> proyectoMaestroDetalle(HttpServletRequest request, String maestroId,
                                                                    String proyectoId) {
    requireMaestroAccess(request, maestroId);
    return ApiResponses.ok(buildProjectSummary(requireProyecto(maestroId, proyectoId)));
  }

  public ResponseEntity<Map<String, Object>> updateProyectoMaestro(HttpServletRequest request, String maestroId,
                                                                   String proyectoId, Requests.ProyectoRequest body) {
    requireMaestroAccess(request, maestroId);
    Requests.ProyectoRequest payload = body == null ? new Requests.ProyectoRequest() : body;
    CP_Proyecto proyecto = requireProyecto(maestroId, proyectoId);

    String nombre = normalize(payload.nombre);
    if (nombre == null) {
      throw new ApiException("PROYECTO_INVALID_PAYLOAD", "Payload invalido para actualizar proyecto.", 400);
    }

    proyecto.nombre = nombre;
    proyecto.direccionObra = normalize(payload.direccionObra) == null ? "" : normalize(payload.direccionObra);
    if (payload.items != null) {
      replaceProjectItems(proyecto.id, sanitizeProjectItems(payload.items, "PROYECTO_INVALID_PAYLOAD",
        "Payload invalido para actualizar proyecto."));
    }

    return ApiResponses.ok(buildProjectSummary(proyecto));
  }

  public ResponseEntity<Map<String, Object>> updateProyectoEstado(HttpServletRequest request, String maestroId,
                                                                  String proyectoId, Requests.EstadoCotizacionRequest body) {
    requireMaestroAccess(request, maestroId);
    CP_Proyecto proyecto = requireProyecto(maestroId, proyectoId);
    Requests.EstadoCotizacionRequest payload = body == null ? new Requests.EstadoCotizacionRequest() : body;
    String estado = normalize(payload.estado);
    if (!Arrays.asList("pendiente", "aceptada", "rechazada").contains(estado)) {
      throw new ApiException("COTIZACION_INVALID_STATUS", "Payload invalido para estado de cotizacion.", 400);
    }

    CP_Cotizacion cotizacion = latestQuotationForProject(proyecto.id);
    Map<String, Object> quotation = buildQuotationFromProjectItems(listProjectItems(proyecto.id));
    String now = db.nowIso();

    if (cotizacion == null) {
      cotizacion = new CP_Cotizacion();
      cotizacion.id = db.uuid();
      cotizacion.proyectoId = proyecto.id;
      cotizacion.usuarioMaestroId = maestroId;
      cotizacion.creadaEn = now;
      db.cotizaciones.add(0, cotizacion);
    }

    cotizacion.estado = estado;
    cotizacion.total = asDouble(quotation.get("optimalTotal"));
    cotizacion.ahorroEstimado = asDouble(quotation.get("mixedSaving"));
    cotizacion.actualizadaEn = now;

    String cotizacionId = cotizacion.id;
    db.itemsCotizacion.removeIf(item -> Objects.equals(item.cotizacionId, cotizacionId));
    for (Map<String, Object> line : castMapList(quotation.get("lines"))) {
      String productoFerreteriaId = nullableString(line.get("productoFerreteriaId"));
      if (productoFerreteriaId == null) {
        continue;
      }

      CP_ItemCotizacion item = new CP_ItemCotizacion();
      item.id = db.uuid();
      item.cotizacionId = cotizacionId;
      item.productoFerreteriaId = productoFerreteriaId;
      item.cantidad = optionalInt(line, "quantity");
      item.precioUnitarioSnapshot = asDouble(line.get("unitPrice"));
      item.subtotal = asDouble(line.get("subtotal"));
      db.itemsCotizacion.add(item);
    }

    return ApiResponses.ok(buildProjectSummary(proyecto));
  }

  public ResponseEntity<Map<String, Object>> deleteProyectoMaestro(HttpServletRequest request, String maestroId,
                                                                   String proyectoId) {
    requireMaestroAccess(request, maestroId);
    CP_Proyecto proyecto = requireProyecto(maestroId, proyectoId);
    deleteProjectData(proyecto.id);
    db.proyectos.removeIf(item -> Objects.equals(item.id, proyecto.id));

    Map<String, Object> data = new LinkedHashMap<>();
    data.put("deleted", true);
    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> addItemProyectoMaestro(HttpServletRequest request, String maestroId,
                                                                    String proyectoId, Requests.ProjectItemRequest body) {
    requireMaestroAccess(request, maestroId);
    CP_Proyecto proyecto = requireProyecto(maestroId, proyectoId);
    Requests.ProjectItemRequest payload = body == null ? new Requests.ProjectItemRequest() : body;

    String productName = normalize(payload.productName);
    Integer quantity = payload.quantity;
    if (productName == null || quantity == null || quantity <= 0) {
      throw new ApiException("PROYECTO_ITEM_INVALID_PAYLOAD", "Payload invalido para agregar item a proyecto.", 400);
    }

    CP_ProyectoItem item = new CP_ProyectoItem();
    item.id = db.uuid();
    item.proyectoId = proyecto.id;
    item.productName = productName;
    item.quantity = quantity;
    item.creadoEn = db.nowIso();
    db.proyectoItems.add(item);

    return ApiResponses.ok(buildProjectSummary(proyecto), HttpStatus.CREATED);
  }

  public ResponseEntity<Map<String, Object>> maestroResumen(HttpServletRequest request, String maestroId) {
    requireMaestroAccess(request, maestroId);

    List<Map<String, Object>> projects = db.proyectos.stream()
      .filter(item -> Objects.equals(item.usuarioMaestroId, maestroId))
      .map(this::buildProjectSummary)
      .collect(Collectors.toList());

    Map<String, Long> topSearchCount = db.proyectoItems.stream()
      .filter(item -> {
        CP_Proyecto proyecto = db.proyectos.stream()
          .filter(project -> Objects.equals(project.id, item.proyectoId))
          .findFirst()
          .orElse(null);
        return proyecto != null && Objects.equals(proyecto.usuarioMaestroId, maestroId);
      })
      .collect(Collectors.groupingBy(item -> item.productName, LinkedHashMap::new, Collectors.counting()));

    List<String> topSearches = topSearchCount.entrySet().stream()
      .sorted((left, right) -> Long.compare(right.getValue(), left.getValue()))
      .map(Map.Entry::getKey)
      .limit(5)
      .collect(Collectors.toList());

    Map<String, Object> data = new LinkedHashMap<>();
    data.put("activeProjects", projects.stream().filter(item -> "pendiente".equals(asString(item.get("status")))).count());
    data.put("estimatedSaving", projects.stream().mapToDouble(item -> asDouble(item.get("saving"))).sum());
    data.put("topSearches", topSearches.isEmpty() ? List.of("Cemento", "Tornillo", "Cortina Blackout") : topSearches);
    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> ferreteriaResumen(HttpServletRequest request, String ferreteriaId) {
    auth.requireAuth(request);

    Map<String, Object> metrics = toFerreteriaMvpMetrics(ferreteriaId);
    Map<String, Object> data = new LinkedHashMap<>();
    data.put("totalProducts", metrics.get("publishedProducts"));
    data.put("lowStock", metrics.get("lowStockProducts"));
    data.put("avgPrice", metrics.get("avgPricePublished"));
    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> ferreteriaMetricasMvp(HttpServletRequest request, String ferreteriaId) {
    auth.requireAuth(request);

    CP_Ferreteria ferreteria = db.ferreterias.stream().filter(item -> item.id.equals(ferreteriaId)).findFirst().orElse(null);
    if (ferreteria == null) {
      throw new ApiException("FERRETERIA_NOT_FOUND", "No existe la ferreteria indicada.", 404);
    }

    return ApiResponses.ok(toFerreteriaMvpMetrics(ferreteria.id));
  }

  public ResponseEntity<Map<String, Object>> ferreteriaMetricas(HttpServletRequest request, String ferreteriaId) {
    auth.requireAuth(request);

    CP_Ferreteria ferreteria = db.ferreterias.stream().filter(item -> item.id.equals(ferreteriaId)).findFirst().orElse(null);
    if (ferreteria == null) {
      throw new ApiException("FERRETERIA_NOT_FOUND", "No existe la ferreteria indicada.", 404);
    }

    List<CP_ProductoFerreteria> productos = db.productosFerreteria.stream()
      .filter(item -> item.ferreteriaId.equals(ferreteria.id) && item.activo)
      .collect(Collectors.toList());

    double inventoryValue = productos.stream().mapToDouble(item -> item.precio * item.stock).sum();
    double avgStockPerProduct = productos.isEmpty() ? 0 : round1(productos.stream().mapToInt(item -> item.stock).average().orElse(0));

    Map<String, Object> data = new LinkedHashMap<>(toFerreteriaMvpMetrics(ferreteria.id));
    data.put("views", productos.size() * 55);
    data.put("clicks", productos.size() * 11);
    data.put("ctrPercent", productos.isEmpty() ? 0 : 20);
    data.put("inventoryValue", inventoryValue);
    data.put("avgStockPerProduct", avgStockPerProduct);
    data.put("quoteRequestsEstimate", Math.max(1, Math.round(productos.size() * 0.8)));
    data.put("topProducts", productos.stream().limit(5).map(item -> {
      CP_ProductoMaestro pm = db.productosMaestro.stream().filter(p -> p.id.equals(item.productoMaestroId)).findFirst().orElse(null);
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("name", pm == null ? "Producto" : pm.nombre);
      row.put("views", 120);
      row.put("clicks", 18);
      row.put("ctrPercent", 15);
      row.put("stock", item.stock);
      row.put("price", item.precio);
      row.put("potentialRevenue", item.stock * item.precio);
      return row;
    }).collect(Collectors.toList()));

    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> planMaestro(HttpServletRequest request, String codigo) {
    auth.requireAuth(request);

    Map<String, Object> data = maestroPlanCapabilities().get(normalize(codigo));
    if (data == null) {
      throw new ApiException("PLAN_NOT_FOUND", "No existe el plan indicado.", 404);
    }
    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> planFerreteria(HttpServletRequest request, String codigo) {
    auth.requireAuth(request);

    Map<String, Object> data = ferreteriaPlanCapabilities().get(normalize(codigo));
    if (data == null) {
      throw new ApiException("PLAN_NOT_FOUND", "No existe el plan indicado.", 404);
    }
    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> capacidadCotizaciones(HttpServletRequest request, String maestroId,
                                                                    String plan) {
    CP_Usuario user = requireMaestroAccess(request, maestroId);

    String planKey = normalize(plan) == null ? user.planSuscripcion : normalize(plan);
    Map<String, Object> capabilities = maestroPlanCapabilities().getOrDefault(planKey, maestroPlanCapabilities().get("basico"));

    Integer limit = (Integer) capabilities.get("maxPendingQuotations");
    long pendingCount = db.proyectos.stream()
      .filter(item -> Objects.equals(item.usuarioMaestroId, maestroId))
      .map(this::buildProjectSummary)
      .filter(item -> "pendiente".equals(asString(item.get("status"))))
      .count();

    Map<String, Object> data = new LinkedHashMap<>();
    if (limit != null && pendingCount >= limit) {
      data.put("allowed", false);
      data.put("pendingCount", pendingCount);
      data.put("limit", limit);
      data.put("remaining", 0);
      data.put("message", "Tu " + capabilities.get("label") + " permite " + limit + " cotizacion(es) pendiente(s).");
      return ApiResponses.ok(data);
    }

    data.put("allowed", true);
    data.put("pendingCount", pendingCount);
    data.put("limit", limit);
    data.put("remaining", limit == null ? null : Math.max(0, limit - (int) pendingCount));
    data.put("message", "");
    return ApiResponses.ok(data);
  }

  public ResponseEntity<Map<String, Object>> capacidadCatalogo(HttpServletRequest request, String ferreteriaId,
                                                                String plan) {
    auth.requireAuth(request);

    CP_Ferreteria ferreteria = db.ferreterias.stream().filter(item -> item.id.equals(ferreteriaId)).findFirst().orElse(null);
    if (ferreteria == null) {
      throw new ApiException("FERRETERIA_NOT_FOUND", "No existe la ferreteria indicada.", 404);
    }

    CP_Usuario owner = db.usuarios.stream().filter(item -> item.id.equals(ferreteria.usuarioDuenoId)).findFirst().orElse(null);
    String planKey = normalize(plan) == null ? (owner == null ? "basico" : owner.planSuscripcion) : normalize(plan);
    Map<String, Object> capabilities = ferreteriaPlanCapabilities().getOrDefault(planKey, ferreteriaPlanCapabilities().get("basico"));

    long currentCount = db.productosFerreteria.stream().filter(item -> item.ferreteriaId.equals(ferreteria.id)).count();
    Integer limit = (Integer) capabilities.get("maxCatalogProducts");

    Map<String, Object> data = new LinkedHashMap<>();
    if (limit != null && currentCount >= limit) {
      data.put("allowed", false);
      data.put("currentCount", currentCount);
      data.put("limit", limit);
      data.put("message", "Tu " + capabilities.get("label") + " permite hasta " + limit + " productos en catalogo.");
      return ApiResponses.ok(data);
    }

    data.put("allowed", true);
    data.put("currentCount", currentCount);
    data.put("limit", limit);
    data.put("message", "");
    return ApiResponses.ok(data);
  }

  private Responses.AuthUserResponse toAuthUserResponse(String userId) {
    CP_Usuario user = findUser(userId);
    if (user == null) {
      return null;
    }

    CP_Ferreteria ferreteria = db.ferreterias.stream().filter(item -> item.usuarioDuenoId.equals(user.id)).findFirst().orElse(null);

    Responses.AuthUserResponse output = new Responses.AuthUserResponse();
    output.id = user.id;
    output.rol = user.rol;
    output.nombre = user.nombre;
    output.correo = user.correo;
    output.telefono = user.telefono;
    output.telefonoSecundario = user.telefonoSecundario;
    output.ciudad = user.ciudad;
    output.comuna = user.comuna;
    output.region = user.region;
    output.direccion = user.direccion;
    output.planSuscripcion = user.planSuscripcion;
    output.estadoCuenta = user.estadoCuenta;
    output.creadoEn = user.creadoEn;
    output.ferreteriaId = ferreteria == null ? null : ferreteria.id;
    output.nombreComercial = normalize(user.nombreComercial) != null
      ? user.nombreComercial
      : (ferreteria == null ? null : ferreteria.nombreComercial);
    output.rut = normalize(user.rut) != null ? user.rut : (ferreteria == null ? null : ferreteria.rut);
    output.contactoEmergenciaNombre = user.contactoEmergenciaNombre;
    output.contactoEmergenciaTelefono = user.contactoEmergenciaTelefono;
    output.especialidad = user.especialidad;
    output.anosExperiencia = user.anosExperiencia;
    output.metodoContactoPreferido = user.metodoContactoPreferido;
    return output;
  }

  private CP_Usuario requireMaestroAccess(HttpServletRequest request, String maestroId) {
    CP_Usuario current = auth.requireRole(request, "maestro", "admin");
    if ("admin".equals(current.rol)) {
      CP_Usuario maestro = findUser(maestroId);
      if (maestro == null || !"maestro".equals(maestro.rol)) {
        throw new ApiException("MAESTRO_NOT_FOUND", "No existe el maestro indicado.", 404);
      }
      return maestro;
    }

    if (!Objects.equals(current.id, maestroId)) {
      throw new ApiException("AUTH_FORBIDDEN", "No tienes permisos para esta accion.", 403);
    }
    return current;
  }

  private CP_Proyecto requireProyecto(String maestroId, String proyectoId) {
    CP_Proyecto proyecto = db.proyectos.stream()
      .filter(item -> Objects.equals(item.id, proyectoId) && Objects.equals(item.usuarioMaestroId, maestroId))
      .findFirst()
      .orElse(null);
    if (proyecto == null) {
      throw new ApiException("PROYECTO_NOT_FOUND", "No existe el proyecto indicado.", 404);
    }
    return proyecto;
  }

  private List<Requests.ProjectItemRequest> sanitizeProjectItems(List<Requests.ProjectItemRequest> items, String errorCode,
                                                                 String errorMessage) {
    if (items == null) {
      return new ArrayList<>();
    }

    List<Requests.ProjectItemRequest> output = new ArrayList<>();
    for (Requests.ProjectItemRequest item : items) {
      String productName = normalize(item == null ? null : item.productName);
      Integer quantity = item == null ? null : item.quantity;
      if (productName == null || quantity == null || quantity <= 0) {
        throw new ApiException(errorCode, errorMessage, 400);
      }

      Requests.ProjectItemRequest normalized = new Requests.ProjectItemRequest();
      normalized.productName = productName;
      normalized.quantity = quantity;
      output.add(normalized);
    }
    return output;
  }

  private void replaceProjectItems(String proyectoId, List<Requests.ProjectItemRequest> items) {
    db.proyectoItems.removeIf(item -> Objects.equals(item.proyectoId, proyectoId));
    for (Requests.ProjectItemRequest item : items) {
      CP_ProyectoItem created = new CP_ProyectoItem();
      created.id = db.uuid();
      created.proyectoId = proyectoId;
      created.productName = item.productName;
      created.quantity = item.quantity == null ? 0 : item.quantity;
      created.creadoEn = db.nowIso();
      db.proyectoItems.add(created);
    }
  }

  private List<CP_ProyectoItem> listProjectItems(String proyectoId) {
    return db.proyectoItems.stream()
      .filter(item -> Objects.equals(item.proyectoId, proyectoId))
      .collect(Collectors.toList());
  }

  private CP_Cotizacion latestQuotationForProject(String proyectoId) {
    return db.cotizaciones.stream()
      .filter(item -> Objects.equals(item.proyectoId, proyectoId))
      .sorted((a, b) -> asString(b.actualizadaEn).compareTo(asString(a.actualizadaEn)))
      .findFirst()
      .orElse(null);
  }

  private Map<String, Object> buildProjectSummary(CP_Proyecto proyecto) {
    List<CP_ProyectoItem> items = listProjectItems(proyecto.id);
    List<Map<String, Object>> itemRows = items.stream().map(item -> {
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("productName", item.productName);
      row.put("quantity", item.quantity);
      return row;
    }).collect(Collectors.toList());

    CP_Cotizacion latestQuotation = latestQuotationForProject(proyecto.id);
    Map<String, Object> quotation = buildQuotationFromProjectItems(items);

    Map<String, Object> data = new LinkedHashMap<>();
    data.put("id", proyecto.id);
    data.put("name", proyecto.nombre);
    data.put("address", proyecto.direccionObra == null ? "" : proyecto.direccionObra);
    data.put("createdAt", proyecto.creadoEn);
    data.put("status", latestQuotation == null ? "pendiente" : latestQuotation.estado);
    data.put("statusUpdatedAt", latestQuotation == null ? proyecto.creadoEn : latestQuotation.actualizadaEn);
    data.put("items", itemRows);
    data.put("totalOptimal", latestQuotation == null ? asDouble(quotation.get("optimalTotal")) : latestQuotation.total);
    data.put("saving", latestQuotation == null ? asDouble(quotation.get("mixedSaving")) : latestQuotation.ahorroEstimado);
    return data;
  }

  private Map<String, Object> buildQuotationFromProjectItems(List<CP_ProyectoItem> items) {
    List<Map<String, Object>> searchRows = toSearchRows();
    List<Map<String, Object>> lines = new ArrayList<>();

    for (CP_ProyectoItem item : items) {
      List<Map<String, Object>> candidates = searchRows.stream()
        .filter(row -> asString(row.get("productName")).equalsIgnoreCase(item.productName))
        .sorted(Comparator.comparingDouble(row -> asDouble(row.get("price"))))
        .collect(Collectors.toList());

      Map<String, Object> best = candidates.isEmpty() ? null : candidates.get(0);
      Map<String, Object> line = new LinkedHashMap<>();
      line.put("productName", item.productName);
      line.put("quantity", item.quantity);
      line.put("bestStoreName", best == null ? "Sin datos" : asString(best.get("storeName")));
      line.put("unitPrice", best == null ? 0 : asDouble(best.get("price")));
      line.put("subtotal", (best == null ? 0 : asDouble(best.get("price"))) * item.quantity);
      line.put("productoFerreteriaId", best == null ? null : nullableString(best.get("productoFerreteriaId")));
      lines.add(line);
    }

    Map<String, Double> totalsMap = new LinkedHashMap<>();
    for (Map<String, Object> line : lines) {
      String storeName = asString(line.get("bestStoreName"));
      totalsMap.put(storeName, (totalsMap.get(storeName) == null ? 0 : totalsMap.get(storeName)) + asDouble(line.get("subtotal")));
    }

    List<Map<String, Object>> totalsByStore = totalsMap.entrySet().stream().map(entry -> {
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("storeName", entry.getKey());
      row.put("total", entry.getValue());
      return row;
    }).collect(Collectors.toList());

    Map<String, Object> bestStore = totalsByStore.stream()
      .sorted(Comparator.comparingDouble(row -> asDouble(row.get("total"))))
      .findFirst()
      .orElseGet(() -> {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("storeName", "Sin datos");
        row.put("total", 0);
        return row;
      });

    Map<String, Object> data = new LinkedHashMap<>();
    data.put("lines", lines);
    data.put("totalsByStore", totalsByStore);
    data.put("bestStore", bestStore);
    data.put("optimalTotal", lines.stream().mapToDouble(row -> asDouble(row.get("subtotal"))).sum());
    data.put("mixedSaving", 0);
    return data;
  }

  private void deleteProjectData(String proyectoId) {
    db.proyectoItems.removeIf(item -> Objects.equals(item.proyectoId, proyectoId));

    List<String> cotizacionIds = db.cotizaciones.stream()
      .filter(item -> Objects.equals(item.proyectoId, proyectoId))
      .map(item -> item.id)
      .collect(Collectors.toList());

    if (!cotizacionIds.isEmpty()) {
      db.itemsCotizacion.removeIf(item -> cotizacionIds.contains(item.cotizacionId));
    }
    db.cotizaciones.removeIf(item -> Objects.equals(item.proyectoId, proyectoId));
  }

  private CP_Usuario findUser(String userId) {
    return db.usuarios.stream().filter(item -> item.id.equals(userId)).findFirst().orElse(null);
  }

  private CP_Usuario findUserByEmail(String correo) {
    return db.usuarios.stream().filter(item -> item.correo.equalsIgnoreCase(correo)).findFirst().orElse(null);
  }

  private CP_Usuario findUserByCredentials(String correo, String password) {
    CP_Usuario user = findOrLoadUserByEmail(correo);
    if (user == null) {
      return null;
    }
    return Objects.equals(user.passwordHash, password) ? user : null;
  }

  private CP_Usuario findOrLoadUserByEmail(String correo) {
    CP_Usuario inMemory = findUserByEmail(correo);
    if (inMemory != null) {
      return inMemory;
    }

    CP_Usuario persisted = usuarioPersistence.findByCorreo(correo);
    if (persisted == null) {
      return null;
    }

    putUserInMemory(persisted);
    ensureFerreteriaForUser(persisted);
    return persisted;
  }

  private CP_Usuario provisionUserFromFirebase(FirebaseAuthService.FirebaseUser firebaseUser) {
    log.info("AppConstructFacadeService.provisionUserFromFirebase iniciado. firebaseUid={}, email={}",
      firebaseUser == null ? null : firebaseUser.uid(),
      maskEmail(firebaseUser == null ? null : firebaseUser.email()));
    String correo = lower(safeString(firebaseUser == null ? null : firebaseUser.email()));
    CP_Usuario persistedUser = usuarioPersistence.findByCorreo(correo);
    if (persistedUser != null) {
      syncLocalUserFromFirebase(persistedUser, firebaseUser);
      usuarioPersistence.upsert(persistedUser);
      putUserInMemory(persistedUser);
      log.info("AppConstructFacadeService.provisionUserFromFirebase reutilizo cp_usuario existente. userId={}, rol={}",
        persistedUser.id,
        persistedUser.rol);
      return persistedUser;
    }

    CP_Usuario user = new CP_Usuario();
    user.id = db.uuid();
    user.rol = resolveFirebaseRole(firebaseUser);
    user.nombre = resolveFirebaseName(firebaseUser);
    user.correo = correo;
    user.passwordHash = "";
    user.telefono = normalize(firebaseUser.claimText("phone_number", "telefono"));
    user.telefonoSecundario = null;
    user.ciudad = "";
    user.comuna = "";
    user.region = null;
    user.direccion = "";
    user.nombreComercial = null;
    user.rut = null;
    user.contactoEmergenciaNombre = null;
    user.contactoEmergenciaTelefono = null;
    user.especialidad = null;
    user.anosExperiencia = null;
    user.metodoContactoPreferido = "maestro".equals(user.rol) ? "whatsapp" : null;
    user.planSuscripcion = "basico";
    user.estadoCuenta = "activo";
    user.creadoEn = db.nowIso();
    usuarioPersistence.upsert(user);
    putUserInMemory(user);
    ensureFerreteriaForUser(user);
    log.info("AppConstructFacadeService.provisionUserFromFirebase completado. userId={}, rol={}", user.id, user.rol);
    return user;
  }

  private void syncLocalUserFromFirebase(CP_Usuario user, FirebaseAuthService.FirebaseUser firebaseUser) {
    if (user == null || firebaseUser == null) {
      return;
    }
    log.debug("AppConstructFacadeService.syncLocalUserFromFirebase iniciado. userId={}, firebaseUid={}", user.id, firebaseUser.uid());
    user.correo = lower(safeString(firebaseUser.email()));
    if (normalize(user.nombre) == null) {
      user.nombre = resolveFirebaseName(firebaseUser);
    }
    if (normalize(user.telefono) == null) {
      user.telefono = normalize(firebaseUser.claimText("phone_number", "telefono"));
    }
    if (normalize(user.rol) == null) {
      user.rol = resolveFirebaseRole(firebaseUser);
    }
    if ("ferreteria".equals(user.rol) && normalize(user.nombreComercial) == null) {
      user.nombreComercial = normalize(user.nombre);
    }
    if ("maestro".equals(user.rol) && normalize(user.metodoContactoPreferido) == null) {
      user.metodoContactoPreferido = "whatsapp";
    }
    ensureFerreteriaForUser(user);
    usuarioPersistence.upsert(user);
    log.debug("AppConstructFacadeService.syncLocalUserFromFirebase completado. userId={}", user.id);
  }

  private void putUserInMemory(CP_Usuario user) {
    if (user == null) {
      return;
    }
    db.usuarios.removeIf(item -> Objects.equals(item.id, user.id) || sameEmail(item.correo, user.correo));
    db.usuarios.add(0, user);
  }

  private boolean sameEmail(String left, String right) {
    if (left == null || right == null) {
      return false;
    }
    return left.equalsIgnoreCase(right);
  }

  private void ensureFerreteriaForUser(CP_Usuario user) {
    if (user == null || !"ferreteria".equals(user.rol)) {
      return;
    }

    CP_Ferreteria ferreteria = db.ferreterias.stream()
      .filter(item -> item.usuarioDuenoId.equals(user.id))
      .findFirst()
      .orElse(null);

    if (ferreteria == null) {
      log.info("AppConstructFacadeService.ensureFerreteriaForUser creando ferreteria faltante. userId={}", user.id);
      ferreteria = new CP_Ferreteria();
      ferreteria.id = db.uuid();
      ferreteria.usuarioDuenoId = user.id;
      ferreteria.estado = "activo";
      ferreteria.creadoEn = db.nowIso();
      db.ferreterias.add(0, ferreteria);
    }

    ferreteria.nombreComercial = normalize(user.nombreComercial) == null
      ? (normalize(user.nombre) == null ? "Ferreteria" : user.nombre)
      : user.nombreComercial;
    ferreteria.rut = normalize(user.rut) == null ? "" : user.rut;
    log.info("AppConstructFacadeService.ensureFerreteriaForUser completado. ferreteriaId={}", ferreteria.id);
  }

  private String resolveFirebaseRole(FirebaseAuthService.FirebaseUser firebaseUser) {
    String role = lower(normalize(firebaseUser == null ? null : firebaseUser.claimText("rol", "role")));
    if (Arrays.asList("admin", "maestro", "ferreteria").contains(role)) {
      return role;
    }

    String fallback = lower(normalize(firebaseDefaultRole));
    if (Arrays.asList("admin", "maestro", "ferreteria").contains(fallback)) {
      return fallback;
    }

    return "maestro";
  }

  private String resolveFirebaseName(FirebaseAuthService.FirebaseUser firebaseUser) {
    String value = normalize(firebaseUser == null ? null : firebaseUser.displayName());
    if (value != null) {
      return value;
    }

    value = normalize(firebaseUser == null ? null : firebaseUser.claimText("name", "nombre"));
    if (value != null) {
      return value;
    }

    String email = lower(normalize(firebaseUser == null ? null : firebaseUser.email()));
    if (email != null && email.contains("@")) {
      return email.substring(0, email.indexOf('@'));
    }

    return "Usuario Firebase";
  }

  private Map<String, Object> buildDetalleProductoMaestro(String productoMaestroId) {
    CP_ProductoMaestro producto = db.productosMaestro.stream().filter(item -> item.id.equals(productoMaestroId)).findFirst().orElse(null);
    if (producto == null) {
      return null;
    }

    Map<String, Object> data = new LinkedHashMap<>();
    data.put("id", producto.id);
    data.put("categoriaId", producto.categoriaId);
    data.put("subcategoriaId", producto.subcategoriaId);
    data.put("familiaId", producto.familiaId);
    data.put("nombre", producto.nombre);
    data.put("marca", producto.marca);
    data.put("descripcionCorta", producto.descripcionCorta);
    data.put("descripcionLarga", producto.descripcionLarga);
    data.put("imagenPrincipalUrl", producto.imagenPrincipalUrl);
    data.put("galeriaJson", producto.galeriaJson);
    data.put("estado", producto.estado);
    data.put("creadoEn", producto.creadoEn);
    data.put("atributos", db.atributosProductoMaestro.stream().filter(item -> item.productoMaestroId.equals(producto.id)).collect(Collectors.toList()));
    return data;
  }

  private Map<String, Object> buildCatalogRow(String productoFerreteriaId) {
    CP_ProductoFerreteria pf = db.productosFerreteria.stream().filter(item -> item.id.equals(productoFerreteriaId)).findFirst().orElse(null);
    if (pf == null) {
      return null;
    }

    CP_ProductoMaestro pm = db.productosMaestro.stream().filter(item -> item.id.equals(pf.productoMaestroId)).findFirst().orElse(null);
    if (pm == null) {
      return null;
    }

    Map<String, Object> data = new LinkedHashMap<>();
    data.put("id", pf.id);
    data.put("ferreteriaId", pf.ferreteriaId);
    data.put("productoMaestroId", pf.productoMaestroId);
    data.put("skuFerreteria", pf.skuFerreteria);
    data.put("codigoBarras", pf.codigoBarras);
    data.put("precio", pf.precio);
    data.put("stock", pf.stock);
    data.put("activo", pf.activo);
    data.put("publicado", pf.publicado);
    data.put("creadoEn", pf.creadoEn);
    data.put("actualizadoEn", pf.actualizadoEn);
    data.put("productoMaestro", pm);
    return data;
  }

  private List<Map<String, Object>> toSearchRows() {
    return db.productosFerreteria.stream()
      .filter(pf -> pf.activo && pf.publicado)
      .map(pf -> {
        CP_Ferreteria ferreteria = db.ferreterias.stream().filter(item -> item.id.equals(pf.ferreteriaId)).findFirst().orElse(null);
        CP_ProductoMaestro pm = db.productosMaestro.stream().filter(item -> item.id.equals(pf.productoMaestroId)).findFirst().orElse(null);
        if (ferreteria == null || pm == null) {
          return null;
        }

        String categoriaName = db.categorias.stream().filter(item -> item.id.equals(pm.categoriaId)).map(item -> item.nombre).findFirst().orElse("Sin categoria");
        String subcategoriaName = db.subcategorias.stream().filter(item -> item.id.equals(pm.subcategoriaId)).map(item -> item.nombre).findFirst().orElse("Sin subcategoria");
        String familiaName = db.familias.stream().filter(item -> item.id.equals(pm.familiaId)).map(item -> item.nombre).findFirst().orElse("Sin familia");

        int hash = Math.abs(parseInt(pf.id.replace("-", "").substring(0, 4), 100));
        double distanceKm = 1 + (hash % 15);
        double balanceScore = pf.precio + Math.round(distanceKm * 70);

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("productoMaestroId", pm.id);
        row.put("productoFerreteriaId", pf.id);
        row.put("productName", pm.nombre);
        row.put("storeName", ferreteria.nombreComercial);
        row.put("price", pf.precio);
        row.put("distanceKm", distanceKm);
        row.put("balanceScore", balanceScore);
        row.put("categoryId", pm.categoriaId);
        row.put("categoryName", categoriaName);
        row.put("subcategoryId", pm.subcategoriaId);
        row.put("subcategoryName", subcategoriaName);
        row.put("familyId", pm.familiaId);
        row.put("familyName", familiaName);
        row.put("stock", pf.stock);
        row.put("sku", pf.skuFerreteria);
        return row;
      })
      .filter(Objects::nonNull)
      .collect(Collectors.toList());
  }

  private Map<String, Object> toFerreteriaMvpMetrics(String ferreteriaId) {
    List<CP_ProductoFerreteria> productos = db.productosFerreteria.stream()
      .filter(item -> item.ferreteriaId.equals(ferreteriaId) && item.activo)
      .collect(Collectors.toList());

    long publishedProducts = productos.stream().filter(item -> item.publicado).count();
    long lowStockProducts = productos.stream().filter(item -> item.stock > 0 && item.stock < 15).count();
    long outOfStockProducts = productos.stream().filter(item -> item.stock == 0).count();
    int avgPricePublished = productos.isEmpty() ? 0 : (int) Math.round(productos.stream().mapToDouble(item -> item.precio).average().orElse(0));

    Map<String, Object> data = new LinkedHashMap<>();
    data.put("totalProducts", productos.size());
    data.put("publishedProducts", publishedProducts);
    data.put("lowStockProducts", lowStockProducts);
    data.put("outOfStockProducts", outOfStockProducts);
    data.put("avgPricePublished", avgPricePublished);
    data.put("quotationReach", 0);
    return data;
  }

  private Map<String, Map<String, Object>> maestroPlanCapabilities() {
    Map<String, Map<String, Object>> map = new LinkedHashMap<>();
    map.put("basico", planCaps("basico", "Plan Basico", 1, false));
    map.put("pro", planCaps("pro", "Plan Pro", 5, true));
    map.put("premium", planCaps("premium", "Plan Premium", null, true));
    return map;
  }

  private Map<String, Map<String, Object>> ferreteriaPlanCapabilities() {
    Map<String, Map<String, Object>> map = new LinkedHashMap<>();
    map.put("basico", ferreteriaCaps("basico", "Plan Basico", 30, false, false));
    map.put("pro", ferreteriaCaps("pro", "Plan Pro", 200, true, true));
    map.put("premium", ferreteriaCaps("premium", "Plan Premium", null, true, true));
    return map;
  }

  private Map<String, Object> planCaps(String plan, String label, Integer maxPendingQuotations, boolean hasHistory) {
    Map<String, Object> data = new LinkedHashMap<>();
    data.put("plan", plan);
    data.put("label", label);
    data.put("maxPendingQuotations", maxPendingQuotations);
    data.put("hasHistory", hasHistory);
    return data;
  }

  private Map<String, Object> ferreteriaCaps(String plan, String label, Integer maxCatalogProducts,
                                             boolean allowCsvImport, boolean allowAdvancedMetrics) {
    Map<String, Object> data = new LinkedHashMap<>();
    data.put("plan", plan);
    data.put("label", label);
    data.put("maxCatalogProducts", maxCatalogProducts);
    data.put("allowCsvImport", allowCsvImport);
    data.put("allowAdvancedMetrics", allowAdvancedMetrics);
    return data;
  }

  private void syncFerreteriaForRoleChange(CP_Usuario user, String nextRole) {
    CP_Ferreteria currentFerreteria = db.ferreterias.stream()
      .filter(item -> Objects.equals(item.usuarioDuenoId, user.id))
      .findFirst()
      .orElse(null);

    if ("ferreteria".equals(nextRole)) {
      if (currentFerreteria == null) {
        CP_Ferreteria created = new CP_Ferreteria();
        created.id = db.uuid();
        created.usuarioDuenoId = user.id;
        created.nombreComercial = normalize(user.nombreComercial) == null ? user.nombre : user.nombreComercial;
        created.rut = normalize(user.rut) == null ? "" : user.rut;
        created.estado = "activo";
        created.creadoEn = db.nowIso();
        db.ferreterias.add(0, created);
      } else {
        currentFerreteria.nombreComercial = normalize(user.nombreComercial) == null ? user.nombre : user.nombreComercial;
        currentFerreteria.rut = normalize(user.rut) == null ? "" : user.rut;
      }
      return;
    }

    if (currentFerreteria == null) {
      return;
    }

    String ferreteriaId = currentFerreteria.id;
    db.productosFerreteria.removeIf(item -> Objects.equals(item.ferreteriaId, ferreteriaId));
    db.solicitudesCreacionProducto.removeIf(item -> Objects.equals(item.ferreteriaId, ferreteriaId));
    db.ferreterias.removeIf(item -> Objects.equals(item.id, ferreteriaId));
    user.nombreComercial = null;
  }

  private CP_DefinicionAtributoFamilia parseDefinicionPayload(Map<String, Object> payload, boolean partial,
                                                              String errorCode, String errorMessage) {
    CP_DefinicionAtributoFamilia output = new CP_DefinicionAtributoFamilia();

    if (!partial || payload.containsKey("codigo")) {
      output.codigo = optionalString(payload, "codigo");
      if (output.codigo == null) throw new ApiException(errorCode, errorMessage, 400);
    }
    if (!partial || payload.containsKey("etiqueta")) {
      output.etiqueta = optionalString(payload, "etiqueta");
      if (output.etiqueta == null) throw new ApiException(errorCode, errorMessage, 400);
    }
    if (!partial || payload.containsKey("tipoDato")) {
      output.tipoDato = optionalString(payload, "tipoDato");
      if (output.tipoDato == null || !Arrays.asList("texto", "numero", "seleccion", "booleano").contains(output.tipoDato)) {
        throw new ApiException(errorCode, errorMessage, 400);
      }
    }
    if (!partial || payload.containsKey("esFiltrable")) {
      Boolean value = optionalBooleanObj(payload, "esFiltrable");
      if (value == null) throw new ApiException(errorCode, errorMessage, 400);
      output.esFiltrable = value;
    }
    if (!partial || payload.containsKey("esObligatorio")) {
      Boolean value = optionalBooleanObj(payload, "esObligatorio");
      if (value == null) throw new ApiException(errorCode, errorMessage, 400);
      output.esObligatorio = value;
    }

    if (payload.containsKey("opcionesJson")) {
      output.opcionesJson = asStringList(payload.get("opcionesJson"));
    } else if (!partial) {
      output.opcionesJson = new ArrayList<>();
    }

    if (payload.containsKey("orden")) {
      Integer value = optionalIntObj(payload, "orden");
      if (value == null) throw new ApiException(errorCode, errorMessage, 400);
      output.orden = value;
    }

    return output;
  }

  private void validateAtributosPayload(List<Map<String, Object>> payload, String errorCode, String errorMessage) {
    for (Map<String, Object> item : payload) {
      String definicionAtributoId = optionalString(item, "definicionAtributoId");
      if (definicionAtributoId == null || !isUuid(definicionAtributoId)) {
        throw new ApiException(errorCode, errorMessage, 400);
      }
    }
  }

  private Map<String, Object> nonNullBody(Map<String, Object> body) {
    return body == null ? new LinkedHashMap<>() : body;
  }

  private String requiredUuid(Map<String, Object> payload, String key, String errorCode, String errorMessage) {
    String value = optionalString(payload, key);
    if (value == null || !isUuid(value)) {
      throw new ApiException(errorCode, errorMessage, 400);
    }
    return value;
  }

  private String optionalString(Map<String, Object> payload, String key) {
    return normalize(payload == null ? null : payload.get(key));
  }

  private boolean optionalBoolean(Map<String, Object> payload, String key) {
    Boolean value = optionalBooleanObj(payload, key);
    return value != null && value;
  }

  private Boolean optionalBooleanObj(Map<String, Object> payload, String key) {
    Object raw = payload == null ? null : payload.get(key);
    if (raw == null) return null;
    if (raw instanceof Boolean b) return b;
    if (raw instanceof String s) {
      if ("true".equalsIgnoreCase(s)) return true;
      if ("false".equalsIgnoreCase(s)) return false;
    }
    return null;
  }

  private int optionalInt(Map<String, Object> payload, String key) {
    Integer value = optionalIntObj(payload, key);
    return value == null ? 0 : value;
  }

  private Integer optionalIntObj(Map<String, Object> payload, String key) {
    Object raw = payload == null ? null : payload.get(key);
    if (raw == null) return null;
    if (raw instanceof Number n) return n.intValue();
    if (raw instanceof String s) {
      try {
        return Integer.parseInt(s);
      } catch (Exception ignored) {
        return null;
      }
    }
    return null;
  }

  private List<String> asStringList(Object raw) {
    if (!(raw instanceof List<?> list)) {
      return new ArrayList<>();
    }
    return list.stream().filter(Objects::nonNull).map(this::normalize).filter(Objects::nonNull).collect(Collectors.toList());
  }

  private List<String> splitCsv(String raw) {
    String value = normalize(raw);
    if (value == null) {
      return new ArrayList<>();
    }
    return Arrays.stream(value.split(","))
      .map(this::normalize)
      .filter(Objects::nonNull)
      .collect(Collectors.toList());
  }

  private String normalize(Object value) {
    if (value == null) return null;
    String out = String.valueOf(value).trim();
    return out.isEmpty() ? null : out;
  }

  private String lower(String value) {
    return value == null ? null : value.toLowerCase();
  }

  private boolean isEmail(String value) {
    return value != null && value.contains("@") && value.indexOf('@') > 0 && value.indexOf('@') < value.length() - 1;
  }

  private boolean isPreferredContactMethod(String value) {
    return Arrays.asList("whatsapp", "llamada", "email").contains(value);
  }

  private boolean isUuid(String value) {
    if (value == null) return false;
    try {
      java.util.UUID.fromString(value);
      return true;
    } catch (Exception ex) {
      return false;
    }
  }

  private String nullableString(Object value) {
    return normalize(value);
  }

  private Double nullableDouble(Object value) {
    if (value == null) return null;
    if (value instanceof Number n) return n.doubleValue();
    try {
      return Double.parseDouble(String.valueOf(value));
    } catch (Exception ex) {
      return null;
    }
  }

  private Boolean nullableBoolean(Object value) {
    if (value == null) return null;
    if (value instanceof Boolean b) return b;
    if (value instanceof String s) {
      if ("true".equalsIgnoreCase(s)) return true;
      if ("false".equalsIgnoreCase(s)) return false;
    }
    return null;
  }

  private String asString(Object value) {
    return value == null ? "" : String.valueOf(value);
  }

  private String safeString(String value) {
    return value == null ? "" : value;
  }

  private List<Map<String, Object>> castMapList(Object value) {
    if (!(value instanceof List<?> list)) {
      return new ArrayList<>();
    }

    List<Map<String, Object>> output = new ArrayList<>();
    for (Object item : list) {
      if (!(item instanceof Map<?, ?> map)) {
        continue;
      }
      Map<String, Object> row = new LinkedHashMap<>();
      map.forEach((key, mapValue) -> row.put(String.valueOf(key), mapValue));
      output.add(row);
    }
    return output;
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

  private double asDouble(Object value) {
    if (value == null) return 0;
    if (value instanceof Number n) return n.doubleValue();
    try {
      return Double.parseDouble(String.valueOf(value));
    } catch (Exception ex) {
      return 0;
    }
  }

  private int parseInt(String value, int defaultValue) {
    try {
      return Integer.parseInt(value);
    } catch (Exception ex) {
      return defaultValue;
    }
  }

  private double round1(double value) {
    return Math.round(value * 10.0) / 10.0;
  }
}
