package br.unicatolica.ace.frequencia.domain.regra;

import br.unicatolica.ace.frequencia.domain.exception.RegraNegocioException;

import java.util.Objects;

/**
 * RN12: todos os alunos ativos de uma turma são do mesmo ciclo (cor).
 * Confirmada com a New Center: é pela cor da turma que a recepção sabe quando o curso começou e quando termina.
 * Turma sem alunos ativos aceita qualquer ciclo (início de um ciclo novo naquele horário).
 */
public class CicloUnicoNaTurmaRegra implements RegraMatricula {

    @Override
    public void validar(SolicitacaoMatricula s) {
        s.turma().cicloAtual()
                .filter(atual -> !Objects.equals(atual.getId(), s.ciclo().getId()))
                .ifPresent(atual -> {
                    throw new RegraNegocioException("RN12",
                            "A turma %s é do ciclo %s. Todos os alunos de um horário são da mesma cor: escolha o ciclo %s ou outra turma."
                                    .formatted(s.turma().nome(), atual.getNome(), atual.getNome()));
                });
    }
}
