package com.appconstruct.backendjava.entity;

import java.util.List;
import java.util.ArrayList;

public class CP_ProductoMaestro {
  public String id;
  public String categoriaId;
  public String subcategoriaId;
  public String familiaId;
  public String nombre;
  public String marca;
  public String descripcionCorta;
  public String descripcionLarga;
  public String imagenPrincipalUrl;
  public List<String> galeriaJson = new ArrayList<>();
  public String estado;
  public String creadoEn;
}
