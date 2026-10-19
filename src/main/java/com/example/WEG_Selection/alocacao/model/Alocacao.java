package com.example.WEG_Selection.alocacao.model;

import com.example.WEG_Selection.disciplina.model.Disciplina;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.usuario.model.Usuario;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "alocacao")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Alocacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "turma_id", nullable = false)
    private Turma turma;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "disciplina_id", nullable = false)
    private Disciplina disciplina;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario instrutor;

    @Column(name = "carga_horaria_alocada")
    private Integer cargaHorariaAlocada;
}