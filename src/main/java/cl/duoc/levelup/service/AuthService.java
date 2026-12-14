package cl.duoc.levelup.service;

import cl.duoc.levelup.dto.AuthResponse;
import cl.duoc.levelup.dto.LoginRequest;
import cl.duoc.levelup.dto.RegistroRequest;
import cl.duoc.levelup.dto.UsuarioResponse;
import cl.duoc.levelup.exception.TokenInvalidoException;
import cl.duoc.levelup.model.RefreshToken;
import cl.duoc.levelup.model.Usuario;
import cl.duoc.levelup.repository.RefreshTokenRepository;
import cl.duoc.levelup.repository.UsuarioRepository;
import cl.duoc.levelup.security.JwtService;
import io.jsonwebtoken.Claims;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Login, registro y renovación de tokens.
 * Flujo: login → par de tokens (acceso + refresh) → el front usa el de acceso en cada petición →
 * cuando vence (401) llama a /auth/refresh con el refresh y recibe un par NUEVO (rotación).
 * <p>
 * Cada refresh token es de UN SOLO USO: su jti queda registrado en la tabla refresh_token y se marca
 * como usado al renovar o al cerrar sesión. Si alguien vuelve a enviar un refresh ya usado, recibe 401.
 */
@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioService usuarioService;
    private final JwtService jwtService;
    private final RefreshTokenRepository refreshTokenRepository;

    public AuthService(AuthenticationManager authenticationManager, UsuarioRepository usuarioRepository,
                       UsuarioService usuarioService, JwtService jwtService,
                       RefreshTokenRepository refreshTokenRepository) {
        this.authenticationManager = authenticationManager;
        this.usuarioRepository = usuarioRepository;
        this.usuarioService = usuarioService;
        this.jwtService = jwtService;
        this.refreshTokenRepository = refreshTokenRepository;
    }

    /** Si el correo o la contraseña no coinciden, Spring lanza BadCredentialsException (401). */
    @Transactional
    public AuthResponse login(LoginRequest req) {
        String correo = req.correo().trim().toLowerCase();
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(correo, req.password()));
        return generarTokens(usuarioService.buscarPorCorreo(correo));
    }

    @Transactional
    public AuthResponse registrar(RegistroRequest req) {
        return generarTokens(usuarioService.registrar(req));
    }

    @Transactional
    public AuthResponse refrescar(String refreshToken) {
        Claims claims = jwtService.leer(refreshToken, JwtService.TIPO_REFRESH)
                .orElseThrow(() -> new TokenInvalidoException("El refresh token no es válido o expiró. Inicia sesión nuevamente"));
        consumir(claims);
        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(claims.getSubject())
                .orElseThrow(() -> new TokenInvalidoException("El usuario del token ya no existe"));
        return generarTokens(usuario);
    }

    /**
     * Cierra la sesión en el servidor: el refresh token queda usado y ya no sirve para renovar.
     * Si el token no es válido o ya se había usado no pasa nada (la sesión ya estaba cerrada).
     */
    @Transactional
    public void cerrarSesion(String refreshToken) {
        jwtService.leer(refreshToken, JwtService.TIPO_REFRESH)
                .map(Claims::getId)
                .ifPresent(jti -> refreshTokenRepository.usarSiDisponible(jti, Instant.now()));
    }

    /** Marca el refresh como usado. Si ya se había usado (o no está registrado), se rechaza con 401. */
    private void consumir(Claims claims) {
        String jti = claims.getId();
        if (jti == null || refreshTokenRepository.usarSiDisponible(jti, Instant.now()) == 0) {
            throw new TokenInvalidoException("El refresh token ya fue usado o la sesión se cerró. Inicia sesión nuevamente");
        }
    }

    @Transactional(readOnly = true)
    public UsuarioResponse usuarioActual(String correo) {
        return UsuarioResponse.desde(usuarioService.buscarPorCorreo(correo));
    }

    /** Entrega un par nuevo y registra el refresh (aprovecha de borrar los usados o vencidos del usuario). */
    private AuthResponse generarTokens(Usuario usuario) {
        Instant ahora = Instant.now();
        refreshTokenRepository.borrarInactivos(usuario.getId(), ahora);
        String jti = UUID.randomUUID().toString();
        refreshTokenRepository.save(new RefreshToken(jti, usuario.getId(), ahora.plus(jwtService.getDuracionRefresh())));
        return new AuthResponse(jwtService.generarTokenAcceso(usuario), jwtService.generarTokenRefresh(usuario, jti),
                "Bearer", jwtService.getSegundosAcceso(), UsuarioResponse.desde(usuario));
    }
}
