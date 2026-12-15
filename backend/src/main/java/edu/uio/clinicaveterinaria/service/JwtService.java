package edu.uio.clinicaveterinaria.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.uio.clinicaveterinaria.model.Usuario;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Servicio JWT (HS256) sin dependencias externas, compatible con HttpSession en AuthApiServlet y REST.
 */
public final class JwtService {

    private static final String ALG = "HmacSHA256";
    private static final long EXPIRACION_SEGUNDOS = 7200L; // 2 horas
    private static final JwtService INSTANCIA = new JwtService();

    private final ObjectMapper mapper = new ObjectMapper();
    private final byte[] secretBytes;

    private JwtService() {
        String envSecret = System.getenv("JWT_SECRET");
        String secret = (envSecret != null && envSecret.length() >= 32)
                ? envSecret
                : "CoworkingTema6ExamenFinalLP2SecretKey2026!";
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
    }

    public static JwtService instancia() {
        return INSTANCIA;
    }

    public String generarToken(Usuario usuario) {
        try {
            long now = Instant.now().getEpochSecond();
            Map<String, Object> header = Map.of("alg", "HS256", "typ", "JWT");
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sub", usuario.getUsername());
            payload.put("nombre", usuario.getNombreCompleto());
            payload.put("rol", usuario.getRol());
            payload.put("iat", now);
            payload.put("exp", now + EXPIRACION_SEGUNDOS);

            String headerB64 = base64Url(mapper.writeValueAsBytes(header));
            String payloadB64 = base64Url(mapper.writeValueAsBytes(payload));
            String contenido = headerB64 + "." + payloadB64;
            String firmaB64 = firmar(contenido);
            return contenido + "." + firmaB64;
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo generar el token JWT.", e);
        }
    }

    public Optional<Usuario> validarYExtraerUsuario(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        try {
            String[] partes = token.strip().split("\\.");
            if (partes.length != 3) {
                return Optional.empty();
            }
            String contenido = partes[0] + "." + partes[1];
            byte[] firmaEsperada = firmarBytes(contenido);
            byte[] firmaRecibida = Base64.getUrlDecoder().decode(partes[2]);
            if (!MessageDigest.isEqual(firmaEsperada, firmaRecibida)) {
                return Optional.empty();
            }

            byte[] payloadBytes = Base64.getUrlDecoder().decode(partes[1]);
            Map<String, Object> claims = mapper.readValue(payloadBytes, new TypeReference<>() {});
            Object expObj = claims.get("exp");
            if (!(expObj instanceof Number expNum)) {
                return Optional.empty();
            }
            if (Instant.now().getEpochSecond() >= expNum.longValue()) {
                return Optional.empty();
            }

            String username = String.valueOf(claims.getOrDefault("sub", ""));
            String nombre = String.valueOf(claims.getOrDefault("nombre", username));
            String rol = String.valueOf(claims.getOrDefault("rol", AuthService.ROL_VETERINARIO));
            if (username.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(new Usuario(username, "", nombre, rol, null));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public static Optional<String> extraerBearerToken(String authorizationHeader) {
        if (authorizationHeader == null || authorizationHeader.isBlank()) {
            return Optional.empty();
        }
        String trimmed = authorizationHeader.strip();
        if (trimmed.length() > 7 && trimmed.regionMatches(true, 0, "Bearer ", 0, 7)) {
            String token = trimmed.substring(7).strip();
            return token.isEmpty() ? Optional.empty() : Optional.of(token);
        }
        return Optional.empty();
    }

    private String firmar(String contenido) throws Exception {
        return base64Url(firmarBytes(contenido));
    }

    private byte[] firmarBytes(String contenido) throws Exception {
        Mac mac = Mac.getInstance(ALG);
        mac.init(new SecretKeySpec(secretBytes, ALG));
        return mac.doFinal(contenido.getBytes(StandardCharsets.UTF_8));
    }

    private static String base64Url(byte[] datos) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(datos);
    }
}
