package cl.duoc.dsy1105.rinconsur.repository;

import cl.duoc.dsy1105.rinconsur.model.Probador;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProbadorRepository extends JpaRepository<Probador, Integer> {

    List<Probador> findAllByOrderByIdAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Integer id);
}
