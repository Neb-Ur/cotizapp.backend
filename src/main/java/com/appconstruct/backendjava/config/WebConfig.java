package com.appconstruct.backendjava.config;

import java.util.Arrays;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {
  @Value("${app.cors.allowed-origins:*}")
  private String allowedOrigins;

  @Override
  public void addCorsMappings(CorsRegistry registry) {
    String[] origins = Arrays.stream(allowedOrigins.split(","))
      .map(String::trim)
      .filter(item -> !item.isEmpty())
      .toArray(String[]::new);

    registry.addMapping("/**")
      .allowedOriginPatterns(origins.length == 0 ? new String[]{"*"} : origins)
      .allowedMethods("*")
      .allowedHeaders("*");
  }
}
