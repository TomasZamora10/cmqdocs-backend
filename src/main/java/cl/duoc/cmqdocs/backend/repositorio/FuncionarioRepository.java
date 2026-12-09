package cl.duoc.cmqdocs.backend.repositorio;

import cl.duoc.cmqdocs.backend.modelo.Funcionario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FuncionarioRepository extends JpaRepository<Funcionario, Integer> {

    List<Funcionario> findAllByOrderByNombreAsc();
}
