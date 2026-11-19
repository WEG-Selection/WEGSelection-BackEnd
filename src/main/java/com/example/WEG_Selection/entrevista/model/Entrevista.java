
package com.example.WEG_Selection.entrevista.model;

import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.entrevista.model.enums.StatusEntrevista;
import com.example.WEG_Selection.usuario.model.Usuario;
import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;

/**
 * Entrevista vinculada a uma indicação, com data/hora, local, status, responsável pelo
 * agendamento e resultado (relação um-para-um). As datas de criação e atualização são
 * preenchidas automaticamente pelos callbacks JPA.
 *
 * <p>Atende RF16-A1, RF16-A2 e RF16-A3 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Entity
@Table(name = "entrevista")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Entrevista {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "indicacao_id", nullable = false)
    private Indicacao indicacao;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agendado_por")
    private Usuario agendadoPor;

    @Column(name = "data_hora")
    private OffsetDateTime dataHora;

    @Column(name = "local_entrevista", length = 255)
    private String localEntrevista;

    @Column(columnDefinition = "TEXT")
    private String observacao;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private StatusEntrevista status;

    @Column(name = "gestor")
    private String gestor;

    @Column(name = "criado_em", updatable = false, nullable = false)
    private OffsetDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private OffsetDateTime atualizadoEm;

    @OneToOne(
            mappedBy = "entrevista",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    private ResultadoEntrevista resultado;

    /**
     * Preenche as datas de criação e atualização antes da persistência, quando ausentes.
     */
    @PrePersist
    protected void aoCriar() {
        OffsetDateTime agora = OffsetDateTime.now();

        if (this.criadoEm == null) {
            this.criadoEm = agora;
        }

        if (this.atualizadoEm == null) {
            this.atualizadoEm = agora;
        }
    }

    /**
     * Atualiza a data de atualização antes de cada alteração persistida.
     */
    @PreUpdate
    protected void aoAtualizar() {
        this.atualizadoEm = OffsetDateTime.now();
    }
}
