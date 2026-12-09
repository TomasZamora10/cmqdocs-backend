package cl.duoc.cmqdocs.backend.modelo;

/**
 * Perfiles del caso CMQ. Cada perfil tiene permisos diferenciados (mínimo privilegio).
 * Mismas reglas que el enum Rol de la app Android.
 */
public enum Rol {
    FUNCIONARIO("Funcionario"),
    ADMINISTRATIVO("Personal administrativo"),
    JEFATURA("Jefatura / Encargado de centro"),
    RRHH("Recursos Humanos"),
    ADMIN_TI("TI y Ciberseguridad");

    private final String etiqueta;

    Rol(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    /** Puede consultar expedientes de otros funcionarios (jefatura: solo su centro). */
    public boolean puedeVerFuncionarios() {
        return this == ADMINISTRATIVO || this == JEFATURA || this == RRHH;
    }

    /** Puede cargar documentos a nombre de otro funcionario. */
    public boolean puedeCargarParaOtros() {
        return this == ADMINISTRATIVO || this == RRHH;
    }

    /** Puede aprobar o rechazar documentos pendientes. */
    public boolean puedeValidar() {
        return this == JEFATURA || this == RRHH;
    }

    /** Puede revisar el registro de accesos (trazabilidad). */
    public boolean puedeVerAuditoria() {
        return this == ADMIN_TI;
    }

    /** Puede cargar documentos (propios o de otros). */
    public boolean puedeCargar() {
        return this == FUNCIONARIO || puedeCargarParaOtros();
    }
}
