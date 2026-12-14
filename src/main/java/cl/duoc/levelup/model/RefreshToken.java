package cl.duoc.levelup.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Tabla REFRESH_TOKEN: registro de cada refresh token entregado, para que sea de UN SOLO USO.
 * Solo se guarda su identificador (jti), nunca el token completo.
 * Al usarlo en /auth/refresh o al cerrar sesión queda marcado como usado y ya no se acepta de nuevo.
 */
@Entity
@Table(name = "refresh_token", indexes = @Index(name = "idx_refresh_usuario", columnList = "usuarioId"))
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identificador único del token (claim "jti" del JWT). */
    @Column(nullable = false, unique = true, length = 36)
    private String jti;

    @Column(nullable = false)
    private Long usuarioId;

    @Column(nullable = false)
    private Instant expira;

    @Column(nullable = false)
    private boolean usado;

    public RefreshToken() {
    }

    public RefreshToken(String jti, Long usuarioId, Instant expira) {
        this.jti = jti;
        this.usuarioId = usuarioId;
        this.expira = expira;
        this.usado = false;
    }

    public Long getId() { return id; }

    public String getJti() { return jti; }

    public Long getUsuarioId() { return usuarioId; }

    public Instant getExpira() { return expira; }

    public boolean isUsado() { return usado; }
    public void setUsado(boolean usado) { this.usado = usado; }
}
