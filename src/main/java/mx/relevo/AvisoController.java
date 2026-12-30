package mx.relevo;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

@RestController
@RequestMapping("/avisos")
class AvisoController {
    record Nuevo(String destino, String tipo, JsonNode datos) {
    }

    private final Avisos avisos;
    private final Destinos destinos;

    AvisoController(Avisos avisos, Destinos destinos) {
        this.avisos = avisos;
        this.destinos = destinos;
    }

    @PostMapping
    ResponseEntity<Aviso> crear(@RequestHeader("Idempotency-Key") String clave, @RequestBody Nuevo nuevo) {
        if (clave.isBlank() || clave.length() > 200 || nuevo.tipo() == null || nuevo.tipo().isBlank()
                || nuevo.destino() == null || nuevo.datos() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Faltan datos del aviso");
        }
        if (!destinos.permite(nuevo.destino())) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Destino no permitido");
        }
        String datos = nuevo.datos().toString();
        if (datos.length() > 64_000) {
            throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE, "Datos demasiado grandes");
        }
        boolean creado = avisos.guardar(UUID.randomUUID(), clave, nuevo.destino(), nuevo.tipo(), datos);
        Aviso aviso = avisos.igual(clave, nuevo.destino(), nuevo.tipo(), datos).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.CONFLICT, "Esa clave ya se usó con otro contenido"));
        return ResponseEntity.status(creado ? HttpStatus.ACCEPTED : HttpStatus.OK).body(aviso);
    }

    @GetMapping("/{id}")
    Aviso ver(@PathVariable UUID id) {
        return avisos.porId(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @PostMapping("/{id}/reintentar")
    Aviso reintentar(@PathVariable UUID id) {
        if (!avisos.reintentar(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Solo se reintentan avisos fallidos");
        }
        return ver(id);
    }
}
