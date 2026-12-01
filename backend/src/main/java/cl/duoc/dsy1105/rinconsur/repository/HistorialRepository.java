package cl.duoc.dsy1105.rinconsur.repository;

import cl.duoc.dsy1105.rinconsur.model.Historial;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface HistorialRepository extends JpaRepository<Historial, Long> {

    List<Historial> findAllByOrderByEntryTimeDescIdDesc();

    /** Uso que sigue abierto (sin hora de salida) en un probador. */
    Optional<Historial> findFirstByRoomIdAndExitTimeIsNullOrderByEntryTimeDescIdDesc(Integer roomId);

    void deleteByRoomId(Integer roomId);
}
