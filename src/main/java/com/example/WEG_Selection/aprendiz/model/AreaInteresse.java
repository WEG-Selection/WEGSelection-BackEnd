package com.example.WEG_Selection.aprendiz.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "area_interesse")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AreaInteresse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(length = 255)
    private String descricao;

    private Boolean ativo;
}