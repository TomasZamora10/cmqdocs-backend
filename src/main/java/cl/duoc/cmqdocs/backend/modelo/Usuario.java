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

/**
 * Cuenta de acceso. La contraseña se guarda solo como hash BCrypt.
 * Los métodos puede...() son las mismas reglas de permisos que la clase Usuario de la app Android.
 */
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false, unique = true, length = 120)
    private String correo;

    @Column(name = "clave_hash", nullable = false, length = 100)
    private String claveHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Rol rol;

    /** Si el usuario también es funcionario, ID de su expediente. */
    @Column(name = "funcionario_id")
    private Integer funcionarioId;

    /** Las jefaturas solo ven funcionarios de su centro. */
    @Column(name = "centro_salud", length = 120)
    private String centroSalud;

    @Column(name = "intentos_fallidos", nullable = false)
    private int intentosFallidos;

    @Column(name = "bloqueado_hasta")
    private LocalDateTime bloqueadoHasta;

    /** Requerido por JPA. */
    protected Usuario() {
    }

    public Usuario(String nombre, String correo, String claveHash, Rol rol, Integer funcionarioId, String centroSalud) {
        this.nombre = nombre;
        this.correo = correo;
        this.claveHash = claveHash;
        this.rol = rol;
        this.funcionarioId = funcionarioId;
        this.centroSalud = centroSalud;
    }

    // ---------- Reglas de permisos ----------

    public boolean puedeVerExpediente(Funcionario funcionario) {
        return switch (rol) {
            case FUNCIONARIO -> funcionarioId != null && funcionarioId.equals(funcionario.getId());
            case JEFATURA -> centroSalud != null && centroSalud.equals(funcionario.getCentroSalud());
            case ADMINISTRATIVO, RRHH -> true;
            case ADMIN_TI -> false;
        };
    }

    public boolean puedeCargarEn(Integer idFuncionario) {
        return rol.puedeCargarParaOtros()
                || (rol.puedeCargar() && funcionarioId != null && funcionarioId.equals(idFuncionario));
    }

    /** Regla de negocio: un documento aprobado ya no se edita ni se elimina (trazabilidad). */
    public boolean puedeGestionar(Documento documento) {
        return documento.getEstado() != EstadoDocumento.APROBADO
                && puedeCargarEn(documento.getFuncionario().getId());
    }

    // ---------- Bloqueo por intentos fallidos ----------

    public boolean estaBloqueado(LocalDateTime ahora) {
        return bloqueadoHasta != null && bloqueadoHasta.isAfter(ahora);
    }

    /** Suma un intento fallido y bloquea la cuenta al llegar a [maxIntentos]. */
    public void registrarIntentoFallido(int maxIntentos, LocalDateTime bloquearHasta) {
        intentosFallidos++;
        if (intentosFallidos >= maxIntentos) {
            bloqueadoHasta = bloquearHasta;
            intentosFallidos = 0;
        }
    }

    public void reiniciarIntentos() {
        intentosFallidos = 0;
        bloqueadoHasta = null;
    }

    // ---------- Getters ----------

    public Integer getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getCorreo() {
        return correo;
    }

    public String getClaveHash() {
        return claveHash;
    }

    public Rol getRol() {
        return rol;
    }

    public Integer getFuncionarioId() {
        return funcionarioId;
    }

    public String getCentroSalud() {
        return centroSalud;
    }

    public int getIntentosFallidos() {
        return intentosFallidos;
    }

    public LocalDateTime getBloqueadoHasta() {
        return bloqueadoHasta;
    }
}
