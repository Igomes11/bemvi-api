package br.edu.ifpe.bemvi_api.api.comentarioRelato;

import java.util.List;
import org.springframework.stereotype.Service;
import br.edu.ifpe.bemvi_api.api.maeCuidadora.MaeCuidadora;
import br.edu.ifpe.bemvi_api.api.maeCuidadora.MaeCuidadoraRepository;
import br.edu.ifpe.bemvi_api.api.relatoAvaliacao.RelatoAvaliacao;
import br.edu.ifpe.bemvi_api.api.relatoAvaliacao.RelatoAvaliacaoRepository;
import jakarta.transaction.Transactional;

@Service
public class ComentarioRelatoService {

    private final ComentarioRelatoRepository repository;
    private final RelatoAvaliacaoRepository relatoRepository;
    private final MaeCuidadoraRepository maeCuidadoraRepository;

    public ComentarioRelatoService(
            ComentarioRelatoRepository repository,
            RelatoAvaliacaoRepository relatoRepository,
            MaeCuidadoraRepository maeCuidadoraRepository) {
        this.repository = repository;
        this.relatoRepository = relatoRepository;
        this.maeCuidadoraRepository = maeCuidadoraRepository;
    }

    @Transactional
    public ComentarioRelatoDTO cadastrar(ComentarioRelatoDTO dto) {
        RelatoAvaliacao relato = relatoRepository.findById(dto.getRelatoId())
                .orElseThrow(() -> new RuntimeException("Relato não encontrado"));

        ComentarioRelato comentario = new ComentarioRelato();
        comentario.setTexto(dto.getTexto());
        comentario.setAnonimo(dto.getAnonimo() != null ? dto.getAnonimo() : Boolean.FALSE);
        comentario.setRelato(relato);
        comentario.setHabilitado(true);

        if (dto.getMaeId() != null) {
            MaeCuidadora mae = maeCuidadoraRepository.findById(dto.getMaeId())
                    .orElseThrow(() -> new RuntimeException("Mãe cuidadora não encontrada"));
            comentario.setMae(mae);
            if (dto.getAnonimo() == null && mae.getModoAnonimo() != null) {
                comentario.setAnonimo(mae.getModoAnonimo());
            }
        }

        ComentarioRelato salvo = repository.save(comentario);
        return ComentarioRelatoDTO.toDTO(salvo);
    }

    public List<ComentarioRelatoDTO> listar() {
        return repository.findAll().stream()
                .map(ComentarioRelatoDTO::toDTO)
                .toList();
    }

    public List<ComentarioRelatoDTO> listarPorRelato(Long relatoId) {
        return repository.findByRelatoIdOrderByIdAsc(relatoId).stream()
                .map(ComentarioRelatoDTO::toDTO)
                .toList();
    }

    @Transactional
    public void remover(Long id) {
        repository.deleteById(id);
    }
}
