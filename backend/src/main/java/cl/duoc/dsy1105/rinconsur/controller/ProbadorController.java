package cl.duoc.dsy1105.rinconsur.controller;

import cl.duoc.dsy1105.rinconsur.model.OccupancyRequest;
import cl.duoc.dsy1105.rinconsur.model.Probador;
import cl.duoc.dsy1105.rinconsur.model.ProbadorRequest;
import cl.duoc.dsy1105.rinconsur.service.ProbadorService;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/probadores")
@CrossOrigin(origins = "*")
public class ProbadorController {

    private final ProbadorService service;

    public ProbadorController(ProbadorService service) {
        this.service = service;
    }

    // GET /api/probadores
    @GetMapping
    public List<Probador> getAll() {
        return service.findAll();
    }

    // GET /api/probadores/{id}
    @GetMapping("/{id}")
    public Probador getById(@PathVariable Integer id) {
        return service.findById(id);
    }

    // POST /api/probadores  { "name": "Probador 09" }
    @PostMapping
    public ResponseEntity<Probador> create(@Valid @RequestBody ProbadorRequest request) {
        Probador created = service.create(request);
        return ResponseEntity.created(URI.create("/api/probadores/" + created.getId())).body(created);
    }

    // PUT /api/probadores/{id}  { "name": "Probador VIP" }
    @PutMapping("/{id}")
    public Probador update(@PathVariable Integer id, @Valid @RequestBody ProbadorRequest request) {
        return service.update(id, request);
    }

    // DELETE /api/probadores/{id}
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Integer id) {
        service.delete(id);
    }

    // PUT /api/probadores/{id}/ocupar  { "itemCount": 3, "category": "Vestuario" }
    @PutMapping("/{id}/ocupar")
    public Probador occupy(@PathVariable Integer id, @Valid @RequestBody OccupancyRequest request) {
        return service.occupy(id, request);
    }

    // PUT /api/probadores/{id}/liberar
    @PutMapping("/{id}/liberar")
    public Probador release(@PathVariable Integer id) {
        return service.release(id);
    }

    // PUT /api/probadores/{id}/limpieza-completa
    @PutMapping("/{id}/limpieza-completa")
    public Probador finishCleaning(@PathVariable Integer id) {
        return service.finishCleaning(id);
    }

    // PUT /api/probadores/{id}/alerta
    @PutMapping("/{id}/alerta")
    public Probador markAlert(@PathVariable Integer id) {
        return service.markAlert(id);
    }
}
