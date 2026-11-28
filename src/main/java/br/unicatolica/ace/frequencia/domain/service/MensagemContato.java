package br.unicatolica.ace.frequencia.domain.service;

import br.unicatolica.ace.frequencia.domain.model.Aluno;
import br.unicatolica.ace.frequencia.domain.model.NivelAlerta;
import br.unicatolica.ace.frequencia.domain.model.Turma;

import java.time.DayOfWeek;
import java.time.LocalTime;

/**
 * Monta a mensagem pronta do WhatsApp para a recepção (GRASP Pure Fabrication).
 * Textos combinados com a equipe em 27/11, no tom que a New Center já usa:
 * ATENÇÃO = lembrete da próxima aula; CRÍTICO = perguntar se o aluno pretende continuar.
 */
public class MensagemContato {

    public String gerar(NivelAlerta nivel, Aluno aluno, Turma turma, LocalTime agora) {
        String abertura = "%s, %s! Tudo bem? ".formatted(saudacao(agora), primeiroNome(aluno.getNome()));
        String horario = diaPorExtenso(turma.getDiaSemana()) + " " + hora(turma.getHorario().inicio());
        if (nivel == NivelAlerta.CRITICO) {
            return abertura + "Sentimos sua falta nas últimas aulas (" + horario + "). "
                    + "Você pretende continuar o curso? Pode responder por aqui que a gente te ajuda.";
        }
        return abertura + "Estamos entrando em contato para avisar que haverá aula na próxima semana, " + horario + ".";
    }

    static String saudacao(LocalTime agora) {
        if (agora.isBefore(LocalTime.NOON)) {
            return "Bom dia";
        }
        return agora.isBefore(LocalTime.of(18, 0)) ? "Boa tarde" : "Boa noite";
    }

    static String primeiroNome(String nomeCompleto) {
        return nomeCompleto.trim().split("\\s+")[0];
    }

    /** Ex.: "segunda-feira", "sábado". */
    static String diaPorExtenso(DayOfWeek dia) {
        return switch (dia) {
            case MONDAY -> "segunda-feira";
            case TUESDAY -> "terça-feira";
            case WEDNESDAY -> "quarta-feira";
            case THURSDAY -> "quinta-feira";
            case FRIDAY -> "sexta-feira";
            case SATURDAY -> "sábado";
            case SUNDAY -> "domingo";
        };
    }

    /** Ex.: "17h" ou "17h30". */
    static String hora(LocalTime hora) {
        return hora.getMinute() == 0 ? hora.getHour() + "h" : "%dh%02d".formatted(hora.getHour(), hora.getMinute());
    }
}
