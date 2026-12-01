package cl.duoc.dsy1105.rinconsur.service;

import cl.duoc.dsy1105.rinconsur.exception.ConflictException;
import cl.duoc.dsy1105.rinconsur.exception.ResourceNotFoundException;
import cl.duoc.dsy1105.rinconsur.model.Historial;
import cl.duoc.dsy1105.rinconsur.model.OccupancyRequest;
import cl.duoc.dsy1105.rinconsur.model.Probador;
import cl.duoc.dsy1105.rinconsur.model.ProbadorRequest;
import cl.duoc.dsy1105.rinconsur.repository.HistorialRepository;
import cl.duoc.dsy1105.rinconsur.repository.ProbadorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProbadorService {

    private final ProbadorRepository repository;
    private final HistorialRepository historialRepository;

    public ProbadorService(ProbadorRepository repository, HistorialRepository historialRepository) {
        this.repository = repository;
        this.historialRepository = historialRepository;
    }

    @Transactional(readOnly = true)
    public List<Probador> findAll() {
        return repository.findAllByOrderByIdAsc();
    }

    @Transactional(readOnly = true)
    public Probador findById(Integer id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el probador " + id));
    }

    @Transactional
    public Probador create(ProbadorRequest request) {
        String name = request.name().trim();
        if (repository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Ya existe un probador llamado " + name);
        }
        return repository.save(new Probador(name));
    }

    @Transactional
    public Probador update(Integer id, ProbadorRequest request) {
        Probador probador = findById(id);
        String name = request.name().trim();
        if (repository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("Ya existe un probador llamado " + name);
        }
        probador.setName(name);
        return repository.save(probador);
    }

    /** Elimina el probador junto con su historial. No se permite si esta ocupado. */
    @Transactional
    public void delete(Integer id) {
        Probador probador = findById(id);
        if (Probador.OCCUPIED.equals(probador.getStatus())) {
            throw new ConflictException("No se puede eliminar un probador ocupado");
        }
        historialRepository.deleteByRoomId(id);
        repository.delete(probador);
    }

    /** Ocupa el probador y abre un registro nuevo en el historial, en la misma transaccion. */
    @Transactional
    public Probador occupy(Integer id, OccupancyRequest request) {
        Probador probador = findById(id);
        if (!Probador.AVAILABLE.equals(probador.getStatus())) {
            throw new ConflictException("El probador no esta disponible");
        }
        long startedAt = request.startedAt() != null && request.startedAt() > 0
                ? request.startedAt()
                : System.currentTimeMillis();
        String category = request.category().trim();
        probador.occupy(request.itemCount(), category, startedAt);
        historialRepository.save(new Historial(id, startedAt, null, request.itemCount(), category));
        return repository.save(probador);
    }

    /** Finaliza el uso: cierra el registro abierto del historial y deja el probador en limpieza. */
    @Transactional
    public Probador release(Integer id) {
        Probador probador = findById(id);
        if (!Probador.OCCUPIED.equals(probador.getStatus())) {
            throw new ConflictException("Solo se puede finalizar un probador ocupado");
        }
        historialRepository.findFirstByRoomIdAndExitTimeIsNullOrderByEntryTimeDescIdDesc(id)
                .ifPresent(uso -> {
                    uso.setExitTime(Math.max(System.currentTimeMillis(), uso.getEntryTime()));
                    historialRepository.save(uso);
                });
        probador.clear(Probador.CLEANING);
        return repository.save(probador);
    }

    @Transactional
    public Probador finishCleaning(Integer id) {
        Probador probador = findById(id);
        if (!Probador.CLEANING.equals(probador.getStatus())) {
            throw new ConflictException("El probador no esta marcado en limpieza");
        }
        probador.clear(Probador.AVAILABLE);
        return repository.save(probador);
    }

    @Transactional
    public Probador markAlert(Integer id) {
        Probador probador = findById(id);
        probador.setAlertSent(true);
        return repository.save(probador);
    }
}
