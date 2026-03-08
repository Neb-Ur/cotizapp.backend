package com.appconstruct.backendjava.entity;

import java.util.List;
import java.util.ArrayList;

public class CP_DefinicionAtributoFamilia {
  public String id;
  public String familiaId;
  public String codigo;
  public String etiqueta;
  public String tipoDato;
  public boolean esFiltrable;
  public boolean esObligatorio;
  public List<String> opcionesJson = new ArrayList<>();
  public int orden;
}
