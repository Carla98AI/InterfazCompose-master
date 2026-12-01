package cl.duoc.dsy1105.rinconsur.service;

import cl.duoc.dsy1105.rinconsur.exception.BadRequestException;
import cl.duoc.dsy1105.rinconsur.exception.ConflictException;
import cl.duoc.dsy1105.rinconsur.exception.ResourceNotFoundException;
import cl.duoc.dsy1105.rinconsur.model.Historial;
import cl.duoc.dsy1105.rinconsur.model.HistorialRequest;
import cl.duoc.dsy1105.rinconsur.model.OccupancyRequest;
import cl.duoc.dsy1105.rinconsur.model.Probador;
import cl.duoc.dsy1105.rinconsur.model.ProbadorRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pruebas del CRUD del historial de usos, contra H2 en memoria. */
@SpringBootTest
@Transactional
class HistorialServiceTest {

    @Autowired private HistorialService service;
    @Autowired private ProbadorService probadorService;

    private Integer roomA;
    private Integer roomB;

    @BeforeEach
    void setUp() {
        roomA = probadorService.create(new ProbadorRequest("Probador A")).getId();
        roomB = probadorService.create(new ProbadorRequest("Probador B")).getId();
    }

    private Historial terminado(Integer roomId, long entry, long exit, int items) {
        return service.create(new HistorialRequest(roomId, entry, exit, items, "Vestuario"));
    }

    @Test
    void agregaUnUsoTerminado() {
        Historial creado = terminado(roomA, 1_000L, 5_000L, 4);

        assertNotNull(creado.getId());
        assertEquals(roomA, creado.getRoomId());
        assertEquals(4, creado.getItemCount());
        assertFalse(creado.isWasEdited());
        assertEquals(creado.getId(), service.findById(creado.getId()).getId());
    }

    @Test
    void rechazaUnUsoSinSalidaOConHorasInvertidas() {
        assertThrows(BadRequestException.class,
                () -> service.create(new HistorialRequest(roomA, 1_000L, null, 4, "Vestuario")));
        assertThrows(BadRequestException.class,
                () -> service.create(new HistorialRequest(roomA, 5_000L, 1_000L, 4, "Vestuario")));
    }

    @Test
    void rechazaUnProbadorInexistente() {
        assertThrows(ResourceNotFoundException.class,
                () -> service.create(new HistorialRequest(9_999, 1_000L, 5_000L, 4, "Vestuario")));
    }

    @Test
    void corrigeLasPrendasDeUnUsoQueYaTermino() {
        Historial creado = terminado(roomA, 1_000L, 5_000L, 4);

        Historial corregido = service.update(creado.getId(),
                new HistorialRequest(roomB, 2_000L, 6_000L, 7, " Calzado "));

        assertEquals(7, corregido.getItemCount());
        assertEquals("Calzado", corregido.getCategory());
        assertEquals(roomB, corregido.getRoomId());
        assertEquals(2_000L, corregido.getEntryTime());
        assertEquals(6_000L, corregido.getExitTime());
        assertTrue(corregido.isWasEdited());
    }

    @Test
    void corregirUnUsoAbiertoActualizaTambienElProbador() {
        probadorService.occupy(roomA, new OccupancyRequest(3, "Vestuario", 1_000L));
        Historial abierto = service.findAll(roomA, null, null).get(0);

        Historial corregido = service.update(abierto.getId(),
                new HistorialRequest(roomA, 1_500L, null, 6, "Calzado"));

        assertNull(corregido.getExitTime());
        assertTrue(corregido.isWasEdited());
        Probador probador = probadorService.findById(roomA);
        assertEquals(6, probador.getItemCount());
        assertEquals("Calzado", probador.getCategory());
        assertEquals(1_500L, probador.getStartedAt());
    }

    @Test
    void unUsoAbiertoNoPuedeCambiarSalidaNiProbador() {
        probadorService.occupy(roomA, new OccupancyRequest(3, "Vestuario", 1_000L));
        Long id = service.findAll(roomA, null, null).get(0).getId();

        assertThrows(ConflictException.class,
                () -> service.update(id, new HistorialRequest(roomA, 1_000L, 9_000L, 3, "Vestuario")));
        assertThrows(ConflictException.class,
                () -> service.update(id, new HistorialRequest(roomB, 1_000L, null, 3, "Vestuario")));
    }

    @Test
    void eliminaUnUsoTerminado() {
        Historial creado = terminado(roomA, 1_000L, 5_000L, 4);

        service.delete(creado.getId());

        assertThrows(ResourceNotFoundException.class, () -> service.findById(creado.getId()));
    }

    @Test
    void noEliminaUnUsoAbierto() {
        probadorService.occupy(roomA, new OccupancyRequest(3, "Vestuario", 1_000L));
        Long id = service.findAll(roomA, null, null).get(0).getId();

        assertThrows(ConflictException.class, () -> service.delete(id));
    }

    @Test
    void filtraPorProbadorYPorRangoDeHoras() {
        terminado(roomA, 1_000L, 2_000L, 1);
        terminado(roomA, 5_000L, 6_000L, 2);
        terminado(roomB, 5_500L, 6_500L, 3);

        List<Historial> todos = service.findAll(null, null, null);
        assertEquals(3, todos.size());
        // Orden: del mas reciente al mas antiguo.
        assertEquals(5_500L, todos.get(0).getEntryTime());

        assertEquals(2, service.findAll(roomA, null, null).size());
        assertEquals(2, service.findAll(null, 5_000L, null).size());
        assertEquals(1, service.findAll(null, null, 5_000L).size());
        assertEquals(1, service.findAll(roomA, 5_000L, 6_000L).size());
    }
}
