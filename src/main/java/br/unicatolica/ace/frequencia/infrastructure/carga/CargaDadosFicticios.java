package br.unicatolica.ace.frequencia.infrastructure.carga;

import br.unicatolica.ace.frequencia.application.usecase.CadastrarTurma;
import br.unicatolica.ace.frequencia.application.usecase.CancelarMatricula;
import br.unicatolica.ace.frequencia.application.usecase.GerenciarAlunos;
import br.unicatolica.ace.frequencia.application.usecase.GerenciarCiclos;
import br.unicatolica.ace.frequencia.application.usecase.GerenciarCursos;
import br.unicatolica.ace.frequencia.application.usecase.MatricularAluno;
import br.unicatolica.ace.frequencia.application.usecase.RegistrarChamada;
import br.unicatolica.ace.frequencia.application.usecase.RegistrarContato;
import br.unicatolica.ace.frequencia.domain.model.CanalContato;
import br.unicatolica.ace.frequencia.domain.model.CategoriaCurso;
import br.unicatolica.ace.frequencia.domain.model.Ciclo;
import br.unicatolica.ace.frequencia.domain.model.Curso;
import br.unicatolica.ace.frequencia.domain.model.Presenca;
import br.unicatolica.ace.frequencia.domain.model.ResultadoContato;
import br.unicatolica.ace.frequencia.domain.model.Turma;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Carga de DADOS FICTÍCIOS para a demonstração (perfil dev). Nenhum dado real da New Center (LGPD).
 * Só roda com o banco vazio. Usa os próprios casos de uso, então todas as regras de negócio valem aqui também.
 *
 * Cenários preparados:
 * - Segunda 09–11 com 20/20 alunos (RN01), incluindo faltosos que continuam ocupando a vaga (RN03)
 * - Segunda 19–21 com 5/5 alunos de cursos avançados (RN02)
 * - Um aluno de curso rápido em duas turmas de dias diferentes (RN04)
 * - Cada turma é de um ciclo (cor) só, como na planilha da New Center (RN12)
 * - Ciclo Laranja encerrando: tem alunos, mas não aceita novas matrículas (RN06)
 * - 6 semanas de chamadas com alunos em ATENÇÃO, em CRÍTICO, com presença parcial e uma matrícula cancelada (RN10)
 * - 5 alunos ainda sem matrícula, para demonstrar ao vivo os bloqueios da matrícula
 */
@Component
@Profile("dev")
public class CargaDadosFicticios implements CommandLineRunner {

    private static final Logger LOG = LoggerFactory.getLogger(CargaDadosFicticios.class);
    private static final int SEMANAS_DE_CHAMADA = 6;
    private static final int ALUNOS_SEM_MATRICULA = 5;

    private static final String[] NOMES = {
            "Ana", "Bruno", "Camila", "Daniel", "Elaine", "Fábio", "Gabriela", "Heitor", "Isabela", "João",
            "Karina", "Lucas", "Mariana", "Nathan", "Olívia", "Pedro", "Quésia", "Rafael", "Sofia", "Tiago",
            "Úrsula", "Vinícius", "Wesley", "Yasmin", "Alice", "Bernardo", "Clara", "Davi", "Emanuele", "Felipe",
            "Giovana", "Henrique", "Iara", "José", "Lara", "Miguel", "Nicole", "Otávio", "Paula", "Renato"};
    private static final String[] SOBRENOMES = {
            "Almeida Teste", "Barros Exemplo", "Cardoso Modelo", "Duarte Ficção", "Esteves Demo",
            "Freitas Amostra", "Gomes Simulado", "Holanda Fictício"};

    private final GerenciarCursos cursos;
    private final GerenciarCiclos ciclos;
    private final CadastrarTurma cadastrarTurma;
    private final GerenciarAlunos alunos;
    private final MatricularAluno matricular;
    private final RegistrarChamada chamada;
    private final RegistrarContato contatos;
    private final CancelarMatricula cancelar;
    private final Clock relogio;

    public CargaDadosFicticios(GerenciarCursos cursos, GerenciarCiclos ciclos, CadastrarTurma cadastrarTurma,
                               GerenciarAlunos alunos, MatricularAluno matricular, RegistrarChamada chamada,
                               RegistrarContato contatos, CancelarMatricula cancelar, Clock relogio) {
        this.cursos = cursos;
        this.ciclos = ciclos;
        this.cadastrarTurma = cadastrarTurma;
        this.alunos = alunos;
        this.matricular = matricular;
        this.chamada = chamada;
        this.contatos = contatos;
        this.cancelar = cancelar;
        this.relogio = relogio;
    }

    /** Uma vaga do plano: curso, ciclo e o padrão de presença das 6 últimas aulas (P veio, F faltou, p só 1 hora). */
    private record Vaga(Curso curso, Ciclo ciclo, String presencas) {
    }

    @Override
    public void run(String... args) {
        if (!cursos.listar().isEmpty()) {
            LOG.info("Banco já tem dados: carga de dados fictícios ignorada.");
            return;
        }
        LOG.info("Carregando dados FICTÍCIOS para demonstração...");
        Random sorteio = new Random(2026);

        Curso basico = curso("Básico", CategoriaCurso.BASICO, false);
        Curso basicoRapido = curso("Básico Rápido", CategoriaCurso.BASICO, true);
        Curso avancadoI = curso("Avançado I – Empresarial", CategoriaCurso.AVANCADO, false);
        Curso avancadoII = curso("Avançado II – Design Gráfico", CategoriaCurso.AVANCADO, false);
        Curso avancadoKids = curso("Avançado Kids", CategoriaCurso.AVANCADO, false);
        Curso avancadoRapido = curso("Avançado Rápido", CategoriaCurso.AVANCADO, true);

        Ciclo laranja = ciclo("Laranja", "#FB8C00", LocalDate.of(2025, 12, 1), LocalDate.of(2026, 12, 18));
        Ciclo amarela = ciclo("Amarela", "#FDD835", LocalDate.of(2026, 2, 2), LocalDate.of(2027, 1, 29));
        Ciclo verde = ciclo("Verde", "#43A047", LocalDate.of(2026, 4, 6), LocalDate.of(2027, 3, 31));
        Ciclo branca = ciclo("Branca", "#ECEFF1", LocalDate.of(2026, 6, 1), LocalDate.of(2027, 5, 31));
        Ciclo azul = ciclo("Azul", "#1E88E5", LocalDate.of(2026, 8, 3), LocalDate.of(2027, 7, 30));

        Turma seg09 = turma(DayOfWeek.MONDAY, 9, 11);
        Turma seg19 = turma(DayOfWeek.MONDAY, 19, 21);
        Turma ter13 = turma(DayOfWeek.TUESDAY, 13, 15);
        Turma qua09 = turma(DayOfWeek.WEDNESDAY, 9, 11);
        Turma qua17 = turma(DayOfWeek.WEDNESDAY, 17, 19);
        Turma qui15 = turma(DayOfWeek.THURSDAY, 15, 17);
        Turma sex07 = turma(DayOfWeek.FRIDAY, 7, 9);
        Turma sab09 = turma(DayOfWeek.SATURDAY, 9, 11);

        // ---- plano de vagas por turma (padrões especiais = cenários da demonstração) ----
        // RN12: cada turma (horário) é de um ciclo só, ou seja, todos os alunos começaram juntos
        Map<Turma, List<Vaga>> plano = new HashMap<>();
        plano.put(seg09, vagas(20, basico, amarela, sorteio, Map.of(
                0, avancadoI, 1, avancadoI, 2, avancadoII), Map.of(
                2, "PPFFFF", 5, "PPPPFF", 9, "PPPFFF")));
        plano.put(seg19, vagas(12, basico, verde, sorteio, Map.of(
                0, avancadoI, 1, avancadoII, 2, avancadoKids, 3, avancadoRapido, 4, avancadoI), Map.of(
                1, "PPPPFF", 7, "PFFFFF")));
        plano.put(ter13, vagas(8, basico, azul, sorteio, Map.of(), Map.of(3, "PPPPFF")));
        plano.put(qua09, vagas(9, basico, branca, sorteio, Map.of(), Map.of(
                0, "PPFFFF", 4, "PFFPFF", 6, "PPFFFp")));
        plano.put(qua17, vagas(8, basico, verde, sorteio, Map.of(0, avancadoII), Map.of(2, "PPPFFF")));
        plano.put(qui15, vagas(7, basico, azul, sorteio, Map.of(), Map.of(5, "PPPPFF")));
        plano.put(sex07, vagas(7, basico, laranja, sorteio, Map.of(), Map.of(1, "PFFFFF")));
        plano.put(sab09, vagas(8, avancadoKids, amarela, sorteio, Map.of(
                4, basico, 5, basico, 6, basico, 7, basico), Map.of(3, "PPPPFF", 6, "PPPPPF")));

        // ---- alunos e matrículas ----
        int[] sequencia = {0};
        Map<Turma, List<Long>> matriculasPorTurma = new HashMap<>();
        Map<Long, String> presencas = new HashMap<>();
        for (Turma turma : List.of(seg09, seg19, ter13, qua09, qua17, qui15, sex07, sab09)) {
            List<Long> ids = new ArrayList<>();
            for (Vaga vaga : plano.get(turma)) {
                String numero = novoAluno(sequencia, sorteio);
                Long id = matricularAluno(numero, turma, vaga.curso(), vaga.ciclo());
                ids.add(id);
                presencas.put(id, vaga.presencas());
            }
            matriculasPorTurma.put(turma, ids);
        }
        // RN04: aluno de curso rápido em duas turmas de dias diferentes (terça e quinta)
        String rapido = novoAluno(sequencia, sorteio);
        Long rapidoTerca = matricularAluno(rapido, ter13, basicoRapido, azul);
        Long rapidoQuinta = matricularAluno(rapido, qui15, basicoRapido, azul);
        matriculasPorTurma.get(ter13).add(rapidoTerca);
        matriculasPorTurma.get(qui15).add(rapidoQuinta);
        presencas.put(rapidoTerca, "PPPPPP");
        presencas.put(rapidoQuinta, "PPPpPP");

        // ---- 6 semanas de chamadas ----
        LocalDate ontem = LocalDate.now(relogio).minusDays(1);
        matriculasPorTurma.forEach((turma, ids) -> {
            LocalDate ultima = ontem.with(TemporalAdjusters.previousOrSame(turma.getDiaSemana()));
            for (int semana = 0; semana < SEMANAS_DE_CHAMADA; semana++) {
                LocalDate data = ultima.minusWeeks(SEMANAS_DE_CHAMADA - 1L - semana);
                int coluna = semana;
                List<RegistrarChamada.Marcacao> marcacoes = ids.stream()
                        .map(id -> marcacao(id, presencas.get(id).charAt(coluna)))
                        .toList();
                chamada.salvar(turma.getId(), data, marcacoes);
            }
        });

        // ---- contatos já feitos pela recepção ----
        contatos.registrar(matriculasPorTurma.get(seg09).get(2), new RegistrarContato.Comando(
                CanalContato.WHATSAPP, ResultadoContato.SEM_RESPOSTA, "Mensagem enviada, ainda sem resposta"));
        contatos.registrar(matriculasPorTurma.get(seg19).get(7), new RegistrarContato.Comando(
                CanalContato.LIGACAO, ResultadoContato.VAI_RETORNAR, "Disse que volta na próxima semana"));

        // ---- RN10: matrícula cancelada mantém o histórico ----
        cancelar.executar(matriculasPorTurma.get(qua09).get(0), "Mudou de cidade");

        // ---- alunos ainda sem matrícula, para demonstrar ao vivo o bloqueio do 21º aluno e do 6º avançado ----
        for (int i = 0; i < ALUNOS_SEM_MATRICULA; i++) {
            novoAluno(sequencia, sorteio);
        }

        // ---- RN06: ciclo Laranja passa a não aceitar matrículas (está encerrando) ----
        ciclos.atualizar(laranja.getId(), new GerenciarCiclos.Comando(laranja.getNome(), laranja.getCorHex(),
                laranja.getDataInicio(), laranja.getDataPrevistaTermino(), false));

        LOG.info("Dados fictícios carregados: 8 turmas, {} alunos ({} sem matrícula), {} semanas de chamadas.",
                sequencia[0], ALUNOS_SEM_MATRICULA, SEMANAS_DE_CHAMADA);
    }

    // ------------------------------------------------------------------ auxiliares

    private Curso curso(String nome, CategoriaCurso categoria, boolean rapido) {
        return cursos.cadastrar(new GerenciarCursos.Comando(nome, categoria, rapido));
    }

    private Ciclo ciclo(String nome, String cor, LocalDate inicio, LocalDate termino) {
        return ciclos.cadastrar(new GerenciarCiclos.Comando(nome, cor, inicio, termino, true));
    }

    private Turma turma(DayOfWeek dia, int inicio, int fim) {
        return cadastrarTurma.cadastrar(new CadastrarTurma.Comando(dia, LocalTime.of(inicio, 0), LocalTime.of(fim, 0)));
    }

    /**
     * @param cursoEspecial curso de posições específicas (as demais usam o curso padrão)
     * @param padraoEspecial padrão de presença de posições específicas (as demais: assíduas, com no máximo 1 falta solta)
     */
    private static List<Vaga> vagas(int quantidade, Curso padrao, Ciclo ciclo, Random sorteio,
                                    Map<Integer, Curso> cursoEspecial, Map<Integer, String> padraoEspecial) {
        List<Vaga> lista = new ArrayList<>();
        for (int i = 0; i < quantidade; i++) {
            Curso curso = cursoEspecial.getOrDefault(i, padrao);
            lista.add(new Vaga(curso, ciclo, padraoEspecial.getOrDefault(i, assiduo(sorteio))));
        }
        return lista;
    }

    /** Aluno assíduo: no máximo 1 falta solta nas 4 primeiras aulas e, às vezes, presença parcial. */
    private static String assiduo(Random sorteio) {
        char[] p = "PPPPPP".toCharArray();
        if (sorteio.nextInt(4) == 0) {
            p[sorteio.nextInt(4)] = 'F';
        }
        if (sorteio.nextInt(6) == 0) {
            p[4 + sorteio.nextInt(2)] = 'p';
        }
        return new String(p);
    }

    private String novoAluno(int[] sequencia, Random sorteio) {
        int n = ++sequencia[0];
        String numero = n % 9 == 0 ? (7100 + n) + "J" : String.valueOf(9000 + n);
        String nome = NOMES[(n - 1) % NOMES.length] + " " + SOBRENOMES[sorteio.nextInt(SOBRENOMES.length)];
        String telefone = "(88) 9 0000-%04d".formatted(n);
        alunos.cadastrar(new GerenciarAlunos.Comando(numero, nome, telefone, null));
        return numero;
    }

    /** Início = início do ciclo, mas recente o bastante para o término previsto (RN11) ainda estar no futuro. */
    private Long matricularAluno(String numero, Turma turma, Curso curso, Ciclo ciclo) {
        LocalDate minimo = LocalDate.now(relogio).minusMonths(curso.duracaoMeses() - 2L).withDayOfMonth(1);
        LocalDate inicio = ciclo.getDataInicio().isAfter(minimo) ? ciclo.getDataInicio() : minimo;
        return matricular.executar(new MatricularAluno.Comando(numero, turma.getId(), curso.getId(), ciclo.getId(),
                inicio)).getId();
    }

    private static RegistrarChamada.Marcacao marcacao(Long matriculaId, char c) {
        Presenca primeira = c == 'F' ? Presenca.FALTA : Presenca.PRESENTE;
        Presenca segunda = c == 'P' ? Presenca.PRESENTE : Presenca.FALTA;
        return new RegistrarChamada.Marcacao(matriculaId, primeira, segunda);
    }
}
