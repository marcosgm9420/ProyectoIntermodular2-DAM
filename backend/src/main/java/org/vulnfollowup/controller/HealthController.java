package org.vulnfollowup.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Comprobacion rapida de que el servidor responde por HTTPS.
 * La usan Postman y el cliente Android para probar la conexion antes del login.
 */
@RestController
public class HealthController {

    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }
}
