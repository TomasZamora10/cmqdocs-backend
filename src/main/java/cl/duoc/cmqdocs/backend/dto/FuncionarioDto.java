package cl.duoc.cmqdocs.backend.dto;

import cl.duoc.cmqdocs.backend.modelo.Funcionario;
import cl.duoc.cmqdocs.backend.modelo.TipoContrato;

import java.time.LocalDate;

/** Las fechas viajan como texto ISO (yyyy-MM-dd), igual que en la app. */
public record FuncionarioDto(
        Integer id,
        String rut,
        String nombre,
        String cargo,
        String profesion,
        String centroSalud,
        TipoContrato tipoContrato,
        LocalDate fechaIngreso,
        boolean activo
) {
    public static FuncionarioDto desde(Funcionario f) {
        return new FuncionarioDto(f.getId(), f.getRut(), f.getNombre(), f.getCargo(), f.getProfesion(),
                f.getCentroSalud(), f.getTipoContrato(), f.getFechaIngreso(), f.isActivo());
    }
}
