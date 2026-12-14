package br.edu.ifpe.bemvi_api.api.comentarioRelato;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class ComentarioRelatoDTO {

    private Long id;

    @NotBlank(message = "O texto do comentário é obrigatório")
    private String texto;

    private Boolean anonimo;

    @NotNull(message = "O relato é obrigatório")
    private Long relatoId;

    private Long maeId;
    private String maeNome;

    public static ComentarioRelatoDTO toDTO(ComentarioRelato entity) {
        if (entity == null) {
            return null;
        }
        ComentarioRelatoDTO dto = new ComentarioRelatoDTO();
        dto.setId(entity.getId());
        dto.setTexto(entity.getTexto());
        dto.setAnonimo(entity.getAnonimo());
        dto.setRelatoId(entity.getRelato() != null ? entity.getRelato().getId() : null);
        dto.setMaeId(entity.getMae() != null ? entity.getMae().getId() : null);
        dto.setMaeNome(entity.getMae() != null ? entity.getMae().getNome() : null);
        return dto;
    }
}