package cl.duoc.cmqdocs.backend.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

/** Documento del expediente de un funcionario, con sus metadatos de gestión. */
@Entity
@Table(name = "documentos", indexes = @Index(name = "idx_documentos_funcionario", columnList = "funcionario_id"))
public class Documento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "funcionario_id", nullable = false)
    private Funcionario funcionario;

    @Column(nullable = false, length = 80)
    private String titulo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoDocumento tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoDocumento estado;

    /** Nombre original del archivo, tal como lo subió el usuario. */
    @Column(name = "nombre_archivo", nullable = false, length = 255)
    private String nombreArchivo;

    /** Nombre interno en disco (UUID). Null si el documento no tiene archivo en el servidor. */
    @Column(name = "archivo_almacenado", length = 100)
    private String archivoAlmacenado;

    @Column(name = "tipo_mime", length = 100)
    private String tipoMime;

    @Column(name = "tamano_bytes")
    private Long tamanoBytes;

    @Column(name = "fecha_carga", nullable = false)
    private LocalDate fechaCarga;

    /** Nombre del usuario que incorporó el archivo (trazabilidad). */
    @Column(name = "cargado_por", nullable = false, length = 120)
    private String cargadoPor;

    /** Solo para tipos que vencen. */
    @Column(name = "fecha_vencimiento")
    private LocalDate fechaVencimiento;

    /** Motivo de rechazo u observación de la jefatura. */
    @Column(length = 500)
    private String observacion;

    /** Requerido por JPA. */
    protected Documento() {
    }

    public Documento(Funcionario funcionario, String titulo, TipoDocumento tipo, EstadoDocumento estado,
                     String nombreArchivo, LocalDate fechaCarga, String cargadoPor, LocalDate fechaVencimiento) {
        this.funcionario = funcionario;
        this.titulo = titulo;
        this.tipo = tipo;
        this.estado = estado;
        this.nombreArchivo = nombreArchivo;
        this.fechaCarga = fechaCarga;
        this.cargadoPor = cargadoPor;
        this.fechaVencimiento = fechaVencimiento;
    }

    // ---------- Reglas ----------

    public boolean estaVencido(LocalDate hoy) {
        return fechaVencimiento != null && fechaVencimiento.isBefore(hoy);
    }

    /** Vence dentro de los próximos [dias] días (y aún no vence). */
    public boolean venceProximamente(long dias, LocalDate hoy) {
        return fechaVencimiento != null
                && !fechaVencimiento.isBefore(hoy)
                && !fechaVencimiento.isAfter(hoy.plusDays(dias));
    }

    public boolean tieneArchivo() {
        return archivoAlmacenado != null;
    }

    // ---------- Cambios ----------

    public void actualizarDatos(String titulo, TipoDocumento tipo, LocalDate fechaVencimiento) {
        this.titulo = titulo;
        this.tipo = tipo;
        this.fechaVencimiento = fechaVencimiento;
    }

    public void asignarArchivo(String nombreArchivo, String archivoAlmacenado, String tipoMime, long tamanoBytes) {
        this.nombreArchivo = nombreArchivo;
        this.archivoAlmacenado = archivoAlmacenado;
        this.tipoMime = tipoMime;
        this.tamanoBytes = tamanoBytes;
    }

    /** Al corregir un documento vuelve a quedar pendiente de revisión. */
    public void volverAPendiente() {
        this.estado = EstadoDocumento.PENDIENTE;
        this.observacion = null;
    }

    public void cambiarEstado(EstadoDocumento estado, String observacion) {
        this.estado = estado;
        this.observacion = observacion;
    }

    // ---------- Getters ----------

    public Integer getId() {
        return id;
    }

    public Funcionario getFuncionario() {
        return funcionario;
    }

    public String getTitulo() {
        return titulo;
    }

    public TipoDocumento getTipo() {
        return tipo;
    }

    public EstadoDocumento getEstado() {
        return estado;
    }

    public String getNombreArchivo() {
        return nombreArchivo;
    }

    public String getArchivoAlmacenado() {
        return archivoAlmacenado;
    }

    public String getTipoMime() {
        return tipoMime;
    }

    public Long getTamanoBytes() {
        return tamanoBytes;
    }

    public LocalDate getFechaCarga() {
        return fechaCarga;
    }

    public String getCargadoPor() {
        return cargadoPor;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public String getObservacion() {
        return observacion;
    }
}
