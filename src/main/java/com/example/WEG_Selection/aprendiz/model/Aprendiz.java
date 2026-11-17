package com.example.WEG_Selection.aprendiz.model;

import com.example.WEG_Selection.aprendiz.model.enums.StatusAprendiz;
import com.example.WEG_Selection.turma.model.Turma;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Aprendiz do programa: reúne dados cadastrais, vínculo com a turma, informações
 * acadêmicas, áreas de interesse e notas por matéria.
 *
 * <p>Atende RF03, RF04 e RF07 (specs/001-aprendizes-e-turmas).</p>
 */
@Entity
@Table(name = "aprendiz")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Aprendiz {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nome_completo", nullable = false, length = 200)
    private String nomeCompleto;

    @Column(length = 11)
    private String cpf;

    @Column(name = "data_nascimento")
    private LocalDate dataNascimento;

    @Column(length = 254)
    private String email;

    @Column(length = 30)
    private String telefone;

    @Column(length = 255)
    private String endereco;

    @Column(length = 50, unique = true)
    private String matricula;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "turma_id")
    private Turma turma;

    @Column(name = "modulo_atual", length = 100)
    private String moduloAtual;

    @Column(name = "media_global", precision = 4, scale = 2)
    private BigDecimal mediaGlobal;

    @Column(name = "frequencia_percentual", precision = 5, scale = 2)
    private BigDecimal frequenciaPercentual;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    @Builder.Default
    private StatusAprendiz status = StatusAprendiz.ATIVO;

    @Column(name = "data_inicio_curso")
    private LocalDate dataInicioCurso;

    @Column(name = "data_fim_curso")
    private LocalDate dataFimCurso;

    @ManyToMany
    @JoinTable(
            name = "aprendiz_area_interesse",
            joinColumns = @JoinColumn(name = "aprendiz_id"),
            inverseJoinColumns = @JoinColumn(name = "area_interesse_id")
    )
    @Builder.Default
    private Set<AreaInteresse> areasInteresse = new HashSet<>();

    @Column(nullable = false)
    @Builder.Default
    private Boolean indicado = false;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "aprendiz_materia",
            joinColumns = @JoinColumn(name = "aprendiz_id")
    )
    @Builder.Default
    private List<NotaMateria> notas = new ArrayList<>();

    @Column(name = "criado_em", updatable = false)
    private OffsetDateTime criadoEm;

    @Column(name = "atualizado_em")
    private OffsetDateTime atualizadoEm;

    /**
     * Preenche as datas de criação e de atualização antes da primeira gravação.
     */
    @PrePersist
    protected void onCreate() {
        this.criadoEm = OffsetDateTime.now();
        this.atualizadoEm = OffsetDateTime.now();
        if (this.status == null) {
            this.status = StatusAprendiz.ATIVO;
        }
        if (this.indicado == null) {
            this.indicado = false;
        }
    }

    /**
     * Atualiza a data de modificação antes de cada gravação.
     */
    @PreUpdate
    protected void onUpdate() {
        this.atualizadoEm = OffsetDateTime.now();
    }
}