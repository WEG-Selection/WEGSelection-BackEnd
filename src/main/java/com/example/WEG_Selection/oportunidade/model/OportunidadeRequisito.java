package com.example.WEG_Selection.oportunidade.model;

import com.example.WEG_Selection.disciplina.model.Disciplina;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

/**
 * Requisito estruturado de uma oportunidade: técnico (vinculado a disciplinas e com nota
 * mínima) ou comportamental, podendo ser obrigatório ou desejável.
 *
 * <p>Atende RF08-A2 e RF08-A3 (specs/003-oportunidades-e-requisitos).</p>
 */
@Entity
@Table(name = "oportunidade_requisito")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OportunidadeRequisito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "oportunidade_id", nullable = false)
    private Oportunidade oportunidade;

    @Column(length = 500)
    private String descricao;

    @Column(length = 30)
    private String tipo;

    private Boolean obrigatorio;

    @Column(name = "nota_minima", precision = 4, scale = 2)
    private BigDecimal notaMinima;

    /**
     * Competência da lista fixa ligada a um requisito {@code COMPORTAMENTAL} (RF08-A2).
     * Mapeada só pelo id: a tabela {@code competencia_tag} usa {@code text[]}, que o H2
     * dos testes não cria.
     */
    @Column(name = "competencia_id")
    private Long competenciaId;

    @ManyToMany
    @JoinTable(
            name = "requisito_disciplina",
            joinColumns = @JoinColumn(name = "requisito_id"),
            inverseJoinColumns = @JoinColumn(name = "disciplina_id")
    )
    @Builder.Default
    private Set<Disciplina> disciplinas = new HashSet<>();
}
