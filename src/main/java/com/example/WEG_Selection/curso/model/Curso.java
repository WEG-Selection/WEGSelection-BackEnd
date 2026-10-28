package com.example.WEG_Selection.curso.model;

import com.example.WEG_Selection.disciplina.model.Disciplina;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Curso oferecido nas turmas da WEG Selection. A coleção inversa de turmas foi
 * removida por não ter uso de negócio e por permitir ciclo turma → curso → turmas
 * na serialização.
 *
 * <p>Atende RF08-A1 e RF08-A2 (specs/003-oportunidades-e-requisitos).</p>
 */
@Entity
@Table(name = "curso")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Curso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String nome;

    @Column(name = "carga_horaria_horas")
    private Integer cargaHorariaHoras;

    @Column(nullable = false)
    @Builder.Default
    private Boolean ativo = true;

    @OneToMany(mappedBy = "curso", fetch = FetchType.LAZY)
    @Builder.Default
    private List<Disciplina> disciplinas = new ArrayList<>();
}
