package com.example.WEG_Selection.disciplina.model;

import com.example.WEG_Selection.curso.model.Curso;
import jakarta.persistence.*;
import lombok.*;

/**
 * Disciplina pertencente a um curso, usada nos requisitos técnicos das oportunidades.
 *
 * <p>Atende RF08-A1 e RF08-A2 (specs/003-oportunidades-e-requisitos).</p>
 */
@Entity
@Table(name = "disciplina")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Disciplina {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nome;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "curso_id")
    private Curso curso;
}