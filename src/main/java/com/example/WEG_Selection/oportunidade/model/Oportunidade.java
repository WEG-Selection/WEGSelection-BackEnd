package com.example.WEG_Selection.oportunidade.model;

import com.example.WEG_Selection.matching.model.enums.PerfilPesos;
import com.example.WEG_Selection.oportunidade.model.enums.StatusOportunidade;
import com.example.WEG_Selection.oportunidade.model.enums.TurnoOportunidade;
import com.example.WEG_Selection.usuario.model.Usuario;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Oportunidade de aprendizagem/estágio, com os dados da vaga, o perfil de pesos, os
 * requisitos estruturados, o criador e os coordenadores autorizados a indicar. As datas
 * de criação e atualização são preenchidas automaticamente nos ciclos de persistência.
 *
 * <p>Atende RF08, RF09, RF10 e RF11 (specs/003-oportunidades-e-requisitos).</p>
 */
@Entity
@Table(name = "oportunidade")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Oportunidade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(columnDefinition = "TEXT")
    private String descricao;

    @Column(name = "quantidade_vagas")
    private Integer quantidadeVagas;

    @Column(length = 150)
    private String area;

    @Column(name = "local_trabalho", length = 200)
    private String localTrabalho;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TurnoOportunidade turno;

    @Column(name = "data_recebimento")
    private LocalDate dataRecebimento;

    @Column(name = "prazo_indicacao")
    private LocalDate prazoIndicacao;

    /**
     * Nome do responsável pela vaga na fábrica (gestor da área). Texto livre e opcional:
     * o gestor da fábrica normalmente não é usuário do sistema. Aparece no e-mail de
     * entrevista e sugere o entrevistador ao agendar.
     *
     * <p>Dado "responsável (nome, e-mail, telefone)" da seção 5 da
     * specs/003-oportunidades-e-requisitos.</p>
     */
    @Column(name = "responsavel_nome", length = 150)
    private String responsavelNome;

    /** E-mail do responsável pela vaga na fábrica (opcional). */
    @Column(name = "responsavel_email", length = 254)
    private String responsavelEmail;

    /**
     * Perfil de pesos do matching (RF08-A4). Gravado como texto porque o banco pode ter
     * valores antigos; use {@link PerfilPesos#deValorGravado(String)} para ler.
     */
    @Column(name = "perfil_pesos", length = 30)
    private String perfilPesos;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "criado_por")
    private Usuario criadoPor;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private StatusOportunidade statusOportunidade;

    @Column(name = "criado_em", updatable = false)
    private OffsetDateTime criadoEm;

    @Column(name = "atualizado_em")
    private OffsetDateTime atualizadoEm;

    @ManyToMany
    @JoinTable(
            name = "oportunidade_coordenador",
            joinColumns = @JoinColumn(name = "oportunidade_id"),
            inverseJoinColumns = @JoinColumn(name = "usuario_id")
    )
    @Builder.Default
    private Set<Usuario> coordenadores = new HashSet<>();

    @OneToMany(mappedBy = "oportunidade", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<OportunidadeRequisito> requisitos = new ArrayList<>();

    /**
     * Preenche as datas de criação e atualização antes da primeira persistência, quando
     * ainda não informadas.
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

        if (this.perfilPesos == null) {
            this.perfilPesos = PerfilPesos.PADRAO.name();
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
