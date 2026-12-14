package br.edu.ifpe.bemvi_api.api.profissional;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import br.edu.ifpe.bemvi_api.api.condicao.Condicao;
import br.edu.ifpe.bemvi_api.api.condicao.CondicaoRepository;
import br.edu.ifpe.bemvi_api.api.filho.Filho;
import br.edu.ifpe.bemvi_api.api.filho.FilhoRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProfissionalService {

    private final ProfissionalRepository profissionalRepository;
    private final CondicaoRepository condicaoRepository;
    private final FilhoRepository filhoRepository;

    @Transactional
    public ProfissionalDTO cadastrar(ProfissionalDTO dto) {
        List<Condicao> condicoes = condicaoRepository.findAllById(dto.getCondicoesIds());

        Profissional profissional = new Profissional();
        profissional.setNome(dto.getNome());
        profissional.setRegistroProfissional(dto.getRegistroProfissional());
        profissional.setCondicoes(condicoes);

        Profissional salvo = profissionalRepository.save(profissional);
        return ProfissionalDTO.toDTO(salvo);
    }

    public List<ProfissionalDTO> listar() {
        return profissionalRepository.findAll().stream()
                .map(ProfissionalDTO::toDTO)
                .collect(Collectors.toList());
    }

    public ProfissionalDTO buscarPorId(Long id) {
        Profissional profissional = profissionalRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Profissional não encontrado com id: " + id));
        return ProfissionalDTO.toDTO(profissional);
    }

    public List<ProfissionalDTO> buscarPorCondicao(Long condicaoId) {
        return profissionalRepository.findAll().stream()
                .filter(p -> p.getCondicoes() != null &&
                        p.getCondicoes().stream().anyMatch(c -> c.getId().equals(condicaoId)))
                .map(ProfissionalDTO::toDTO)
                .collect(Collectors.toList());
    }

    public List<ProfissionalDTO> buscarCompativeisComFilho(Long filhoId) {
        Filho filho = filhoRepository.findById(filhoId)
                .orElseThrow(() -> new EntityNotFoundException("Filho não encontrado com id: " + filhoId));

        List<Long> condicoesFilhoIds = filho.getCondicoes().stream()
                .map(Condicao::getId)
                .collect(Collectors.toList());

        return profissionalRepository.findAll().stream()
                .filter(p -> p.getCondicoes() != null &&
                        p.getCondicoes().stream().anyMatch(c -> condicoesFilhoIds.contains(c.getId())))
                .map(ProfissionalDTO::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public ProfissionalDTO atualizar(Long id, ProfissionalDTO dto) {
        Profissional profissional = profissionalRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Profissional não encontrado com id: " + id));

        List<Condicao> condicoes = condicaoRepository.findAllById(dto.getCondicoesIds());

        profissional.setNome(dto.getNome());
        profissional.setRegistroProfissional(dto.getRegistroProfissional());
        profissional.setCondicoes(condicoes);

        Profissional atualizado = profissionalRepository.save(profissional);
        return ProfissionalDTO.toDTO(atualizado);
    }

    @Transactional
    public void remover(Long id) {
        Profissional profissional = profissionalRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Profissional não encontrado com id: " + id));
        profissionalRepository.delete(profissional);
    }
}