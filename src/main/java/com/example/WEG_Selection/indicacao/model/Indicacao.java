package com.example.WEG_Selection.indicacao.model;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.usuario.model.Usuario;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;

/**
 * Indicação de um aprendiz para uma oportunidade, com o registro do momento (perfil de
 * pesos, score e composição) e o status no fluxo.
 *
 * <p>Atende RF14 e RF15 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Entity
@Table(name = "indicacao")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Indicacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "oportunidade_id", nullable = false)
    private Long oportunidadeId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "aprendiz_id", nullable = false)
    private Aprendiz aprendiz;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "coordenador_id", nullable = false)
    private Usuario coordenador;

    @Column(name = "ranking_score", precision = 5, scale = 2)
    private BigDecimal rankingScore;

    @Column(name = "perfil_pesos", nullable = false, length = 30)
    private String perfilPesos;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "composicao_score", columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> composicaoScore;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusIndicacao status;

    private String observacao;

    @Column(name = "criada_em", updatable = false, nullable = false)
    private OffsetDateTime criadaEm;

    @Column(name = "atualizado_em", nullable = false)
    private OffsetDateTime atualizadoEm;

    @PrePersist
    protected void onCreate() {
        this.criadaEm = OffsetDateTime.now();
        this.atualizadoEm = OffsetDateTime.now();
        if (this.perfilPesos == null) {
            this.perfilPesos = "PADRAO";
        }
        if (this.composicaoScore == null) {
            this.composicaoScore = new java.util.HashMap<>();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.atualizadoEm = OffsetDateTime.now();
    }
}