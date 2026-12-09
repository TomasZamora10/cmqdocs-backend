package cl.duoc.cmqdocs.backend.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/** Registro de trazabilidad: quién hizo qué y cuándo. Solo se inserta; nunca se edita ni se borra. */
@Entity
@Table(name = "auditoria")
public class RegistroAuditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @Column(nullable = false, length = 120)
    private String usuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AccionAuditoria accion;

    @Column(nullable = false, length = 500)
    private String detalle;

    /** Requerido por JPA. */
    protected RegistroAuditoria() {
    }

    public RegistroAuditoria(LocalDateTime fechaHora, String usuario, AccionAuditoria accion, String detalle) {
        this.fechaHora = fechaHora;
        this.usuario = usuario;
        this.accion = accion;
        this.detalle = detalle;
    }

    public Long getId() {
        return id;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public String getUsuario() {
        return usuario;
    }

    public AccionAuditoria getAccion() {
        return accion;
    }

    public String getDetalle() {
        return detalle;
    }
}
