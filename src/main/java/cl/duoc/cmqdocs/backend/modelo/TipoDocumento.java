package cl.duoc.cmqdocs.backend.modelo;

public enum TipoDocumento {
    CONTRATO("Contrato", false),
    ANEXO("Anexo de contrato", false),
    DECRETO("Decreto / Resolución", false),
    PERMISO("Permiso / Autorización", true),
    CERTIFICADO("Certificado", true),
    CAPACITACION("Capacitación", false),
    OTRO("Otro antecedente", false);

    private final String etiqueta;
    private final boolean requiereVencimiento;

    TipoDocumento(String etiqueta, boolean requiereVencimiento) {
        this.etiqueta = etiqueta;
        this.requiereVencimiento = requiereVencimiento;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public boolean requiereVencimiento() {
        return requiereVencimiento;
    }
}
