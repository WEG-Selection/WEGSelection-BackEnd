package com.example.WEG_Selection.unidade.model;

import jakarta.persistence.*;
import lombok.*;

/**
 * Unidade da WEG à qual pertencem usuários, turmas e aprendizes. As relações
 * inversas de usuários e turmas foram removidas por não terem uso de negócio e
 * por facilitarem ciclos de serialização.
 *
 * <p>Atende RF03-A1 e RF03-A2 (specs/001-aprendizes-e-turmas).</p>
 */
@Entity
@Table(name = "unidade")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Unidade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(nullable = false, length = 30)
    private String sigla;

    @Column(length = 100)
    private String cidade;

    @Column(length = 2)
    private String estado;

    @Column(nullable = false)
    @Builder.Default
    private Boolean ativo = true;
}
