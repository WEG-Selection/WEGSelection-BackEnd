package com.example.WEG_Selection.interesse.model;
import jakarta.persistence.*;
import lombok.*;

/**
 * Área de interesse ({@code area_interesse}) que pode ser associada a aprendizes.
 *
 * <p>A exclusão é lógica: {@code ativo=false} mantém o histórico e impede novas
 * associações. Atende RF05-A7 (specs/002-conversas-e-interesses).</p>
 */
@Entity
@Table(name = "area_interesse")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Interesse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(length = 255)
    private String descricao;

    @Column(nullable = false)
    @Builder.Default
    private boolean ativo = true;
}
