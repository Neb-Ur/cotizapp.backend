package com.appconstruct.backendjava.service;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class UbicacionesDomainService {
  private static final Logger log = LoggerFactory.getLogger(UbicacionesDomainService.class);
  private final UbicacionesCatalogService catalogService;

  public UbicacionesDomainService(UbicacionesCatalogService catalogService) {
    this.catalogService = catalogService;
    log.info("UbicacionesDomainService inicializado.");
  }

  public List<UbicacionesCatalogService.LocationOption> regiones(String query) {
    log.debug("UbicacionesDomainService.regiones invocado. query={}", query);
    return catalogService.regiones(query);
  }

  public List<UbicacionesCatalogService.LocationOption> ciudades(String regionId, String query) {
    log.debug("UbicacionesDomainService.ciudades invocado. regionId={}, query={}", regionId, query);
    return catalogService.ciudades(regionId, query);
  }

  public List<UbicacionesCatalogService.LocationOption> comunas(String cityId, String query) {
    log.debug("UbicacionesDomainService.comunas invocado. cityId={}, query={}", cityId, query);
    return catalogService.comunas(cityId, query);
  }
}
