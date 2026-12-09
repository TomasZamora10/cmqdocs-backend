package cl.duoc.cmqdocs.backend.dto;

import cl.duoc.cmqdocs.backend.modelo.TipoDocumento;

import java.time.LocalDate;

/** Cuerpo de PUT /api/documentos/{id}. fechaVencimiento en formato yyyy-MM-dd o null. */
public record DocumentoEdicionRequest(String titulo, TipoDocumento tipo, LocalDate fechaVencimiento) {
}
