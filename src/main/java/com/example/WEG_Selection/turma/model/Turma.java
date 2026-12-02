package com.example.WEG_Selection.turma.model;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.turma.model.enums.Status;
import com.example.WEG_Selection.turma.model.enums.Turno;
import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.usuario.model.Usuario;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

/**
 * Turma do programa de aprendizagem: agrupa aprendizes de um curso em uma unidade.
 *
 * <p>Conforme o DER atual (v3), a turma guarda um coordenador e um gestor
 * (ambos opcionais; RF04-A6/A8) e o vínculo de escopo com usuários também é feito
 * por {@code usuario_turma}. Alinha com specs/001-aprendizes-e-turmas.</p>
 */
@Entity
@Table(name = "turma")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Turma {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String codigo;

    @Column(nullable = false)
    private Integer ano;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "curso_id", nullable = false)
    private Curso curso;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "unidade_id", nullable = false)
    private Unidade unidade;

    /** Coordenador responsável pela turma (opcional) — RF04-A6/A8. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "coordenador_id")
    private Usuario coordenador;

    /** Gestor responsável pela turma (opcional) — RF04-A6/A8. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gestor_id")
    private Usuario gestor;

    @OneToMany(mappedBy = "turma", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<Aprendiz> aprendizes = new HashSet<>();

    @Column(name = "data_inicio")
    private LocalDate dataInicio;

    @Column(name = "data_fim")
    private LocalDate dataFim;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private Status status;

    @Column(name = "url_planilha", length = 500)
    private String urlPlanilha;

    /** Turno da turma (opcional): MANHA_TARDE ou TARDE_NOITE — RF04-A13. */
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Turno turno;
}
