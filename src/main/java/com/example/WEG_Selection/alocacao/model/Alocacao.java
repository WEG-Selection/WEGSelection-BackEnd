package com.example.WEG_Selection.alocacao.model;

import com.example.WEG_Selection.alocacao.model.enums.StatusAlocacao;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.usuario.model.Usuario;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Alocação do aprendiz aprovado, derivada de uma {@link Indicacao} (spec 005, RF17).
 *
 * <p>Espelha a tabela {@code alocacao} do DER v3: uma alocação por indicação (RF17-A1),
 * com {@code status} {@code ATIVA} até ser encerrada ou cancelada (RF17-A2). A situação
 * {@code ALOCADO}/{@code SEM_OPORTUNIDADE} do aprendiz é derivada, não gravada aqui
 * (spec 001, RF04-A4).</p>
 *
 * <p>Atende RF17-A1 e RF17-A2 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Entity
@Table(name = "alocacao",
        // Uma alocação por indicação (RF17-A1). Garante a regra no banco quando duas
        // requisições simultâneas passam pela verificação do serviço (NC-05).
        uniqueConstraints = @UniqueConstraint(name = "uk_alocacao_indicacao", columnNames = "indicacao_id"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Alocacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Indicação aprovada que originou a alocação (obrigatória; uma alocação por indicação). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "indicacao_id", nullable = false)
    private Indicacao indicacao;

    /** Área/destino da alocação (ex.: célula, setor). */
    @Column(name = "area_destino", nullable = false, length = 150)
    private String areaDestino;

    /** Data em que a alocação passou a valer. */
    @Column(name = "data_alocacao", nullable = false)
    private LocalDate dataAlocacao;

    /** Responsável pela alocação (opcional). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "responsavel_id")
    private Usuario responsavel;

    /** Estado atual; nasce {@code ATIVA}. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusAlocacao status;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;
}
