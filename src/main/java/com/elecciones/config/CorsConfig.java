package com.elecciones.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Configuration
public class CorsConfig {
    
    @Value("${cors.allowed-origins}")
    private String allowedOrigins;
    
    @Bean
    public CorsFilter corsFilter() {
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        CorsConfiguration config = new CorsConfiguration();
        
        // Permitir credenciales
        config.setAllowCredentials(true);
        
        // Procesar orígenes permitidos - limpiar espacios
        // IMPORTANTE: Spring no soporta wildcards (*) con allowCredentials(true)
        // Si necesitas permitir múltiples subdominios, agrega cada URL específicamente
        List<String> originsList = new ArrayList<>();
        for (String origin : allowedOrigins.split(",")) {
            String trimmed = origin.trim();
            if (!trimmed.isEmpty() && !trimmed.contains("*")) {
                // Solo agregar URLs específicas (sin wildcards)
                originsList.add(trimmed);
            } else if (trimmed.contains("*")) {
                log.warn("Wildcard '{}' ignorado. Spring CORS no soporta wildcards con allowCredentials=true. " +
                        "Agrega URLs específicas en CORS_ALLOWED_ORIGINS.", trimmed);
            }
        }
        
        if (originsList.isEmpty()) {
            log.error("No hay orígenes válidos configurados en CORS_ALLOWED_ORIGINS. " +
                    "Agrega al menos una URL específica (sin wildcards).");
            // Fallback: permitir todos los orígenes (solo para desarrollo)
            config.setAllowCredentials(false);
            config.addAllowedOriginPattern("*");
        } else {
            config.setAllowedOrigins(originsList);
        }
        
        // Métodos permitidos
        config.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        
        // Headers permitidos
        config.setAllowedHeaders(Arrays.asList("*"));
        
        // Headers expuestos
        config.setExposedHeaders(Arrays.asList("Authorization", "Content-Type", "Access-Control-Allow-Origin"));
        
        // Max age para preflight (24 horas)
        config.setMaxAge(86400L);
        
        // Aplicar configuración a todas las rutas
        source.registerCorsConfiguration("/**", config);
        
        return new CorsFilter(source);
    }
    
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(CorsConfig.class);
}

