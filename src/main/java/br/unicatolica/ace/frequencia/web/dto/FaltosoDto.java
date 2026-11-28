package br.unicatolica.ace.frequencia.web.dto;

import br.unicatolica.ace.frequencia.application.usecase.ConsultarResumoPainel;
import br.unicatolica.ace.frequencia.application.usecase.ListarFaltosos;
import br.unicatolica.ace.frequencia.domain.model.Matricula;
import br.unicatolica.ace.frequencia.domain.model.NivelAlerta;
import br.unicatolica.ace.frequencia.domain.model.Turno;
import io.swagger.v3.oas.annotations.media.Schema;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

public final class FaltosoDto {

    private FaltosoDto() {
    }

    public record Lista(LocalDate de, LocalDate ate, int total, List<Item> faltosos) {

        public static Lista de(ListarFaltosos.Resultado r) {
            List<Item> itens = r.faltosos().stream().map(Item::de).toList();
            return new Lista(r.de(), r.ate(), itens.size(), itens);
        }
    }

    public record Item(Long matriculaId, String alunoNumero, String alunoNome, String telefone, String whatsapp,
                       @Schema(description = "Link que abre a conversa no WhatsApp com a mensagem pronta") String whatsappLink,
                       String mensagem, Long turmaId, String turmaNome, Turno turno, String cursoNome, String cicloNome,
                       String cicloCor, int faltasConsecutivas, int totalFaltas, LocalDate ultimaPresenca,
                       NivelAlerta nivel, ContatoDto.Resposta ultimoContato) {

        static Item de(ListarFaltosos.Faltoso f) {
            Matricula m = f.matricula();
            String whatsapp = m.getAluno().getTelefone().paraWhatsApp();
            String link = "https://wa.me/" + whatsapp + "?text="
                    + URLEncoder.encode(f.mensagem(), StandardCharsets.UTF_8).replace("+", "%20");
            return new Item(m.getId(), m.getAluno().getNumeroMatricula().valor(), m.getAluno().getNome(),
                    m.getAluno().getTelefone().formatado(), whatsapp, link, f.mensagem(), m.getTurma().getId(),
                    m.getTurma().nome(), m.getTurma().turno(), m.getCurso().getNome(), m.getCiclo().getNome(),
                    m.getCiclo().getCorHex(), f.situacao().faltasConsecutivas(), f.situacao().totalFaltas(),
                    f.situacao().ultimaPresenca(), f.situacao().nivel(), ContatoDto.Resposta.de(f.ultimoContato()));
        }
    }

    public record Resumo(long alunosAtivos, long emAtencao, long emCritico, long turmasLotadas, long totalTurmas) {

        public static Resumo de(ConsultarResumoPainel.Resumo r) {
            return new Resumo(r.alunosAtivos(), r.emAtencao(), r.emCritico(), r.turmasLotadas(), r.totalTurmas());
        }
    }
}
