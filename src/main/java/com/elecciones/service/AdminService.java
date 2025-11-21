package com.elecciones.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminService {
    
    private final SupabaseService supabaseService;
    
    @Value("${admin.email:admin@elecciones.pe}")
    private String adminEmail;
    
    @Value("${admin.password:admin123}")
    private String adminPassword;
    
    @Value("${jwt.secret}")
    private String jwtSecret;
    
    // Almacenar tokens activos (en producción usar Redis o base de datos)
    private final Map<String, Long> activeTokens = new HashMap<>();
    private static final long TOKEN_EXPIRATION = 24 * 60 * 60 * 1000; // 24 horas
    
    /**
     * Autentica un administrador y genera un token JWT simple
     */
    public String authenticate(String email, String password) {
        log.debug("Autenticando admin - Email: {}, Password configurada: {}", email, adminPassword != null ? "***" : "null");
        
        if (email == null || password == null) {
            log.warn("Email o password nulos");
            return null;
        }
        
        // Verificar credenciales
        if (email.equals(adminEmail) && password.equals(adminPassword)) {
            // Generar token simple
            String token = generateToken(email);
            activeTokens.put(token, System.currentTimeMillis() + TOKEN_EXPIRATION);
            log.info("Token generado para admin: {}", email);
            return token;
        }
        
        log.warn("Credenciales inválidas para: {}", email);
        return null;
    }
    
    /**
     * Valida un token
     */
    public boolean validateToken(String token) {
        if (token == null || token.isEmpty()) {
            return false;
        }
        
        // Verificar si el token está en la lista de tokens activos
        Long expiration = activeTokens.get(token);
        if (expiration == null) {
            log.debug("Token no encontrado en tokens activos");
            return false;
        }
        
        // Verificar si el token no ha expirado
        if (System.currentTimeMillis() > expiration) {
            log.debug("Token expirado");
            activeTokens.remove(token);
            return false;
        }
        
        return true;
    }
    
    /**
     * Genera un token JWT simple
     */
    private String generateToken(String email) {
        try {
            long expiration = System.currentTimeMillis() + TOKEN_EXPIRATION;
            
            // Crear payload
            String header = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"typ\":\"JWT\",\"alg\":\"HS256\"}".getBytes(StandardCharsets.UTF_8));
            
            String payload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(String.format("{\"email\":\"%s\",\"exp\":%d}", email, expiration)
                    .getBytes(StandardCharsets.UTF_8));
            
            // Crear signature
            String data = header + "." + payload;
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKeySpec = new SecretKeySpec(jwtSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKeySpec);
            byte[] signatureBytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            String signature = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(signatureBytes);
            
            return data + "." + signature;
        } catch (Exception e) {
            log.error("Error al generar token: {}", e.getMessage(), e);
            // Fallback: token simple con hash
            try {
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                byte[] hash = digest.digest((email + System.currentTimeMillis() + jwtSecret).getBytes(StandardCharsets.UTF_8));
                return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
            } catch (Exception ex) {
                log.error("Error al generar token fallback: {}", ex.getMessage(), ex);
                return email + "_" + System.currentTimeMillis();
            }
        }
    }
    
    /**
     * Limpia tokens expirados (debería ejecutarse periódicamente)
     */
    public void cleanExpiredTokens() {
        long now = System.currentTimeMillis();
        activeTokens.entrySet().removeIf(entry -> entry.getValue() < now);
        log.debug("Tokens limpiados. Tokens activos: {}", activeTokens.size());
    }
    
    // ========== CLEANING METHODS ==========
    
    /**
     * Elimina registros con valores nulos
     */
    public int deleteNullValues() {
        return supabaseService.deleteNullValues();
    }
    
    /**
     * Elimina votos duplicados
     */
    public int deleteDuplicateVotes() {
        return supabaseService.deleteDuplicateVotes();
    }
    
    /**
     * Valida DNIs y retorna lista de inválidos
     */
    public List<String> validateDNIs() {
        return supabaseService.validateDNIs();
    }
    
    /**
     * Normaliza datos (nombres, direcciones, etc.)
     */
    public int normalizeData() {
        return supabaseService.normalizeData();
    }
}

