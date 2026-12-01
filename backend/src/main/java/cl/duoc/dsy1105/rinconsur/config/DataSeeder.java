package cl.duoc.dsy1105.rinconsur.config;

import cl.duoc.dsy1105.rinconsur.model.Historial;
import cl.duoc.dsy1105.rinconsur.model.Probador;
import cl.duoc.dsy1105.rinconsur.repository.HistorialRepository;
import cl.duoc.dsy1105.rinconsur.repository.ProbadorRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Datos ficticios de demostracion. Solo se cargan si la tabla de probadores
 * esta vacia, asi que reiniciar el servidor no duplica ni restaura nada.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataSeeder implements CommandLineRunner {

    private final ProbadorRepository probadores;
    private final HistorialRepository historial;

    public DataSeeder(ProbadorRepository probadores, HistorialRepository historial) {
        this.probadores = probadores;
        this.historial = historial;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (probadores.count() > 0) return;

        long now = System.currentTimeMillis();
        long minute = 60_000L;

        for (int number = 1; number <= 8; number++) {
            Probador probador = new Probador("Probador %02d".formatted(number));
            if (number == 1) probador.occupy(4, "Vestuario", now - 36 * minute);
            if (number == 2) probador.occupy(2, "Calzado", now - 8 * minute);
            if (number == 8) probador.clear(Probador.CLEANING);
            probador = probadores.save(probador);

            // Cada ocupacion abierta tiene su registro en el historial.
            if (Probador.OCCUPIED.equals(probador.getStatus())) {
                historial.save(new Historial(probador.getId(), probador.getStartedAt(), null,
                        probador.getItemCount(), probador.getCategory()));
            }
            // Usos ya terminados, para que el historial tenga datos que corregir.
            if (number == 3) {
                historial.save(new Historial(probador.getId(), now - 95 * minute, now - 70 * minute, 5, "Vestuario"));
            }
            if (number == 8) {
                historial.save(new Historial(probador.getId(), now - 30 * minute, now - 12 * minute, 3, "Accesorios"));
            }
        }
    }
}
