package cl.duoc.dsy1105.rinconsur.service;

import cl.duoc.dsy1105.rinconsur.exception.BadRequestException;
import cl.duoc.dsy1105.rinconsur.exception.ConflictException;
import cl.duoc.dsy1105.rinconsur.exception.ResourceNotFoundException;
import cl.duoc.dsy1105.rinconsur.model.Historial;
import cl.duoc.dsy1105.rinconsur.model.HistorialRequest;
import cl.duoc.dsy1105.rinconsur.model.Probador;
import cl.duoc.dsy1105.rinconsur.repository.HistorialRepository;
import cl.duoc.dsy1105.rinconsur.repository.ProbadorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class HistorialService {

    private final HistorialRepository repository;
    private final ProbadorRepository probadorRepository;

    public HistorialService(HistorialRepository repository, ProbadorRepository probadorRepository) {
        this.repository = repository;
        this.probadorRepository = probadorRepository;
    }

    /** Lista el historial, del mas reciente al mas antiguo. Los tres filtros son opcionales. */
    @Transactional(readOnly = true)
    public List<Historial> findAll(Integer roomId, Long from, Long to) {
        return repository.findAllByOrderByEntryTimeDescIdDesc().stream()
                .filter(uso -> roomId == null || roomId.equals(uso.getRoomId()))
                .filter(uso -> from == null || uso.getEntryTime() >= from)
                .filter(uso -> to == null || uso.getEntryTime() < to)
                .toList();
    }

    @Transactional(readOnly = true)
    public Historial findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el registro de historial " + id));
    }

    /** Agrega un uso ya terminado. Los usos abiertos nacen al ocupar un probador. */
    @Transactional
    public Historial create(HistorialRequest request) {
        validarProbador(request.roomId());
        validarHoras(request.entryTime(), request.exitTime());
        return repository.save(new Historial(
                request.roomId(), request.entryTime(), request.exitTime(),
                request.itemCount(), request.category().trim()));
    }

    /**
     * Corrige un registro. Si el uso sigue abierto se actualiza tambien el probador,
     * para que la cantidad de prendas que muestra la app coincida con el historial.
     */
    @Transactional
    public Historial update(Long id, HistorialRequest request) {
        Historial uso = findById(id);
        String category = request.category().trim();

        if (uso.getExitTime() == null) {
            if (request.exitTime() != null || !uso.getRoomId().equals(request.roomId())) {
                throw new ConflictException(
                        "El uso sigue abierto: finalizalo desde el probador antes de cambiar su salida o su probador");
            }
            Probador probador = probadorRepository.findById(uso.getRoomId())
                    .orElseThrow(() -> new ResourceNotFoundException("No existe el probador " + uso.getRoomId()));
            probador.setItemCount(request.itemCount());
            probador.setCategory(category);
            probador.setStartedAt(request.entryTime());
            probadorRepository.save(probador);
        } else {
            validarProbador(request.roomId());
            validarHoras(request.entryTime(), request.exitTime());
            uso.setRoomId(request.roomId());
            uso.setExitTime(request.exitTime());
        }

        uso.setEntryTime(request.entryTime());
        uso.setItemCount(request.itemCount());
        uso.setCategory(category);
        uso.setWasEdited(true);
        return repository.save(uso);
    }

    @Transactional
    public void delete(Long id) {
        Historial uso = findById(id);
        if (uso.getExitTime() == null) {
            throw new ConflictException("El uso sigue abierto: finalizalo desde el probador antes de eliminarlo");
        }
        repository.delete(uso);
    }

    private void validarProbador(Integer roomId) {
        if (!probadorRepository.existsById(roomId)) {
            throw new ResourceNotFoundException("No existe el probador " + roomId);
        }
    }

    private void validarHoras(Long entryTime, Long exitTime) {
        if (exitTime == null) {
            throw new BadRequestException("La hora de salida es obligatoria en un uso terminado");
        }
        if (exitTime < entryTime) {
            throw new BadRequestException("La hora de salida no puede ser anterior a la de entrada");
        }
    }
}
