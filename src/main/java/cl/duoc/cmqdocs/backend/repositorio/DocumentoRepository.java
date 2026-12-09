package cl.duoc.cmqdocs.backend.repositorio;

import cl.duoc.cmqdocs.backend.modelo.Documento;
import cl.duoc.cmqdocs.backend.modelo.EstadoDocumento;
import cl.duoc.cmqdocs.backend.modelo.TipoDocumento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/** Consultas equivalentes a las del DocumentoDao (Room) de la app. */
public interface DocumentoRepository extends JpaRepository<Documento, Integer> {

    @Query("""
            SELECT d FROM Documento d
            WHERE d.funcionario.id = :funcionarioId
            ORDER BY d.fechaCarga DESC, d.id DESC
            """)
    List<Documento> buscarDeFuncionario(@Param("funcionarioId") Integer funcionarioId);

    /** Documentos en [estado] de todos los centros, o solo de [centro] si no es null (jefaturas). */
    @Query("""
            SELECT d FROM Documento d
            WHERE d.estado = :estado AND (:centro IS NULL OR d.funcionario.centroSalud = :centro)
            ORDER BY d.fechaCarga ASC, d.id ASC
            """)
    List<Documento> buscarPorEstadoYCentro(@Param("estado") EstadoDocumento estado,
                                           @Param("centro") String centro);

    /** Regla de negocio: no repetir tipo y título en un expediente (salvo rechazados). */
    @Query("""
            SELECT COUNT(d) FROM Documento d
            WHERE d.funcionario.id = :funcionarioId AND d.tipo = :tipo
            AND LOWER(d.titulo) = LOWER(:titulo)
            AND d.estado <> :excluirEstado AND d.id <> :excluirId
            """)
    long contarDuplicados(@Param("funcionarioId") Integer funcionarioId,
                          @Param("tipo") TipoDocumento tipo,
                          @Param("titulo") String titulo,
                          @Param("excluirEstado") EstadoDocumento excluirEstado,
                          @Param("excluirId") Integer excluirId);
}
