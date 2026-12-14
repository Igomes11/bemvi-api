package br.edu.ifpe.bemvi_api.api.agente;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/agente")
@CrossOrigin
public class AgenteController {

    private final AgenteService agenteService;

    public AgenteController(AgenteService agenteService) {
        this.agenteService = agenteService;
    }

    @PostMapping("/chat")
    public ResponseEntity<AgenteChatResponse> chat(@RequestBody @Valid AgenteChatRequest request) {
        return ResponseEntity.ok(agenteService.responder(request));
    }
}