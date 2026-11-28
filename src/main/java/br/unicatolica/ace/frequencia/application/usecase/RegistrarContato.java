package br.unicatolica.ace.frequencia.application.usecase;

import br.unicatolica.ace.frequencia.application.exception.RecursoNaoEncontradoException;
import br.unicatolica.ace.frequencia.application.port.ContatoRepository;
import br.unicatolica.ace.frequencia.application.port.MatriculaRepository;
import br.unicatolica.ace.frequencia.domain.model.CanalContato;
import br.unicatolica.ace.frequencia.domain.model.Contato;
import br.unicatolica.ace.frequencia.domain.model.Matricula;
import br.unicatolica.ace.frequencia.domain.model.ResultadoContato;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/** Caso de uso: registrar que a recepção falou com o aluno (substitui o "OK / AVISADO" da planilha). */
public class RegistrarContato {

    public record Comando(CanalContato canal, ResultadoContato resultado, String observacao) {
    }

    private final MatriculaRepository matriculas;
    private final ContatoRepository contatos;
    private final Clock relogio;

    public RegistrarContato(MatriculaRepository matriculas, ContatoRepository contatos, Clock relogio) {
        this.matriculas = matriculas;
        this.contatos = contatos;
        this.relogio = relogio;
    }

    public Contato registrar(Long matriculaId, Comando c) {
        Matricula matricula = matricula(matriculaId);
        return contatos.salvar(new Contato(null, matricula, LocalDateTime.now(relogio), c.canal(), c.resultado(),
                c.observacao()));
    }

    public List<Contato> listar(Long matriculaId) {
        return contatos.daMatricula(matricula(matriculaId));
    }

    private Matricula matricula(Long id) {
        return matriculas.buscar(id).orElseThrow(() -> new RecursoNaoEncontradoException("Matrícula", id));
    }
}
