package br.unicatolica.ace.frequencia.application.usecase;

import br.unicatolica.ace.frequencia.application.port.AulaRepository;
import br.unicatolica.ace.frequencia.application.port.ContatoRepository;
import br.unicatolica.ace.frequencia.application.port.TurmaRepository;
import br.unicatolica.ace.frequencia.domain.exception.DadoInvalidoException;
import br.unicatolica.ace.frequencia.domain.model.Aula;
import br.unicatolica.ace.frequencia.domain.model.Contato;
import br.unicatolica.ace.frequencia.domain.model.Matricula;
import br.unicatolica.ace.frequencia.domain.model.NivelAlerta;
import br.unicatolica.ace.frequencia.domain.model.Turma;
import br.unicatolica.ace.frequencia.domain.model.Turno;
import br.unicatolica.ace.frequencia.domain.service.CalculadoraFaltas;
import br.unicatolica.ace.frequencia.domain.service.FrequenciaNaAula;
import br.unicatolica.ace.frequencia.domain.service.MensagemContato;
import br.unicatolica.ace.frequencia.domain.service.SituacaoFrequencia;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Caso de uso principal do sistema: o Painel de Faltosos (RN09).
 * Para cada matrícula ativa, calcula as faltas no período e lista quem precisa de contato,
 * com o último contato registrado e a mensagem pronta para o WhatsApp.
 */
public class ListarFaltosos {

    /** Sem período informado, olha as últimas 8 semanas. */
    static final int SEMANAS_PADRAO = 8;

    /** Todos os campos são opcionais (null = sem filtro). */
    public record Filtro(Turno turno, Long turmaId, DayOfWeek diaSemana, Long cicloId, LocalDate de, LocalDate ate,
                         Integer minConsecutivas, NivelAlerta nivel) {

        public static Filtro vazio() {
            return new Filtro(null, null, null, null, null, null, null, null);
        }
    }

    public record Faltoso(Matricula matricula, SituacaoFrequencia situacao, Contato ultimoContato, String mensagem) {
    }

    public record Resultado(LocalDate de, LocalDate ate, List<Faltoso> faltosos) {

        public long quantos(NivelAlerta nivel) {
            return faltosos.stream().filter(f -> f.situacao().nivel() == nivel).count();
        }
    }

    private final TurmaRepository turmas;
    private final AulaRepository aulas;
    private final ContatoRepository contatos;
    private final CalculadoraFaltas calculadora;
    private final MensagemContato mensagens;
    private final Clock relogio;

    public ListarFaltosos(TurmaRepository turmas, AulaRepository aulas, ContatoRepository contatos,
                          CalculadoraFaltas calculadora, MensagemContato mensagens, Clock relogio) {
        this.turmas = turmas;
        this.aulas = aulas;
        this.contatos = contatos;
        this.calculadora = calculadora;
        this.mensagens = mensagens;
        this.relogio = relogio;
    }

    public Resultado executar(Filtro f) {
        LocalDate ate = f.ate() != null ? f.ate() : LocalDate.now(relogio);
        LocalDate de = f.de() != null ? f.de() : ate.minusWeeks(SEMANAS_PADRAO);
        if (ate.isBefore(de)) {
            throw new DadoInvalidoException("periodo", "A data final do período não pode ser antes da inicial.");
        }
        if (f.minConsecutivas() != null && f.minConsecutivas() < 1) {
            throw new DadoInvalidoException("minConsecutivas", "O mínimo de faltas seguidas deve ser 1 ou mais.");
        }
        LocalTime agora = LocalTime.now(relogio);

        List<Faltoso> encontrados = new ArrayList<>();
        for (Turma turma : turmasFiltradas(f)) {
            List<Aula> aulasDoPeriodo = aulas.listar(turma, de, ate);
            for (Matricula m : turma.matriculasAtivas()) {
                if (f.cicloId() != null && !f.cicloId().equals(m.getCiclo().getId())) {
                    continue;
                }
                SituacaoFrequencia situacao = calculadora.calcular(historico(m, aulasDoPeriodo));
                if (atende(f, situacao)) {
                    String mensagem = mensagens.gerar(situacao.nivel(), m.getAluno(), turma, agora);
                    encontrados.add(new Faltoso(m, situacao, null, mensagem));
                }
            }
        }

        Map<Long, Contato> ultimos = contatos.ultimosPorMatricula(encontrados.stream().map(Faltoso::matricula).toList());
        List<Faltoso> lista = encontrados.stream()
                .map(x -> new Faltoso(x.matricula(), x.situacao(), ultimos.get(x.matricula().getId()), x.mensagem()))
                .sorted(Comparator.comparing((Faltoso x) -> x.situacao().nivel()).reversed()
                        .thenComparing(x -> x.situacao().faltasConsecutivas(), Comparator.reverseOrder())
                        .thenComparing(x -> x.matricula().getAluno().getNome()))
                .toList();
        return new Resultado(de, ate, lista);
    }

    private List<Turma> turmasFiltradas(Filtro f) {
        return turmas.listar().stream()
                .filter(t -> f.turmaId() == null || f.turmaId().equals(t.getId()))
                .filter(t -> f.turno() == null || t.turno() == f.turno())
                .filter(t -> f.diaSemana() == null || t.getDiaSemana() == f.diaSemana())
                .toList();
    }

    private static List<FrequenciaNaAula> historico(Matricula m, List<Aula> aulasDoPeriodo) {
        return aulasDoPeriodo.stream()
                .flatMap(aula -> aula.registroDe(m).map(r -> FrequenciaNaAula.de(aula.getData(), r)).stream())
                .toList();
    }

    /** Sem filtro de mínimo, lista quem está em ATENÇÃO ou CRÍTICO. */
    private static boolean atende(Filtro f, SituacaoFrequencia s) {
        boolean pelaQuantidade = f.minConsecutivas() != null
                ? s.faltasConsecutivas() >= f.minConsecutivas()
                : s.precisaContato();
        return pelaQuantidade && (f.nivel() == null || s.nivel() == f.nivel());
    }
}
