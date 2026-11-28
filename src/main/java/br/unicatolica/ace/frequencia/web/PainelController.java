package br.unicatolica.ace.frequencia.web;

import br.unicatolica.ace.frequencia.application.usecase.ConsultarResumoPainel;
import br.unicatolica.ace.frequencia.application.usecase.ListarFaltosos;
import br.unicatolica.ace.frequencia.domain.model.NivelAlerta;
import br.unicatolica.ace.frequencia.domain.model.Turno;
import br.unicatolica.ace.frequencia.web.dto.FaltosoDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.DayOfWeek;
import java.time.LocalDate;

@RestController
@RequestMapping("/api")
@Tag(name = "Painel de Faltosos", description = "Quem precisa de contato da recepção (RN09)")
public class PainelController {

    private final ListarFaltosos listarFaltosos;
    private final ConsultarResumoPainel consultarResumo;

    public PainelController(ListarFaltosos listarFaltosos, ConsultarResumoPainel consultarResumo) {
        this.listarFaltosos = listarFaltosos;
        this.consultarResumo = consultarResumo;
    }

    @GetMapping("/faltosos")
    @Operation(summary = "Listar alunos faltosos",
            description = "Padrão: últimas 8 semanas, alunos em ATENÇÃO (2 faltas seguidas) ou CRÍTICO (3+). "
                    + "Ordenado com CRÍTICO primeiro e depois por mais faltas seguidas.")
    public FaltosoDto.Lista faltosos(@RequestParam(required = false) Turno turno,
                                     @RequestParam(required = false) Long turmaId,
                                     @RequestParam(required = false) DayOfWeek diaSemana,
                                     @RequestParam(required = false) Long cicloId,
                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
                                     @RequestParam(required = false) Integer minConsecutivas,
                                     @RequestParam(required = false) NivelAlerta nivel) {
        return FaltosoDto.Lista.de(listarFaltosos.executar(new ListarFaltosos.Filtro(
                turno, turmaId, diaSemana, cicloId, de, ate, minConsecutivas, nivel)));
    }

    @GetMapping("/painel/resumo")
    @Operation(summary = "Números dos cards do painel")
    public FaltosoDto.Resumo resumo() {
        return FaltosoDto.Resumo.de(consultarResumo.executar());
    }
}
