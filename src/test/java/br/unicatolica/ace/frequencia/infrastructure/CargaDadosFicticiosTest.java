package br.unicatolica.ace.frequencia.infrastructure;

import br.unicatolica.ace.frequencia.application.usecase.ConsultarResumoPainel;
import br.unicatolica.ace.frequencia.application.usecase.ConsultarTurmas;
import br.unicatolica.ace.frequencia.application.usecase.GerenciarCiclos;
import br.unicatolica.ace.frequencia.application.usecase.ListarFaltosos;
import br.unicatolica.ace.frequencia.domain.model.Ciclo;
import br.unicatolica.ace.frequencia.domain.model.NivelAlerta;
import br.unicatolica.ace.frequencia.domain.model.Turma;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Sobe a aplicação no perfil dev (com a carga de dados fictícios) num banco em memória separado. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:carga;DB_CLOSE_DELAY=-1")
@ActiveProfiles("dev")
class CargaDadosFicticiosTest {

    @Autowired
    ConsultarResumoPainel resumoPainel;
    @Autowired
    ConsultarTurmas consultarTurmas;
    @Autowired
    GerenciarCiclos gerenciarCiclos;
    @Autowired
    ListarFaltosos listarFaltosos;

    @Test
    @DisplayName("a carga cria os cenários da demonstração sem violar nenhuma regra")
    void cenariosDaDemonstracao() {
        ConsultarResumoPainel.Resumo resumo = resumoPainel.executar();
        assertEquals(8L, resumo.totalTurmas());
        assertEquals(79L, resumo.alunosAtivos(), "80 alunos, 1 cancelado");
        assertEquals(5L, resumo.emCritico());
        assertEquals(6L, resumo.emAtencao());
        assertEquals(1L, resumo.turmasLotadas(), "Segunda 09–11 com 20/20 (RN01)");

        List<Turma> turmas = consultarTurmas.listar(null, null);
        assertTrue(turmas.stream().anyMatch(t -> t.avancadosAtivos() == Turma.LIMITE_AVANCADOS), "turma com 5/5 avançados (RN02)");
        assertEquals(80, turmas.stream().mapToInt(Turma::ocupacao).sum(), "81 matrículas (aluno rápido em 2 turmas), 1 cancelada");

        turmas.forEach(t -> assertEquals(1, t.matriculasAtivas().stream().map(m -> m.getCiclo().getId()).distinct().count(),
                "RN12: turma " + t.nome() + " com alunos de um ciclo só"));

        Ciclo laranja = gerenciarCiclos.listar().stream().filter(c -> c.getNome().equals("Laranja")).findFirst().orElseThrow();
        assertFalse(laranja.isAceitaMatriculas(), "Laranja encerrando (RN06)");

        List<ListarFaltosos.Faltoso> faltosos = listarFaltosos.executar(ListarFaltosos.Filtro.vazio()).faltosos();
        assertEquals(NivelAlerta.CRITICO, faltosos.get(0).situacao().nivel(), "CRÍTICO aparece primeiro");
        assertTrue(faltosos.stream().anyMatch(f -> f.ultimoContato() != null), "contatos já registrados aparecem");
    }
}
