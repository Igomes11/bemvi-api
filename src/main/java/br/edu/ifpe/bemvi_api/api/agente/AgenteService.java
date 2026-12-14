package br.edu.ifpe.bemvi_api.api.agente;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import br.edu.ifpe.bemvi_api.api.agente.AgenteChatResponse.ProfissionalSugeridoDTO;
import br.edu.ifpe.bemvi_api.api.profissional.Profissional;
import br.edu.ifpe.bemvi_api.api.profissional.ProfissionalRepository;
import br.edu.ifpe.bemvi_api.api.relatoAvaliacao.RelatoAvaliacao;
import br.edu.ifpe.bemvi_api.api.relatoAvaliacao.RelatoAvaliacaoRepository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class AgenteService {

    private final ProfissionalRepository profissionalRepository;
    private final RelatoAvaliacaoRepository relatoRepository;
    private final ObjectMapper objectMapper;
    private final GeminiProperties geminiProperties;
    private final HttpClient httpClient;

    public AgenteService(
            ProfissionalRepository profissionalRepository,
            RelatoAvaliacaoRepository relatoRepository,
            ObjectMapper objectMapper,
            GeminiProperties geminiProperties) {
        this.profissionalRepository = profissionalRepository;
        this.relatoRepository = relatoRepository;
        this.objectMapper = objectMapper;
        this.geminiProperties = geminiProperties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    public AgenteChatResponse responder(AgenteChatRequest request) {
        List<Profissional> profissionais = profissionalRepository.findAll();
        List<RelatoAvaliacao> relatos = relatoRepository.findAll();

        String baseConhecimento = montarResumoRede(profissionais, relatos, request);
        List<ProfissionalSugeridoDTO> sugestoes = selecionarSugestoesRelevantes(
                request.getMensagem(), profissionais, relatos);

        String apiKey = geminiProperties.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            AgenteChatResponse fallback = new AgenteChatResponse();
            fallback.setResposta(
                    "O assistente ainda não tem uma chave de API configurada no servidor (gemini.api-key). "
                            + "Enquanto isso, pode utilizar os filtros de condição e pesquisa na página para explorar os especialistas e relatos da rede.");
            fallback.setProfissionaisSugeridos(sugestoes);
            return fallback;
        }

        try {
            String textoGerado = chamarGemini(request, baseConhecimento);
            AgenteChatResponse resposta = new AgenteChatResponse();
            resposta.setResposta(textoGerado);
            resposta.setProfissionaisSugeridos(sugestoes);
            return resposta;
        } catch (Exception ex) {
            AgenteChatResponse erroAmigavel = new AgenteChatResponse();
            erroAmigavel.setResposta(
                    "Tive um problema momentâneo ao gerar a resposta com o modelo de IA. "
                            + "Pode consultar diretamente os especialistas e relatos apresentados no ecrã.");
            erroAmigavel.setProfissionaisSugeridos(sugestoes);
            return erroAmigavel;
        }
    }

    private String montarResumoRede(
            List<Profissional> profissionais,
            List<RelatoAvaliacao> relatos,
            AgenteChatRequest request) {

        Map<Long, List<RelatoAvaliacao>> relatosPorProf = relatos.stream()
                .filter(r -> r.getProfissional() != null && r.getProfissional().getId() != null)
                .collect(Collectors.groupingBy(r -> r.getProfissional().getId()));

        StringBuilder sb = new StringBuilder();
        sb.append("=== DADOS REAIS DA REDE BEMVI (PERNAMBUCO) ===\n");

        if (request.getContexto() != null) {
            if (request.getContexto().getPrimeiroNome() != null && !request.getContexto().getPrimeiroNome().isBlank()) {
                sb.append("Usuária: ").append(request.getContexto().getPrimeiroNome()).append("\n");
            }
            if (request.getContexto().getCondicaoFiltro() != null && !request.getContexto().getCondicaoFiltro().isBlank()) {
                sb.append("Filtro ativo de condição: ").append(request.getContexto().getCondicaoFiltro()).append("\n");
            }
            if (request.getContexto().getCondicoesFilho() != null && !request.getContexto().getCondicoesFilho().isEmpty()) {
                sb.append("Condições do filho selecionado: ")
                        .append(String.join(", ", request.getContexto().getCondicoesFilho()))
                        .append("\n");
            }
        }

        sb.append("\nProfissionais cadastrados:\n");
        for (Profissional p : profissionais) {
            if (Boolean.FALSE.equals(p.getHabilitado())) {
                continue;
            }
            String especialidades = (p.getCondicoes() == null || p.getCondicoes().isEmpty())
                    ? "Não informadas"
                    : p.getCondicoes().stream()
                            .map(c -> c.getNome())
                            .collect(Collectors.joining(", "));

            List<RelatoAvaliacao> rels = relatosPorProf.getOrDefault(p.getId(), List.of());
            double media = rels.isEmpty()
                    ? 0.0
                    : rels.stream()
                            .mapToInt(r -> r.getNota() != null ? r.getNota() : 0)
                            .average()
                            .orElse(0.0);

            sb.append("- ID ").append(p.getId())
                    .append(" | Nome: ").append(p.getNome())
                    .append(" | Registro: ").append(p.getRegistroProfissional())
                    .append(" | Condições/Especialidades: ").append(especialidades)
                    .append(" | Total de relatos: ").append(rels.size());

            if (!rels.isEmpty()) {
                sb.append(" | Média de nota: ").append(String.format("%.1f/5.0", media));
                String trechos = rels.stream()
                        .limit(3)
                        .map(r -> {
                            String autora = Boolean.TRUE.equals(r.getAnonimo()) || r.getMae() == null
                                    ? "Mãe atípica"
                                    : r.getMae().getNome();
                            return "[" + autora + ", nota " + r.getNota() + "]: " + r.getComentario();
                        })
                        .collect(Collectors.joining(" ; "));
                sb.append(" | Relatos: ").append(trechos);
            }
            sb.append("\n");
        }

        return sb.toString();
    }

    private List<ProfissionalSugeridoDTO> selecionarSugestoesRelevantes(
            String mensagem,
            List<Profissional> profissionais,
            List<RelatoAvaliacao> relatos) {

        String termo = mensagem == null ? "" : mensagem.toLowerCase();
        Map<Long, Double> medias = new HashMap<>();

        relatos.stream()
                .filter(r -> r.getProfissional() != null && r.getProfissional().getId() != null)
                .collect(Collectors.groupingBy(r -> r.getProfissional().getId()))
                .forEach((id, lista) -> {
                    double m = lista.stream()
                            .mapToInt(r -> r.getNota() != null ? r.getNota() : 0)
                            .average()
                            .orElse(0.0);
                    medias.put(id, m);
                });

        List<Profissional> filtrados = profissionais.stream()
                .filter(p -> !Boolean.FALSE.equals(p.getHabilitado()))
                .filter(p -> {
                    if (termo.isBlank()) return true;
                    boolean bateCondicao = p.getCondicoes() != null && p.getCondicoes().stream()
                            .anyMatch(c -> c.getNome() != null && termo.contains(c.getNome().toLowerCase()));
                    boolean bateNome = p.getNome() != null && termo.contains(p.getNome().toLowerCase());
                    return bateCondicao || bateNome;
                })
                .sorted((a, b) -> Double.compare(
                        medias.getOrDefault(b.getId(), 0.0),
                        medias.getOrDefault(a.getId(), 0.0)))
                .limit(3)
                .toList();

        List<ProfissionalSugeridoDTO> dtos = new ArrayList<>();
        for (Profissional p : filtrados) {
            dtos.add(new ProfissionalSugeridoDTO(p.getId(), p.getNome(), p.getRegistroProfissional()));
        }
        return dtos;
    }

    private String chamarGemini(AgenteChatRequest request, String baseConhecimento) throws Exception {
        String systemInstruction = """
                Você é o Assistente de Acolhimento do BemVi, uma plataforma comunitária de mães atípicas e rede de apoio em Pernambuco.
                Regras obrigatórias:
                1. Responda sempre em português claro, empático, acolhedor e acessível, sem jargões técnicos desnecessários.
                2. Baseie-se APENAS nos dados reais fornecidos da rede BemVi. Nunca invente profissionais, registros ou avaliações que não constem nos dados.
                3. Deixe claro quando um resumo vem de relatos da comunidade e lembre com gentileza que a plataforma não faz diagnóstico médico ou terapêutico.
                4. Respeite o anonimato: nunca exponha dados pessoais sensíveis.
                5. Seja direto e útil para ajudar a mãe na navegação e escolha de especialistas.
                """;

        List<ConteudoGeminiDTO> listaConteudos = new ArrayList<>();

        if (request.getHistorico() != null) {
            for (AgenteChatRequest.TurnoChat turno : request.getHistorico()) {
                String role = "usuario".equalsIgnoreCase(turno.getPapel()) ? "user" : "model";
                listaConteudos.add(new ConteudoGeminiDTO(role, List.of(new ParteGeminiDTO(turno.getTexto()))));
            }
        }

        String promptFinal = baseConhecimento
                + "\n=== PERGUNTA ATUAL ===\n"
                + request.getMensagem();

        listaConteudos.add(new ConteudoGeminiDTO("user", List.of(new ParteGeminiDTO(promptFinal))));

        ConteudoGeminiDTO instrucaoSistema = new ConteudoGeminiDTO(
                null,
                List.of(new ParteGeminiDTO(systemInstruction)));

        CorpoGeminiDTO corpoRequisicao = new CorpoGeminiDTO(instrucaoSistema, listaConteudos);

        String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                + geminiProperties.getModel()
                + ":generateContent?key="
                + geminiProperties.getApiKey();

        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(25))
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(corpoRequisicao)))
                .build();

        HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new RuntimeException("Falha HTTP ao chamar Gemini: " + response.statusCode());
        }

        JsonNode root = objectMapper.readTree(response.body());
        JsonNode textNode = root.path("candidates")
                .path(0)
                .path("content")
                .path("parts")
                .path(0)
                .path("text");

        String texto = textNode.asString("");
        if (texto.isBlank()) {
            throw new RuntimeException("Resposta vazia do modelo");
        }

        return texto.trim();
    }

    public record ParteGeminiDTO(String text) {
    }

    public record ConteudoGeminiDTO(String role, List<ParteGeminiDTO> parts) {
    }

    public record CorpoGeminiDTO(ConteudoGeminiDTO system_instruction, List<ConteudoGeminiDTO> contents) {
    }
}