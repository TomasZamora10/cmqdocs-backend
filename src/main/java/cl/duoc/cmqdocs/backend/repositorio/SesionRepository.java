package cl.duoc.cmqdocs.backend.repositorio;

import cl.duoc.cmqdocs.backend.modelo.Sesion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

public interface SesionRepository extends JpaRepository<Sesion, Long> {

    Optional<Sesion> findByTokenHash(String tokenHash);

    @Transactional
    @Modifying
    @Query("DELETE FROM Sesion s WHERE s.ultimaActividad < :limiteInactividad OR s.creada < :limiteCreacion")
    int eliminarExpiradas(@Param("limiteInactividad") LocalDateTime limiteInactividad,
                          @Param("limiteCreacion") LocalDateTime limiteCreacion);
}
