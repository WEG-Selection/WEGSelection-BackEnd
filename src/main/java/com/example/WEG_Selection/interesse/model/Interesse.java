package com.example.WEG_Selection.interesse.model;
import jakarta.persistence.*;
import lombok.*;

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
