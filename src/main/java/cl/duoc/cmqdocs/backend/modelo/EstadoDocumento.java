package cl.duoc.cmqdocs.backend.modelo;

public enum EstadoDocumento {
    PENDIENTE("Pendiente de validación"),
    APROBADO("Aprobado"),
    RECHAZADO("Rechazado");

    private final String etiqueta;

    EstadoDocumento(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
