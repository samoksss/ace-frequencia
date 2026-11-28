package br.unicatolica.ace.frequencia.infrastructure.persistence.entity;

import br.unicatolica.ace.frequencia.domain.model.CanalContato;
import br.unicatolica.ace.frequencia.domain.model.ResultadoContato;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "contato")
public class ContatoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "matricula_id", nullable = false)
    private MatriculaEntity matricula;

    /** Id da matrícula lido direto da coluna, sem carregar a entidade. */
    @Column(name = "matricula_id", insertable = false, updatable = false)
    private Long matriculaId;

    @Column(name = "data_hora", nullable = false)
    private LocalDateTime dataHora;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CanalContato canal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ResultadoContato resultado;

    @Column(length = 500)
    private String observacao;

    protected ContatoEntity() {
    }

    public ContatoEntity(MatriculaEntity matricula, LocalDateTime dataHora, CanalContato canal,
                         ResultadoContato resultado, String observacao) {
        this.matricula = matricula;
        this.matriculaId = matricula.getId();
        this.dataHora = dataHora;
        this.canal = canal;
        this.resultado = resultado;
        this.observacao = observacao;
    }

    public Long getId() {
        return id;
    }

    public Long getMatriculaId() {
        return matriculaId;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }

    public CanalContato getCanal() {
        return canal;
    }

    public ResultadoContato getResultado() {
        return resultado;
    }

    public String getObservacao() {
        return observacao;
    }
}
