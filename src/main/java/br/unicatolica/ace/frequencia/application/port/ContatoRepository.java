package br.unicatolica.ace.frequencia.application.port;

import br.unicatolica.ace.frequencia.domain.model.Contato;
import br.unicatolica.ace.frequencia.domain.model.Matricula;

import java.util.List;
import java.util.Map;

public interface ContatoRepository {

    Contato salvar(Contato contato);

    /** Contatos da matrícula, do mais recente para o mais antigo. */
    List<Contato> daMatricula(Matricula matricula);

    /** Último contato de cada matrícula (chave = id da matrícula); matrículas sem contato ficam de fora. */
    Map<Long, Contato> ultimosPorMatricula(List<Matricula> matriculas);
}
