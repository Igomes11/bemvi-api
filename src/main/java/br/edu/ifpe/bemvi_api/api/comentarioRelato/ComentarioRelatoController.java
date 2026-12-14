package br.edu.ifpe.bemvi_api.api.comentarioRelato;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/comentarios-relato")
@CrossOrigin
public class ComentarioRelatoController {

    private final ComentarioRelatoService service;

    public ComentarioRelatoController(ComentarioRelatoService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ComentarioRelatoDTO> cadastrar(@RequestBody @Valid ComentarioRelatoDTO dto) {
        return new ResponseEntity<>(service.cadastrar(dto), HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<ComentarioRelatoDTO>> listar() {
        return ResponseEntity.ok(service.listar());
    }

    @GetMapping("/relato/{relatoId}")
    public ResponseEntity<List<ComentarioRelatoDTO>> listarPorRelato(@PathVariable Long relatoId) {
        return ResponseEntity.ok(service.listarPorRelato(relatoId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        service.remover(id);
        return ResponseEntity.noContent().build();
    }
}