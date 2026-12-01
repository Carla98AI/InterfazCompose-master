package cl.duoc.dsy1105.rinconsur.controller;

import cl.duoc.dsy1105.rinconsur.model.Historial;
import cl.duoc.dsy1105.rinconsur.model.HistorialRequest;
import cl.duoc.dsy1105.rinconsur.service.HistorialService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/historial")
@CrossOrigin(origins = "*")
public class HistorialController {

    private final HistorialService service;

    public HistorialController(HistorialService service) {
        this.service = service;
    }

    // GET /api/historial?roomId=1&from=...&to=...  (los tres filtros son opcionales)
    @GetMapping
    public List<Historial> getAll(
            @RequestParam(required = false) Integer roomId,
            @RequestParam(required = false) Long from,
            @RequestParam(required = false) Long to) {
        return service.findAll(roomId, from, to);
    }

    // GET /api/historial/{id}
    @GetMapping("/{id}")
    public Historial getById(@PathVariable Long id) {
        return service.findById(id);
    }

    // POST /api/historial
    @PostMapping
    public ResponseEntity<Historial> create(@Valid @RequestBody HistorialRequest request) {
        Historial created = service.create(request);
        return ResponseEntity.created(URI.create("/api/historial/" + created.getId())).body(created);
    }

    // PUT /api/historial/{id}
    @PutMapping("/{id}")
    public Historial update(@PathVariable Long id, @Valid @RequestBody HistorialRequest request) {
        return service.update(id, request);
    }

    // DELETE /api/historial/{id}
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
