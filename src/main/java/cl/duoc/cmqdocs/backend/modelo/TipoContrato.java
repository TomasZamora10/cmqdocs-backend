package cl.duoc.cmqdocs.backend.modelo;

public enum TipoContrato {
    PLANTA("Planta"),
    PLAZO_FIJO("Plazo fijo"),
    HONORARIOS("Honorarios");

    private final String etiqueta;

    TipoContrato(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
