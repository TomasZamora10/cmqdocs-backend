package cl.duoc.cmqdocs.backend.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

/** Funcionario del Área Salud. En el MVP todos los datos son ficticios. */
@Entity
@Table(name = "funcionarios")
public class Funcionario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 12)
    private String rut;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false, length = 120)
    private String cargo;

    @Column(nullable = false, length = 120)
    private String profesion;

    @Column(name = "centro_salud", nullable = false, length = 120)
    private String centroSalud;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_contrato", nullable = false, length = 20)
    private TipoContrato tipoContrato;

    @Column(name = "fecha_ingreso", nullable = false)
    private LocalDate fechaIngreso;

    @Column(nullable = false)
    private boolean activo;

    /** Requerido por JPA. */
    protected Funcionario() {
    }

    public Funcionario(String rut, String nombre, String cargo, String profesion, String centroSalud,
                       TipoContrato tipoContrato, LocalDate fechaIngreso, boolean activo) {
        this.rut = rut;
        this.nombre = nombre;
        this.cargo = cargo;
        this.profesion = profesion;
        this.centroSalud = centroSalud;
        this.tipoContrato = tipoContrato;
        this.fechaIngreso = fechaIngreso;
        this.activo = activo;
    }

    public Integer getId() {
        return id;
    }

    public String getRut() {
        return rut;
    }

    public String getNombre() {
        return nombre;
    }

    public String getCargo() {
        return cargo;
    }

    public String getProfesion() {
        return profesion;
    }

    public String getCentroSalud() {
        return centroSalud;
    }

    public TipoContrato getTipoContrato() {
        return tipoContrato;
    }

    public LocalDate getFechaIngreso() {
        return fechaIngreso;
    }

    public boolean isActivo() {
        return activo;
    }
}
