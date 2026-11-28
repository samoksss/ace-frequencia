package br.unicatolica.ace.frequencia.domain.service;

import br.unicatolica.ace.frequencia.domain.model.Aluno;
import br.unicatolica.ace.frequencia.domain.model.NivelAlerta;
import br.unicatolica.ace.frequencia.domain.model.Turma;
import br.unicatolica.ace.frequencia.domain.vo.Horario;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Textos combinados com a equipe em 27/11. */
class MensagemContatoTest {

    private final MensagemContato mensagens = new MensagemContato();
    private final Aluno ana = Aluno.novo("9001", "Ana Fictícia Souza", "(88) 9 0000-0001");
    private final Turma segunda17 = new Turma(1L, DayOfWeek.MONDAY, Horario.de(17, 19));

    @Test
    @DisplayName("ATENÇÃO: lembrete da próxima aula, com saudação pela hora, primeiro nome, dia e horário")
    void atencao() {
        assertEquals("Boa tarde, Ana! Tudo bem? Estamos entrando em contato para avisar que haverá aula na próxima "
                        + "semana, segunda-feira 17h.",
                mensagens.gerar(NivelAlerta.ATENCAO, ana, segunda17, LocalTime.of(14, 30)));
    }

    @Test
    @DisplayName("CRÍTICO: pergunta se o aluno pretende continuar o curso")
    void critico() {
        assertEquals("Bom dia, Ana! Tudo bem? Sentimos sua falta nas últimas aulas (segunda-feira 17h). "
                        + "Você pretende continuar o curso? Pode responder por aqui que a gente te ajuda.",
                mensagens.gerar(NivelAlerta.CRITICO, ana, segunda17, LocalTime.of(8, 0)));
    }

    @Test
    @DisplayName("saudação: bom dia até 11h59, boa tarde até 17h59, boa noite a partir das 18h")
    void saudacao() {
        assertEquals("Bom dia", MensagemContato.saudacao(LocalTime.of(11, 59)));
        assertEquals("Boa tarde", MensagemContato.saudacao(LocalTime.NOON));
        assertEquals("Boa tarde", MensagemContato.saudacao(LocalTime.of(17, 59)));
        assertEquals("Boa noite", MensagemContato.saudacao(LocalTime.of(18, 0)));
    }

    @Test
    @DisplayName("sábado e horário quebrado: 'sábado 9h30'")
    void sabado() {
        Turma sabado = new Turma(2L, DayOfWeek.SATURDAY, new Horario(LocalTime.of(9, 30), LocalTime.of(11, 30)));
        assertEquals("Boa noite, Ana! Tudo bem? Estamos entrando em contato para avisar que haverá aula na próxima "
                        + "semana, sábado 9h30.",
                mensagens.gerar(NivelAlerta.ATENCAO, ana, sabado, LocalTime.of(19, 0)));
    }
}
