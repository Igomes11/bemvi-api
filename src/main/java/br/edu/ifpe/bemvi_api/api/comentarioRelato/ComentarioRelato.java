package br.edu.ifpe.bemvi_api.api.comentarioRelato;

import br.edu.ifpe.bemvi_api.api.maeCuidadora.MaeCuidadora;
import br.edu.ifpe.bemvi_api.api.relatoAvaliacao.RelatoAvaliacao;
import br.edu.ifpe.bemvi_api.util.EntidadeAuditavel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "comentario_relato")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ComentarioRelato extends EntidadeAuditavel {

    @Column(nullable = false, length = 600)
    private String texto;

    @Column(nullable = false)
    private Boolean anonimo = Boolean.FALSE;

    @ManyToOne
    @JoinColumn(name = "relato_id", nullable = false)
    private RelatoAvaliacao relato;

    @ManyToOne
    @JoinColumn(name = "mae_cuidadora_id")
    private MaeCuidadora mae;
}