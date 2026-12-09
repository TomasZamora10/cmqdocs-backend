package cl.duoc.cmqdocs.backend.modelo;

public enum AccionAuditoria {
    INICIO_SESION("Inicio de sesión"),
    INTENTO_FALLIDO("Intento de acceso fallido"),
    CIERRE_SESION("Cierre de sesión"),
    CONSULTA("Consulta"),
    APERTURA_ARCHIVO("Apertura / descarga de archivo"),
    CARGA("Carga de documento"),
    EDICION("Edición de documento"),
    ELIMINACION("Eliminación de documento"),
    APROBACION("Aprobación"),
    RECHAZO("Rechazo"),
    ACCESO_DENEGADO("Acceso denegado");

    private final String etiqueta;

    AccionAuditoria(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
