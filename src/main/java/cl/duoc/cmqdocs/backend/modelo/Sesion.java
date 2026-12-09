package cl.duoc.cmqdocs.backend.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Sesión abierta con un token "Bearer". En la base solo se guarda el hash SHA-256 del token:
 * si alguien copia la base de datos, no obtiene tokens válidos.
 */
@Entity
@Table(name = "sesiones")
public class Sesion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "usuario_id", nullable = false)
    private Integer usuarioId;

    @Column(nullable = false)
    private LocalDateTime creada;

    @Column(name = "ultima_actividad", nullable = false)
    private LocalDateTime ultimaActividad;

    /** Requerido por JPA. */
    protected Sesion() {
    }

    public Sesion(String tokenHash, Integer usuarioId, LocalDateTime ahora) {
        this.tokenHash = tokenHash;
        this.usuarioId = usuarioId;
        this.creada = ahora;
        this.ultimaActividad = ahora;
    }

    public void registrarActividad(LocalDateTime ahora) {
        this.ultimaActividad = ahora;
    }

    public Long getId() {
        return id;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public Integer getUsuarioId() {
        return usuarioId;
    }

    public LocalDateTime getCreada() {
        return creada;
    }

    public LocalDateTime getUltimaActividad() {
        return ultimaActividad;
    }
}
