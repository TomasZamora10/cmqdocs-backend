package cl.duoc.cmqdocs.backend.repositorio;

import cl.duoc.cmqdocs.backend.modelo.AccionAuditoria;
import cl.duoc.cmqdocs.backend.modelo.RegistroAuditoria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditoriaRepository extends JpaRepository<RegistroAuditoria, Long> {

    Page<RegistroAuditoria> findAllByOrderByIdDesc(Pageable pageable);

    Page<RegistroAuditoria> findByAccionOrderByIdDesc(AccionAuditoria accion, Pageable pageable);
}
