package br.unicatolica.ace.frequencia.application.usecase;

import br.unicatolica.ace.frequencia.application.port.TurmaRepository;
import br.unicatolica.ace.frequencia.domain.model.Matricula;
import br.unicatolica.ace.frequencia.domain.model.NivelAlerta;
import br.unicatolica.ace.frequencia.domain.model.Turma;

import java.util.List;

/** Caso de uso: números dos cards do painel (alunos ativos, em atenção, em crítico, turmas lotadas). */
public class ConsultarResumoPainel {

    public record Resumo(long alunosAtivos, long emAtencao, long emCritico, long turmasLotadas, long totalTurmas) {
    }

    private final TurmaRepository turmas;
    private final ListarFaltosos listarFaltosos;

    public ConsultarResumoPainel(TurmaRepository turmas, ListarFaltosos listarFaltosos) {
        this.turmas = turmas;
        this.listarFaltosos = listarFaltosos;
    }

    public Resumo executar() {
        List<Turma> todas = turmas.listar();
        long alunosAtivos = todas.stream()
                .flatMap(t -> t.matriculasAtivas().stream())
                .map(Matricula::getAluno)
                .distinct()
                .count();
        ListarFaltosos.Resultado faltosos = listarFaltosos.executar(ListarFaltosos.Filtro.vazio());
        return new Resumo(alunosAtivos, faltosos.quantos(NivelAlerta.ATENCAO), faltosos.quantos(NivelAlerta.CRITICO),
                todas.stream().filter(Turma::isLotada).count(), todas.size());
    }
}
