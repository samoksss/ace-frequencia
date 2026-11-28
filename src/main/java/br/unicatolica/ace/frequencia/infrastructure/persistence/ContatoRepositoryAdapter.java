package br.unicatolica.ace.frequencia.infrastructure.persistence;

import br.unicatolica.ace.frequencia.application.port.ContatoRepository;
import br.unicatolica.ace.frequencia.domain.model.Contato;
import br.unicatolica.ace.frequencia.domain.model.Matricula;
import br.unicatolica.ace.frequencia.infrastructure.persistence.entity.ContatoEntity;
import br.unicatolica.ace.frequencia.infrastructure.persistence.jpa.ContatoJpa;
import br.unicatolica.ace.frequencia.infrastructure.persistence.jpa.MatriculaJpa;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
@Transactional(readOnly = true)
public class ContatoRepositoryAdapter implements ContatoRepository {

    private final ContatoJpa contatoJpa;
    private final MatriculaJpa matriculaJpa;

    public ContatoRepositoryAdapter(ContatoJpa contatoJpa, MatriculaJpa matriculaJpa) {
        this.contatoJpa = contatoJpa;
        this.matriculaJpa = matriculaJpa;
    }

    @Override
    @Transactional
    public Contato salvar(Contato c) {
        ContatoEntity salvo = contatoJpa.save(new ContatoEntity(
                matriculaJpa.findById(c.getMatricula().getId()).orElseThrow(),
                c.getDataHora(), c.getCanal(), c.getResultado(), c.getObservacao()));
        return paraDominio(salvo, c.getMatricula());
    }

    @Override
    public List<Contato> daMatricula(Matricula matricula) {
        return contatoJpa.findByMatriculaIdOrderByDataHoraDesc(matricula.getId()).stream()
                .map(e -> paraDominio(e, matricula))
                .toList();
    }

    @Override
    public Map<Long, Contato> ultimosPorMatricula(List<Matricula> matriculas) {
        if (matriculas.isEmpty()) {
            return Map.of();
        }
        Map<Long, Matricula> porId = matriculas.stream()
                .collect(Collectors.toMap(Matricula::getId, Function.identity(), (a, b) -> a));
        Map<Long, ContatoEntity> ultimos = contatoJpa.findByMatriculaIdIn(porId.keySet()).stream()
                .collect(Collectors.toMap(ContatoEntity::getMatriculaId, Function.identity(),
                        (a, b) -> Comparator.comparing(ContatoEntity::getDataHora).compare(a, b) >= 0 ? a : b));
        Map<Long, Contato> resultado = new HashMap<>();
        ultimos.forEach((id, e) -> resultado.put(id, paraDominio(e, porId.get(id))));
        return resultado;
    }

    private static Contato paraDominio(ContatoEntity e, Matricula matricula) {
        return new Contato(e.getId(), matricula, e.getDataHora(), e.getCanal(), e.getResultado(), e.getObservacao());
    }
}
