package com.appconstruct.backendjava.dto.request;

import java.util.ArrayList;
import java.util.List;

public final class Requests {
  private Requests() {
  }

  public static class LoginRequest {
    public String correo;
    public String password;
    public Boolean remember;
  }

  public static class RegisterRequest {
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
    public String nombreComercial;
    public String rut;
    public String contactoEmergenciaNombre;
    public String contactoEmergenciaTelefono;
    public String especialidad;
    public Integer anosExperiencia;
    public String metodoContactoPreferido;
  }

  public static class UpdateProfileRequest {
    public String nombre;
    public String telefono;
    public String telefonoSecundario;
    public String ciudad;
    public String comuna;
    public String region;
    public String direccion;
    public String nombreComercial;
    public String rut;
    public String contactoEmergenciaNombre;
    public String contactoEmergenciaTelefono;
    public String especialidad;
    public Integer anosExperiencia;
    public String metodoContactoPreferido;
    public String planSuscripcion;
  }

  public static class AdminUpdateUsuarioRequest {
    public String rol;
    public String planSuscripcion;
    public String estadoCuenta;
    public String nombre;
    public String telefono;
    public String ciudad;
    public String comuna;
    public String direccion;
  }

  public static class AdminCreateUsuarioRequest {
    public String rol;
    public String nombre;
    public String correo;
    public String password;
    public String telefono;
    public String ciudad;
    public String comuna;
    public String direccion;
    public String planSuscripcion;
    public String estadoCuenta;
    public String nombreComercial;
    public String rut;
  }

  public static class DefinicionAtributoRequest {
    public String codigo;
    public String etiqueta;
    public String tipoDato;
    public Boolean esFiltrable;
    public Boolean esObligatorio;
    public List<String> opcionesJson = new ArrayList<>();
    public Integer orden;
  }

  public static class ProductoMaestroRequest {
    public String categoriaId;
    public String subcategoriaId;
    public String familiaId;
    public String nombre;
    public String marca;
    public String descripcionCorta;
    public String descripcionLarga;
    public String imagenPrincipalUrl;
    public List<String> galeriaJson;
    public String estado;
  }

  public static class AtributoValorRequest {
    public String definicionAtributoId;
    public String valorTexto;
    public Double valorNumero;
    public Boolean valorBooleano;
    public String valorOpcion;
  }

  public static class VincularCatalogoRequest {
    public String productoMaestroId;
    public String skuFerreteria;
    public String codigoBarras;
    public Double precio;
    public Integer stock;
    public Boolean activo;
    public Boolean publicado;
  }

  public static class UpdateProductoFerreteriaRequest {
    public String skuFerreteria;
    public String codigoBarras;
    public Double precio;
    public Integer stock;
    public Boolean activo;
    public Boolean publicado;
  }

  public static class SolicitudCreacionProductoRequest {
    public String nombreProducto;
    public String codigoBarras;
    public Integer cantidadReferencia;
    public Double precioReferencia;
  }

  public static class ResolverSolicitudCreacionRequest {
    public String accion;
    public String productoMaestroSugeridoId;
    public String notaAdmin;
  }

  public static class ProjectItemRequest {
    public String productName;
    public Integer quantity;
  }

  public static class ProyectoRequest {
    public String nombre;
    public String direccionObra;
    public List<ProjectItemRequest> items = new ArrayList<>();
  }

  public static class EstadoCotizacionRequest {
    public String estado;
  }
}
