package br.unicatolica.ace.frequencia.web;

import br.unicatolica.ace.frequencia.application.usecase.RegistrarContato;
import br.unicatolica.ace.frequencia.web.dto.ContatoDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/matriculas/{matriculaId}/contatos")
@Tag(name = "Contatos", description = "Registro de contato da recepção com o aluno")
public class ContatoController {

    private final RegistrarContato registrarContato;

    public ContatoController(RegistrarContato registrarContato) {
        this.registrarContato = registrarContato;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar contato com o aluno")
    public ContatoDto.Resposta registrar(@PathVariable Long matriculaId, @Valid @RequestBody ContatoDto.Requisicao r) {
        return ContatoDto.Resposta.de(registrarContato.registrar(matriculaId,
                new RegistrarContato.Comando(r.canal(), r.resultado(), r.observacao())));
    }

    @GetMapping
    @Operation(summary = "Histórico de contatos da matrícula (mais recente primeiro)")
    public List<ContatoDto.Resposta> listar(@PathVariable Long matriculaId) {
        return registrarContato.listar(matriculaId).stream().map(ContatoDto.Resposta::de).toList();
    }
}
