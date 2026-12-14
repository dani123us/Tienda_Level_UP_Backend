package cl.duoc.levelup.security;

import cl.duoc.levelup.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

/**
 * Genera y valida los tokens JWT.
 * <ul>
 *   <li>Token de acceso: dura 15 minutos y lleva el rol del usuario.</li>
 *   <li>Token de renovación (refresh): dura 7 días y solo sirve en /api/v1/auth/refresh.</li>
 * </ul>
 * Ambos se firman con HMAC-SHA256 usando una clave secreta del servidor, por lo que no se pueden
 * modificar sin invalidar la firma.
 * <p>
 * La clave NO está en el repositorio: se lee de la variable de entorno JWT_SECRETO (Base64, mínimo 256 bits).
 * Si no se define, se genera una clave aleatoria al iniciar (sirve para desarrollo; las sesiones se pierden
 * al reiniciar el servidor). Así nadie puede firmar un token falso con una clave conocida.
 * <p>
 * Cada refresh token lleva un identificador único (jti) que AuthService registra para que sea de un solo uso.
 */
@Service
public class JwtService {

    public static final String TIPO_ACCESO = "acceso";
    public static final String TIPO_REFRESH = "refresh";
    private static final int BYTES_MINIMOS_CLAVE = 32;
    private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    private final SecretKey clave;
    private final Duration duracionAcceso;
    private final Duration duracionRefresh;

    public JwtService(@Value("${app.jwt.secreto}") String secretoBase64,
                      @Value("${app.jwt.expiracion-acceso-minutos:15}") long minutosAcceso,
                      @Value("${app.jwt.expiracion-refresh-dias:7}") long diasRefresh) {
        this.clave = crearClave(secretoBase64);
        this.duracionAcceso = Duration.ofMinutes(minutosAcceso);
        this.duracionRefresh = Duration.ofDays(diasRefresh);
    }

    public String generarTokenAcceso(Usuario usuario) {
        return generar(usuario, TIPO_ACCESO, duracionAcceso);
    }

    /** @param jti identificador único del refresh token (lo registra AuthService para que sea de un solo uso). */
    public String generarTokenRefresh(Usuario usuario, String jti) {
        return generar(usuario, TIPO_REFRESH, duracionRefresh, jti);
    }

    public Duration getDuracionRefresh() {
        return duracionRefresh;
    }

    public long getSegundosAcceso() {
        return duracionAcceso.toSeconds();
    }

    /**
     * Valida firma, expiración y tipo del token.
     * @return el correo del usuario (subject) si el token es válido y del tipo esperado.
     */
    public Optional<String> validar(String token, String tipoEsperado) {
        return leer(token, tipoEsperado).map(Claims::getSubject);
    }

    /**
     * Valida firma, expiración y tipo del token.
     * @return los datos (claims) del token si es válido y del tipo esperado.
     */
    public Optional<Claims> leer(String token, String tipoEsperado) {
        try {
            Claims claims = Jwts.parser().verifyWith(clave).build().parseSignedClaims(token).getPayload();
            if (!tipoEsperado.equals(claims.get("tipo", String.class)) || claims.getSubject() == null) {
                return Optional.empty();
            }
            return Optional.of(claims);
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /**
     * Arma la clave de firma desde JWT_SECRETO. Sin clave configurada se genera una aleatoria;
     * una clave mal formada o de menos de 256 bits detiene el inicio con un mensaje claro.
     */
    private static SecretKey crearClave(String secretoBase64) {
        if (secretoBase64 == null || secretoBase64.isBlank()) {
            log.warn("No se definió JWT_SECRETO: se usará una clave aleatoria temporal. "
                    + "Las sesiones se cerrarán al reiniciar el servidor. En producción define JWT_SECRETO.");
            return Jwts.SIG.HS256.key().build();
        }
        byte[] bytes;
        try {
            bytes = Decoders.BASE64.decode(secretoBase64.trim());
        } catch (RuntimeException e) {
            throw new IllegalStateException("JWT_SECRETO debe estar en Base64", e);
        }
        if (bytes.length < BYTES_MINIMOS_CLAVE) {
            throw new IllegalStateException("JWT_SECRETO debe tener al menos 256 bits (32 bytes en Base64)");
        }
        return Keys.hmacShaKeyFor(bytes);
    }

    private String generar(Usuario usuario, String tipo, Duration duracion) {
        return generar(usuario, tipo, duracion, null);
    }

    private String generar(Usuario usuario, String tipo, Duration duracion, String jti) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .id(jti)
                .subject(usuario.getCorreo())
                .claim("uid", usuario.getId())
                .claim("rol", usuario.getRol().name())
                .claim("tipo", tipo)
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(duracion)))
                .signWith(clave)
                .compact();
    }
}
