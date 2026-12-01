package cl.duoc.dsy1105.rinconsur.service;

import cl.duoc.dsy1105.rinconsur.exception.ConflictException;
import cl.duoc.dsy1105.rinconsur.exception.ResourceNotFoundException;
import cl.duoc.dsy1105.rinconsur.model.Historial;
import cl.duoc.dsy1105.rinconsur.model.OccupancyRequest;
import cl.duoc.dsy1105.rinconsur.model.Probador;
import cl.duoc.dsy1105.rinconsur.model.ProbadorRequest;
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

/** Pruebas del CRUD y del flujo de estados de los probadores, contra H2 en memoria. */
@SpringBootTest
@Transactional
class ProbadorServiceTest {

    @Autowired private ProbadorService service;
    @Autowired private HistorialService historialService;

    private Probador nuevo(String name) {
        return service.create(new ProbadorRequest(name));
    }

    @Test
    void creaUnProbadorDisponible() {
        Probador creado = nuevo("  Probador A  ");

        assertNotNull(creado.getId());
        assertEquals("Probador A", creado.getName());
        assertEquals(Probador.AVAILABLE, creado.getStatus());
        assertEquals(creado.getId(), service.findById(creado.getId()).getId());
    }

    @Test
    void rechazaNombresRepetidos() {
        nuevo("Probador A");
        Probador otro = nuevo("Probador B");

        assertThrows(ConflictException.class, () -> nuevo("probador a"));
        assertThrows(ConflictException.class,
                () -> service.update(otro.getId(), new ProbadorRequest("PROBADOR A")));
    }

    @Test
    void renombraUnProbador() {
        Probador creado = nuevo("Probador A");

        Probador renombrado = service.update(creado.getId(), new ProbadorRequest("Probador VIP"));

        assertEquals("Probador VIP", renombrado.getName());
        assertTrue(service.findAll().stream().anyMatch(p -> "Probador VIP".equals(p.getName())));
    }

    @Test
    void ocuparAbreUnRegistroEnElHistorial() {
        Probador creado = nuevo("Probador A");

        Probador ocupado = service.occupy(creado.getId(), new OccupancyRequest(3, " Vestuario ", 1_000L));

        assertEquals(Probador.OCCUPIED, ocupado.getStatus());
        assertEquals(3, ocupado.getItemCount());
        assertEquals("Vestuario", ocupado.getCategory());
        assertEquals(1_000L, ocupado.getStartedAt());

        List<Historial> usos = historialService.findAll(creado.getId(), null, null);
        assertEquals(1, usos.size());
        assertEquals(1_000L, usos.get(0).getEntryTime());
        assertNull(usos.get(0).getExitTime());
        assertEquals(3, usos.get(0).getItemCount());
    }

    @Test
    void ocuparSinHoraUsaLaDelServidor() {
        Probador creado = nuevo("Probador A");
        long antes = System.currentTimeMillis();

        Probador ocupado = service.occupy(creado.getId(), new OccupancyRequest(1, "Calzado", null));

        assertTrue(ocupado.getStartedAt() >= antes);
    }

    @Test
    void noSePuedeOcuparUnProbadorQueNoEstaDisponible() {
        Probador creado = nuevo("Probador A");
        service.occupy(creado.getId(), new OccupancyRequest(3, "Vestuario", 1_000L));

        assertThrows(ConflictException.class,
                () -> service.occupy(creado.getId(), new OccupancyRequest(2, "Calzado", 2_000L)));
    }

    @Test
    void liberarCierraElRegistroYDejaElProbadorEnLimpieza() {
        Probador creado = nuevo("Probador A");
        service.occupy(creado.getId(), new OccupancyRequest(3, "Vestuario", 1_000L));

        Probador liberado = service.release(creado.getId());

        assertEquals(Probador.CLEANING, liberado.getStatus());
        assertEquals(0, liberado.getItemCount());
        assertNull(liberado.getStartedAt());
        Historial uso = historialService.findAll(creado.getId(), null, null).get(0);
        assertNotNull(uso.getExitTime());
        assertTrue(uso.getExitTime() >= uso.getEntryTime());

        assertEquals(Probador.AVAILABLE, service.finishCleaning(creado.getId()).getStatus());
    }

    @Test
    void lasTransicionesInvalidasSeRechazan() {
        Probador creado = nuevo("Probador A");

        assertThrows(ConflictException.class, () -> service.release(creado.getId()));
        assertThrows(ConflictException.class, () -> service.finishCleaning(creado.getId()));
    }

    @Test
    void marcaLaAlertaComoEnviada() {
        Probador creado = nuevo("Probador A");
        service.occupy(creado.getId(), new OccupancyRequest(3, "Vestuario", 1_000L));

        assertTrue(service.markAlert(creado.getId()).isAlertSent());
        // Al finalizar el uso la alerta vuelve a quedar apagada.
        assertFalse(service.release(creado.getId()).isAlertSent());
    }

    @Test
    void eliminarBorraTambienElHistorialDelProbador() {
        Probador creado = nuevo("Probador A");
        service.occupy(creado.getId(), new OccupancyRequest(3, "Vestuario", 1_000L));
        service.release(creado.getId());

        service.delete(creado.getId());

        assertThrows(ResourceNotFoundException.class, () -> service.findById(creado.getId()));
        assertTrue(historialService.findAll(creado.getId(), null, null).isEmpty());
    }

    @Test
    void noSePuedeEliminarUnProbadorOcupado() {
        Probador creado = nuevo("Probador A");
        service.occupy(creado.getId(), new OccupancyRequest(3, "Vestuario", 1_000L));

        assertThrows(ConflictException.class, () -> service.delete(creado.getId()));
    }

    @Test
    void unProbadorInexistenteDevuelve404() {
        assertThrows(ResourceNotFoundException.class, () -> service.findById(9_999));
        assertThrows(ResourceNotFoundException.class,
                () -> service.occupy(9_999, new OccupancyRequest(3, "Vestuario", 1_000L)));
    }
}
