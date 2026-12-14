package cl.duoc.levelup.repository;

import cl.duoc.levelup.model.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    /**
     * Marca el token como usado solo si todavía estaba disponible, en UNA sola sentencia UPDATE.
     * Devuelve 1 si se pudo usar y 0 si no existe, ya se usó o venció.
     * Al ser atómico, dos peticiones simultáneas con el mismo token no pueden usarlo ambas.
     */
    @Modifying(flushAutomatically = true)
    @Query("update RefreshToken t set t.usado = true where t.jti = :jti and t.usado = false and t.expira > :ahora")
    int usarSiDisponible(@Param("jti") String jti, @Param("ahora") Instant ahora);

    @Modifying(flushAutomatically = true)
    @Query("delete from RefreshToken t where t.usuarioId = :usuarioId and (t.usado = true or t.expira <= :ahora)")
    int borrarInactivos(@Param("usuarioId") Long usuarioId, @Param("ahora") Instant ahora);

    @Modifying(flushAutomatically = true)
    @Query("delete from RefreshToken t where t.usuarioId = :usuarioId")
    void deleteByUsuarioId(@Param("usuarioId") Long usuarioId);
}
