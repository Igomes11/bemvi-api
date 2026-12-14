package br.edu.ifpe.bemvi_api.api.agente;

import java.util.ArrayList;
import java.util.List;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AgenteChatRequest {

    @NotBlank(message = "A mensagem é obrigatória")
    private String mensagem;

    private ContextoAgente contexto;

    private List<TurnoChat> historico = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ContextoAgente {
        private String primeiroNome;
        private String condicaoFiltro;
        private List<String> condicoesFilho = new ArrayList<>();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TurnoChat {
        private String papel; // "usuario" ou "agente"
        private String texto;
    }
}