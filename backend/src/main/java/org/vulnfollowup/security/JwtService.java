package org.vulnfollowup.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Crea y comprueba tokens JWT firmados con HMAC-SHA256 (HS256).
 *
 * Un JWT son tres partes en Base64URL separadas por puntos: cabecera.datos.firma
 * La firma = HMAC-SHA256(cabecera.datos, clave secreta). Si alguien cambia los datos
 * (por ejemplo el rol), la firma ya no coincide y el token se rechaza.
 * La clave sale de JWT_SECRET (fichero .env), nunca del codigo.
 */
@Service
public class JwtService {

    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64D = Base64.getUrlDecoder();
    private static final String HEADER = B64.encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));

    private final byte[] secret;
    private final long expirationMinutes;
    private final ObjectMapper mapper = new ObjectMapper();

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expiration-minutes:480}") long expirationMinutes) {
        if (secret == null || secret.length() < 32) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos 32 caracteres");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.expirationMinutes = expirationMinutes;
    }

    /** Genera un token para el usuario con su rol. Caduca a las expirationMinutes. */
    public String generate(String username, String role) {
        Instant now = Instant.now();
        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("sub", username);
        claims.put("role", role);
        claims.put("iat", now.getEpochSecond());
        claims.put("exp", now.plusSeconds(expirationMinutes * 60).getEpochSecond());

        String payload = B64.encodeToString(mapper.writeValueAsString(claims).getBytes(StandardCharsets.UTF_8));
        String unsigned = HEADER + "." + payload;
        return unsigned + "." + B64.encodeToString(sign(unsigned));
    }

    public Instant expiresAt(String token) {
        return Instant.ofEpochSecond(((Number) read(token).get("exp")).longValue());
    }

    /**
     * Comprueba firma y caducidad. Devuelve los datos del token
     * o lanza IllegalArgumentException si no es valido.
     */
    public Map<String, Object> read(String token) {
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new IllegalArgumentException("Token mal formado");
        }
        byte[] expected = sign(parts[0] + "." + parts[1]);
        byte[] received = B64D.decode(parts[2]);
        // Comparacion en tiempo constante para no dar pistas de la firma
        if (!MessageDigest.isEqual(expected, received)) {
            throw new IllegalArgumentException("Firma del token no valida");
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> claims = mapper.readValue(B64D.decode(parts[1]), Map.class);
        long exp = ((Number) claims.get("exp")).longValue();
        if (Instant.now().getEpochSecond() >= exp) {
            throw new IllegalArgumentException("Token caducado");
        }
        return claims;
    }

    private byte[] sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo firmar el token", e);
        }
    }
}
