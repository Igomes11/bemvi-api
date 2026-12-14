package br.edu.ifpe.bemvi_api.api.comentarioRelato;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComentarioRelatoRepository extends JpaRepository<ComentarioRelato, Long> {
    List<ComentarioRelato> findByRelatoIdOrderByIdAsc(Long relatoId);
}