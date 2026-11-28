package br.unicatolica.ace.frequencia.application.usecase;

import br.unicatolica.ace.frequencia.application.port.AulaRepository;
import br.unicatolica.ace.frequencia.application.port.ContatoRepository;
import br.unicatolica.ace.frequencia.application.port.TurmaRepository;
import br.unicatolica.ace.frequencia.domain.Cenario;
import br.unicatolica.ace.frequencia.domain.exception.DadoInvalidoException;
import br.unicatolica.ace.frequencia.domain.model.Aula;
import br.unicatolica.ace.frequencia.domain.model.CanalContato;
import br.unicatolica.ace.frequencia.domain.model.Contato;
import br.unicatolica.ace.frequencia.domain.model.Matricula;
import br.unicatolica.ace.frequencia.domain.model.NivelAlerta;
import br.unicatolica.ace.frequencia.domain.model.Presenca;
import br.unicatolica.ace.frequencia.domain.model.ResultadoContato;
import br.unicatolica.ace.frequencia.domain.model.StatusMatricula;
import br.unicatolica.ace.frequencia.domain.model.Turma;
import br.unicatolica.ace.frequencia.domain.model.Turno;
import br.unicatolica.ace.frequencia.domain.service.CalculadoraFaltas;
import br.unicatolica.ace.frequencia.domain.service.MensagemContato;
import br.unicatolica.ace.frequencia.domain.vo.Horario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static br.unicatolica.ace.frequencia.domain.Cenario.BASICO;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Painel de Faltosos com repositórios em memória (sem banco). */
class ListarFaltososTest {

    private static final ZoneId ZONA = ZoneId.of("America/Fortaleza");
    /** Sexta, 27/11/2026, 14h. */
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 27, 14, 0);
    /** As 4 últimas segundas: 02/11, 09/11, 16/11, 23/11. */
    private static final LocalDate[] SEGUNDAS = {
            LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 9), LocalDate.of(2026, 11, 16), LocalDate.of(2026, 11, 23)};

    private final List<Turma> turmas = new ArrayList<>();
    private final List<Aula> aulas = new ArrayList<>();
    private final Map<Long, Contato> ultimosContatos = new HashMap<>();
    private ListarFaltosos listarFaltosos;
    private long proximoId = 1;

    private Turma manha;
    private Turma noite;

    @BeforeEach
    void setUp() {
        TurmaRepository turmaRepo = new TurmaRepository() {
            public Optional<Turma> buscar(Long id) {
                return turmas.stream().filter(t -> t.getId().equals(id)).findFirst();
            }

            public List<Turma> listar() {
                return turmas;
            }

            public Turma salvar(Turma t) {
                return t;
            }
        };
        AulaRepository aulaRepo = new AulaRepository() {
            public Optional<Aula> buscar(Turma turma, LocalDate data) {
                return aulas.stream().filter(a -> a.getTurma().equals(turma) && a.getData().equals(data)).findFirst();
            }

            public List<Aula> listar(Turma turma, LocalDate de, LocalDate ate) {
                return aulas.stream()
                        .filter(a -> a.getTurma().equals(turma) && !a.getData().isBefore(de) && !a.getData().isAfter(ate))
                        .toList();
            }

            public Aula salvar(Aula aula) {
                return aula;
            }
        };
        ContatoRepository contatoRepo = new ContatoRepository() {
            public Contato salvar(Contato c) {
                return c;
            }

            public List<Contato> daMatricula(Matricula m) {
                return List.of();
            }

            public Map<Long, Contato> ultimosPorMatricula(List<Matricula> ms) {
                return ultimosContatos;
            }
        };
        listarFaltosos = new ListarFaltosos(turmaRepo, aulaRepo, contatoRepo, CalculadoraFaltas.padrao(),
                new MensagemContato(), Clock.fixed(AGORA.atZone(ZONA).toInstant(), ZONA));

        manha = new Turma(1L, DayOfWeek.MONDAY, Horario.de(9, 11));
        noite = new Turma(2L, DayOfWeek.MONDAY, Horario.de(19, 21));
        turmas.add(manha);
        turmas.add(noite);
    }

    private Matricula aluno(Turma turma, String nome) {
        Matricula m = new Matricula(proximoId++, Cenario.novoAluno(), turma, BASICO, Cenario.azul(),
                LocalDate.of(2026, 8, 3), StatusMatricula.ATIVA, null, null);
        turma.adicionarMatriculaExistente(m);
        return m;
    }

    /** Lança as 4 segundas da turma; para cada matrícula, 'P' = veio, 'F' = faltou, 'p' = só 1 hora. */
    private void chamadas(Turma turma, Map<Matricula, String> presencas) {
        for (int i = 0; i < SEGUNDAS.length; i++) {
            Aula aula = Aula.abrir(turma, SEGUNDAS[i], AGORA.toLocalDate());
            for (var e : presencas.entrySet()) {
                char c = e.getValue().charAt(i);
                Presenca h1 = c == 'P' || c == 'p' ? Presenca.PRESENTE : Presenca.FALTA;
                Presenca h2 = c == 'P' ? Presenca.PRESENTE : Presenca.FALTA;
                aula.registrar(e.getKey(), h1, h2, AGORA);
            }
            aulas.add(aula);
        }
    }

    @Test
    @DisplayName("lista ATENÇÃO e CRÍTICO, com CRÍTICO primeiro; quem veio ou teve presença parcial fica de fora")
    void listaEOrdena() {
        Matricula assiduo = aluno(manha, "assiduo");
        Matricula duas = aluno(manha, "duas");
        Matricula quatro = aluno(manha, "quatro");
        Matricula tres = aluno(noite, "tres");
        Matricula parcial = aluno(noite, "parcial");
        chamadas(manha, Map.of(assiduo, "PPPP", duas, "PPFF", quatro, "FFFF"));
        chamadas(noite, Map.of(tres, "PFFF", parcial, "FFFp"));

        ListarFaltosos.Resultado r = listarFaltosos.executar(ListarFaltosos.Filtro.vazio());

        assertEquals(List.of(quatro, tres, duas), r.faltosos().stream().map(ListarFaltosos.Faltoso::matricula).toList());
        assertEquals(NivelAlerta.CRITICO, r.faltosos().get(0).situacao().nivel());
        assertEquals(4, r.faltosos().get(0).situacao().faltasConsecutivas());
        assertEquals(NivelAlerta.ATENCAO, r.faltosos().get(2).situacao().nivel());
        assertEquals(SEGUNDAS[1], r.faltosos().get(2).situacao().ultimaPresenca());
        assertEquals(1L, r.quantos(NivelAlerta.ATENCAO));
        assertEquals(2L, r.quantos(NivelAlerta.CRITICO));
        assertEquals(AGORA.toLocalDate().minusWeeks(8), r.de());
    }

    @Test
    @DisplayName("mensagem pronta conforme o nível (CRÍTICO pergunta se vai continuar)")
    void mensagem() {
        Matricula quatro = aluno(manha, "quatro");
        chamadas(manha, Map.of(quatro, "FFFF"));

        String mensagem = listarFaltosos.executar(ListarFaltosos.Filtro.vazio()).faltosos().get(0).mensagem();

        assertTrue(mensagem.startsWith("Boa tarde, Aluno! Tudo bem? Sentimos sua falta"), mensagem);
        assertTrue(mensagem.contains("(segunda-feira 9h)"), mensagem);
    }

    @Test
    @DisplayName("filtros: turno, nível e mínimo de faltas seguidas")
    void filtros() {
        Matricula duas = aluno(manha, "duas");
        Matricula tres = aluno(noite, "tres");
        Matricula uma = aluno(noite, "uma");
        chamadas(manha, Map.of(duas, "PPFF"));
        chamadas(noite, Map.of(tres, "PFFF", uma, "PPPF"));

        assertEquals(List.of(tres), matriculas(new ListarFaltosos.Filtro(Turno.NOITE, null, null, null, null, null, null, null)));
        assertEquals(List.of(duas), matriculas(new ListarFaltosos.Filtro(null, null, null, null, null, null, null, NivelAlerta.ATENCAO)));
        assertEquals(List.of(tres), matriculas(new ListarFaltosos.Filtro(null, null, null, null, null, null, 3, null)));
        assertEquals(3, matriculas(new ListarFaltosos.Filtro(null, null, null, null, null, null, 1, null)).size());
        assertEquals(List.of(duas), matriculas(new ListarFaltosos.Filtro(null, 1L, null, null, null, null, null, null)));
    }

    @Test
    @DisplayName("período: aulas fora do período não contam")
    void periodo() {
        Matricula m = aluno(manha, "m");
        chamadas(manha, Map.of(m, "FFFP"));
        // até 16/11 o aluno tinha 3 faltas seguidas; com a aula de 23/11 ele voltou
        assertEquals(List.of(m), matriculas(new ListarFaltosos.Filtro(null, null, null, null, null, SEGUNDAS[2], null, null)));
        assertEquals(List.of(), matriculas(ListarFaltosos.Filtro.vazio()));
        assertThrows(DadoInvalidoException.class, () -> listarFaltosos.executar(
                new ListarFaltosos.Filtro(null, null, null, null, SEGUNDAS[3], SEGUNDAS[0], null, null)));
    }

    @Test
    @DisplayName("cancelados não aparecem; último contato vem junto")
    void canceladosEContato() {
        Matricula cancelado = aluno(manha, "c");
        Matricula ativo = aluno(manha, "a");
        chamadas(manha, Map.of(cancelado, "FFFF", ativo, "FFFF"));
        cancelado.cancelar("Mudou de cidade", AGORA.toLocalDate());
        Contato contato = new Contato(9L, ativo, AGORA.minusDays(1), CanalContato.WHATSAPP, ResultadoContato.SEM_RESPOSTA, null);
        ultimosContatos.put(ativo.getId(), contato);

        ListarFaltosos.Resultado r = listarFaltosos.executar(ListarFaltosos.Filtro.vazio());

        assertEquals(List.of(ativo), r.faltosos().stream().map(ListarFaltosos.Faltoso::matricula).toList());
        assertEquals(contato, r.faltosos().get(0).ultimoContato());
    }

    @Test
    @DisplayName("resumo dos cards: alunos ativos, atenção, crítico e turmas lotadas")
    void resumo() {
        Matricula duas = aluno(manha, "duas");
        Matricula tres = aluno(noite, "tres");
        chamadas(manha, Map.of(duas, "PPFF"));
        chamadas(noite, Map.of(tres, "FFFF"));
        for (int i = 0; i < 19; i++) {
            aluno(noite, "x");
        }
        TurmaRepository repo = new TurmaRepository() {
            public Optional<Turma> buscar(Long id) {
                return Optional.empty();
            }

            public List<Turma> listar() {
                return turmas;
            }

            public Turma salvar(Turma t) {
                return t;
            }
        };

        ConsultarResumoPainel.Resumo r = new ConsultarResumoPainel(repo, listarFaltosos).executar();

        assertEquals(21L, r.alunosAtivos());
        assertEquals(1L, r.emAtencao());
        assertEquals(1L, r.emCritico());
        assertEquals(1L, r.turmasLotadas());
        assertEquals(2L, r.totalTurmas());
    }

    private List<Matricula> matriculas(ListarFaltosos.Filtro f) {
        return listarFaltosos.executar(f).faltosos().stream().map(ListarFaltosos.Faltoso::matricula).toList();
    }
}
