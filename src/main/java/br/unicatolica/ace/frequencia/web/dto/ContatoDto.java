package br.unicatolica.ace.frequencia.web.dto;

import br.unicatolica.ace.frequencia.domain.model.CanalContato;
import br.unicatolica.ace.frequencia.domain.model.Contato;
import br.unicatolica.ace.frequencia.domain.model.ResultadoContato;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public final class ContatoDto {

    private ContatoDto() {
    }

    public record Requisicao(
            @Schema(example = "WHATSAPP") @NotNull(message = "Informe o canal (WHATSAPP, LIGACAO ou PRESENCIAL).") CanalContato canal,
            @Schema(example = "LEMBRETE_ENVIADO") @NotNull(message = "Informe o resultado do contato.") ResultadoContato resultado,
            @Schema(example = "Disse que volta na segunda") String observacao) {
    }

    public record Resposta(Long id, Long matriculaId, LocalDateTime dataHora, CanalContato canal,
                           ResultadoContato resultado, String observacao) {

        public static Resposta de(Contato c) {
            return c == null ? null : new Resposta(c.getId(), c.getMatricula().getId(), c.getDataHora(), c.getCanal(),
                    c.getResultado(), c.getObservacao());
        }
    }
}
