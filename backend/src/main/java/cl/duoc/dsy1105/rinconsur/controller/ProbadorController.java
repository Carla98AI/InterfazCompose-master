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

// Identifica la clase como controlador de API REST.
@RestController
// Define la ruta base de los probadores.
@RequestMapping("/api/probadores")

// Permite solicitudes CORS desde cualquier origen.
@CrossOrigin(origins = "*")

// Clase pública que administra las solicitudes de probadores.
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

    // 	Consulta información.  GET /api/probadores/{id}
    @GetMapping("/{id}")
    public Probador getById(@PathVariable Integer id) {
        return service.findById(id);
    }

    // POST	Crea un registro nuevo.  /api/probadores  { "name": "Probador 09" }
    @PostMapping
    public ResponseEntity<Probador> create(@Valid @RequestBody ProbadorRequest request) {
        Probador created = service.create(request);
        return ResponseEntity.created(URI.create("/api/probadores/" + created.getId())).body(created);
    }

    //Actualiza un registro existente. PUT /api/probadores/{id}  { "name": "Probador VIP" }
    @PutMapping("/{id}")
    public Probador update(@PathVariable Integer id, @Valid @RequestBody ProbadorRequest request) {
        return service.update(id, request);
    }

    // Elimina un registro. DELETE /api/probadores/{id}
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



/*
 * ==========================================================
 * RINCÓN SUR - PRUEBAS POSTMAN: PROBADORES
 * ==========================================================
 * URL BASE: http://localhost:8080
 * ==========================================================
 * PRUEBA 1 - CONSULTAR TODOS LOS PROBADORES
 * ==========================================================
 *
 * MÉTODO: GET
 * URL: http://localhost:8080/api/probadores
 * BODY: No necesita.
 *
 * ¿QUÉ HACE?
 * Consulta los probadores registrados.
 *
 * RESULTADO ESPERADO:
 * 200 OK.
 *
 * ==========================================================
 * PRUEBA 2 - CONSULTAR PROBADOR POR ID
 * ==========================================================
 *
 * MÉTODO: GET
 * URL: http://localhost:8080/api/probadores/1
 * BODY: No necesita.
 *
 * ¿QUÉ HACE?
 * Consulta un probador específico.
 *
 * RESULTADO ESPERADO:
 * 200 OK si existe.
 *
 * ==========================================================
 * PRUEBA 3 - CREAR PROBADOR
 * ==========================================================
 *
 * MÉTODO: POST
 * URL: http://localhost:8080/api/probadores
 *
 * BODY > raw > JSON:
 *
 * {
 *   "name": "Probador Prueba Defensa"
 * }
 *
 * ¿QUÉ HACE?
 * Crea un probador mediante ProbadorService.
 *
 * @RequestBody transforma el JSON recibido
 * en un objeto ProbadorRequest.
 *
 * @Valid activa las validaciones definidas.
 *
 * RESULTADO ESPERADO:
 * 201 Created.
 *
 * Anotar el ID recibido.
 *
 * ==========================================================
 * PRUEBA 4 - MODIFICAR NOMBRE DEL PROBADOR
 * ==========================================================
 *
 * MÉTODO: PUT
 * URL: http://localhost:8080/api/probadores/{id}
 *
 * BODY > raw > JSON:
 *
 * {
 *   "name": "Probador Defensa Editado"
 * }
 *
 * ¿QUÉ HACE?
 * Actualiza los datos de un probador existente.
 *
 * PARÁMETROS:
 * id: Integer = probador que será modificado.
 * request: ProbadorRequest = nuevos datos.
 *
 * RESULTADO ESPERADO:
 * 200 OK si la modificación es válida.
 *
 * ==========================================================
 * PRUEBA 5 - OCUPAR UN PROBADOR
 * ==========================================================
 *
 * MÉTODO: PUT
 * URL: http://localhost:8080/api/probadores/{id}/ocupar
 *
 * BODY > raw > JSON:
 *
 * {
 *   "itemCount": 3,
 *   "category": "Vestuario"
 * }
 *
 * ¿QUÉ HACE?
 * Solicita ocupar un probador con tres prendas.
 *
 * @PathVariable recibe el ID del probador.
 * @RequestBody recibe OccupancyRequest.
 *
 * RESULTADO ESPERADO:
 * 200 OK si se cumplen las reglas del Service.
 *
 * ==========================================================
 * PRUEBA 6 - MARCAR ALERTA
 * ==========================================================
 *
 * MÉTODO: PUT
 * URL: http://localhost:8080/api/probadores/{id}/alerta
 * BODY: No necesita.
 *
 * ¿QUÉ HACE?
 * Solicita marcar una alerta en el probador.
 *
 * RESULTADO ESPERADO:
 * 200 OK si la operación es válida.
 *
 * ==========================================================
 * PRUEBA 7 - LIBERAR PROBADOR
 * ==========================================================
 *
 * MÉTODO: PUT
 * URL: http://localhost:8080/api/probadores/{id}/liberar
 * BODY: No necesita.
 *
 * ¿QUÉ HACE?
 * Solicita liberar el probador.
 *
 * RESULTADO ESPERADO:
 * 200 OK si la operación es válida.
 *
 * ==========================================================
 * PRUEBA 8 - COMPLETAR LIMPIEZA
 * ==========================================================
 *
 * MÉTODO: PUT
 * URL:
 * http://localhost:8080/api/probadores/{id}/limpieza-completa
 *
 * BODY: No necesita.
 *
 * ¿QUÉ HACE?
 * Solicita finalizar la limpieza del probador.
 *
 * RESULTADO ESPERADO:
 * 200 OK si la operación es válida.
 *
 * ==========================================================
 * PRUEBA 9 - ELIMINAR PROBADOR
 * ==========================================================
 *
 * MÉTODO: DELETE
 * URL: http://localhost:8080/api/probadores/{id}
 * BODY: No necesita.
 *
 * ¿QUÉ HACE?
 * Solicita eliminar un probador existente.
 *
 * @ResponseStatus(HttpStatus.NO_CONTENT)
 * indica respuesta 204 cuando termina correctamente.
 *
 * RESULTADO ESPERADO:
 * 204 No Content.
 *
 * IMPORTANTE:
 * Eliminar solamente probadores de prueba.
 *
 * ==========================================================
 * PRUEBA 10 - CONSULTAR PROBADOR INEXISTENTE
 * ==========================================================
 *
 * MÉTODO: GET
 * URL: http://localhost:8080/api/probadores/999999
 *
 * ¿QUÉ HACE?
 * Comprueba el manejo de registros inexistentes.
 *
 * RESULTADO ESPERADO:
 * Normalmente 404 Not Found, dependiendo
 * del manejo de excepciones del backend.
 *
 * ==========================================================
 * FIN DE LAS PRUEBAS DE PROBADORES
 * ==========================================================
 */
