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

    // 	Consulta información. GET /api/historial/{id}
    @GetMapping("/{id}")
    public Historial getById(@PathVariable Long id) {
        return service.findById(id);
    }

    //	Crea un registro nuevo.  POST /api/historial
    @PostMapping
    public ResponseEntity<Historial> create(@Valid @RequestBody HistorialRequest request) {
        Historial created = service.create(request);
        return ResponseEntity.created(URI.create("/api/historial/" + created.getId())).body(created);
    }

    //Actualiza un registro existente.  PUT /api/historial/{id}
    @PutMapping("/{id}")
    public Historial update(@PathVariable Long id, @Valid @RequestBody HistorialRequest request) {
        return service.update(id, request);
    }

    // 	Elimina un registro. DELETE /api/historial/{id}
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}




/*
 * ==========================================================
 * RINCÓN SUR - PRUEBAS POSTMAN: HISTORIAL DE PROBADORES
 * ==========================================================
 *
 * ==========================================================
 * PRUEBA 1 - CONSULTAR TODO EL HISTORIAL
 * ==========================================================
 *
 * MÉTODO: GET
 * URL: http://localhost:8080/api/historial
 * BODY: No necesita.
 *
 * ¿QUÉ HACE?
 * Consulta todos los registros del historial.
 *
 * RESULTADO ESPERADO:
 * 200 OK y una lista JSON.
 *
 * ==========================================================
 * PRUEBA 2 - CONSULTAR HISTORIAL DE UN PROBADOR
 * ==========================================================
 *
 * MÉTODO: GET
 * URL: http://localhost:8080/api/historial?roomId=1
 * BODY: No necesita.
 *
 * ¿QUÉ HACE?
 * Muestra únicamente los registros del probador 1.
 *
 * @RequestParam recibe roomId como parámetro opcional.
 *
 * RESULTADO ESPERADO:
 * 200 OK y una lista JSON filtrada.
 *
 * ==========================================================
 * PRUEBA 3 - CONSULTAR POR RANGO DE TIEMPO
 * ==========================================================
 *
 * MÉTODO: GET
 * URL:
 * http://localhost:8080/api/historial?from=1764500000000&to=1764600000000
 *
 * BODY: No necesita.
 *
 * ¿QUÉ HACE?
 * Solicita registros dentro del rango indicado.
 * Las fechas se expresan como números Long.
 *
 * RESULTADO ESPERADO:
 * 200 OK.
 *
 * ==========================================================
 * PRUEBA 4 - COMBINAR LOS TRES FILTROS
 * ==========================================================
 *
 * MÉTODO: GET
 * URL:
 * http://localhost:8080/api/historial?roomId=1&from=1764500000000&to=1764600000000
 *
 * BODY: No necesita.
 *
 * ¿QUÉ HACE?
 * Filtra por probador y rango de tiempo.
 *
 * Los tres filtros son opcionales en el Controller.
 *
 * RESULTADO ESPERADO:
 * 200 OK.
 *
 * ==========================================================
 * PRUEBA 5 - CONSULTAR REGISTRO POR ID
 * ==========================================================
 *
 * MÉTODO: GET
 * URL: http://localhost:8080/api/historial/1
 * BODY: No necesita.
 *
 * ¿QUÉ HACE?
 * Busca un registro específico del historial.
 *
 * @PathVariable recibe el ID desde la URL.
 *
 * RESULTADO ESPERADO:
 * 200 OK si el registro existe.
 *
 * ==========================================================
 * PRUEBA 6 - CREAR UN REGISTRO DE HISTORIAL
 * ==========================================================
 *
 * MÉTODO: POST
 * URL: http://localhost:8080/api/historial
 *
 * BODY > raw > JSON:
 *
 * {
 *   "roomId": 1,
 *   "entryTime": 1764500000000,
 *   "exitTime": 1764500900000,
 *   "itemCount": 3,
 *   "category": "Vestuario"
 * }
 *
 * ¿QUÉ HACE?
 * Envía los datos para crear un registro de historial.
 *
 * @RequestBody recibe el JSON convertido a
 * un objeto HistorialRequest.
 *
 * @Valid solicita validar sus restricciones.
 *
 * RESULTADO ESPERADO:
 * 201 Created si el registro es válido.
 *
 * IMPORTANTE:
 * El probador con roomId 1 debe existir.
 * Anotar el ID devuelto por el servidor.
 *
 * ==========================================================
 * PRUEBA 7 - MODIFICAR UN REGISTRO DE HISTORIAL
 * ==========================================================
 *
 * MÉTODO: PUT
 * URL: http://localhost:8080/api/historial/{id}
 *
 * Reemplazar {id} por el ID creado anteriormente.
 *
 * BODY > raw > JSON:
 *
 * {
 *   "roomId": 1,
 *   "entryTime": 1764500000000,
 *   "exitTime": 1764500900000,
 *   "itemCount": 2,
 *   "category": "Vestuario"
 * }
 *
 * ¿QUÉ HACE?
 * Modifica un registro del historial existente.
 *
 * Ejemplo:
 * Inicialmente se anotaron tres prendas,
 * pero realmente ingresaron dos.
 *
 * PARÁMETROS DEL MÉTODO:
 * id: Long = registro que será modificado.
 * request: HistorialRequest = nuevos datos.
 *
 * RESULTADO ESPERADO:
 * 200 OK si la actualización es válida.
 *
 * ==========================================================
 * PRUEBA 8 - ELIMINAR REGISTRO DE HISTORIAL
 * ==========================================================
 *
 * MÉTODO: DELETE
 * URL: http://localhost:8080/api/historial/{id}
 * BODY: No necesita.
 *
 * ¿QUÉ HACE?
 * Solicita eliminar un registro del historial.
 *
 * @PathVariable recibe el ID.
 *
 * RESULTADO ESPERADO:
 * 204 No Content si la eliminación es válida.
 *
 * IMPORTANTE:
 * Eliminar solamente registros creados para pruebas.
 *
 * ==========================================================
 * PRUEBA 9 - CONSULTAR UN ID INEXISTENTE
 * ==========================================================
 *
 * MÉTODO: GET
 * URL: http://localhost:8080/api/historial/999999
 *
 * ¿QUÉ HACE?
 * Comprueba el manejo de registros inexistentes.
 *
 * RESULTADO ESPERADO:
 * Normalmente 404 Not Found, si el Service
 * y el manejador de excepciones están configurados.
 *
 * ==========================================================
 * FIN DE LAS PRUEBAS DE HISTORIAL
 * ==========================================================
 */

