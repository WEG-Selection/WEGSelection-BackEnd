package com.example.WEG_Selection.indicacao.model;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import jakarta.persistence.*;
import lombok.*;

/**
 * Indicação de um aprendiz a uma oportunidade, com o registro do momento (spec 005, RF14).
 *
 * <p>Para o escopo atendido aqui (alocação), mapeia apenas o necessário: a identificação,
 * o aprendiz indicado e o {@link StatusIndicacao}, que decide se a alocação é permitida
 * (RF17-A1). Campos do DER ainda não mapeados (ex.: {@code composicao_score} jsonb) serão
 * incluídos quando as specs RF14/RF15 forem implementadas; o Hibernate só valida o que
 * está mapeado.</p>
 *
 * <p>Atende RF17-A1 (specs/005-indicacoes-entrevistas-alocacao).</p>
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

    /** Oportunidade alvo da indicação (fk {@code oportunidade_id}). */
    @Column(name = "oportunidade_id", nullable = false)
    private Long oportunidadeId;

    /** Aprendiz indicado (obrigatório). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "aprendiz_id", nullable = false)
    private Aprendiz aprendiz;

    /** Estado atual na máquina de estados da indicação. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusIndicacao status;
}
