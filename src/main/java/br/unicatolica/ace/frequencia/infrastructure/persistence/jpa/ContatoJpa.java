package br.unicatolica.ace.frequencia.infrastructure.persistence.jpa;

import br.unicatolica.ace.frequencia.infrastructure.persistence.entity.ContatoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ContatoJpa extends JpaRepository<ContatoEntity, Long> {

    List<ContatoEntity> findByMatriculaIdOrderByDataHoraDesc(Long matriculaId);

    List<ContatoEntity> findByMatriculaIdIn(Collection<Long> matriculaIds);
}
