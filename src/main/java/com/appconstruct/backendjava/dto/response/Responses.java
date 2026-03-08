package com.appconstruct.backendjava.dto.response;

public final class Responses {
  private Responses() {
  }

  public static class HealthResponse {
    public String status;
    public String service;
    public String mode;
  }

  public static class AuthUserResponse {
    public String id;
    public String rol;
    public String nombre;
    public String correo;
    public String telefono;
    public String telefonoSecundario;
    public String ciudad;
    public String comuna;
    public String region;
    public String direccion;
    public String planSuscripcion;
    public String estadoCuenta;
    public String creadoEn;
    public String ferreteriaId;
    public String nombreComercial;
    public String rut;
    public String contactoEmergenciaNombre;
    public String contactoEmergenciaTelefono;
    public String especialidad;
    public Integer anosExperiencia;
    public String metodoContactoPreferido;
  }

  public static class AuthTokenResponse {
    public String token;
    public AuthUserResponse usuario;
  }

  public static class SuccessFlagResponse {
    public boolean success;
  }

  public static class DeleteFlagResponse {
    public boolean deleted;
  }

  public static class CapacityResponse {
    public boolean allowed;
    public Integer limit;
    public String message;
    public Long pendingCount;
    public Long currentCount;
    public Integer remaining;
  }
}
