package com.example.WEG_Selection.conversa.model;

import jakarta.persistence.*;
import lombok.*;

/**
 * Competência do catálogo fixo de tags ({@code competencia_tag}).
 *
 * <p>O catálogo é dado de referência carregado por migração e mantido pelo time:
 * não existe endpoint de cadastro (RF05-A9). Cada competência pode ter
 * sinônimos em português, usados pela busca por palavra-chave do matching
 * (spec 004); quando {@code ativo} é {@code false}, a competência não pode ser
 * usada em conversas novas, mas continua aparecendo nas conversas antigas
 * (RF05-A8).</p>
 *
 * <p>Atende RF05-A6, RF05-A8 e RF05-A9 (specs/002-conversas-e-interesses).</p>
 */
@Entity
@Table(name = "competencia_tag")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompetenciaTag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Nome da competência exibido ao coordenador. */
    @Column(nullable = false, length = 80)
    private String nome;

    /**
     * Sinônimos em português usados na busca por palavra-chave do texto da conversa.
     * Coluna {@code text[]} do banco.
     */
    @Column(name = "sinonimos", nullable = false, columnDefinition = "text[]")
    private String[] sinonimos;

    /** Competência inativa não pode ser usada em conversas novas (RF05-A8). */
    @Column(nullable = false)
    private Boolean ativo;
}
