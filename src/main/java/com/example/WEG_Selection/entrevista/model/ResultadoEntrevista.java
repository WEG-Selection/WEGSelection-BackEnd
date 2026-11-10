package com.example.WEG_Selection.entrevista.model;

import com.example.WEG_Selection.usuario.model.Usuario;
import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;

/**
 * Resultado registrado de uma entrevista, com o usuário que o registrou e a data/hora do
 * registro. Relação um-para-um com {@link Entrevista}.
 *
 * <p>Atende RF16-A3 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Entity
@Table(name = "resultado_entrevista")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResultadoEntrevista {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entrevista_id", nullable = false)
    private Entrevista entrevista;

    @Column(length = 30, nullable = false)
    private String resultado;

    @Column(columnDefinition = "TEXT")
    private String observacao;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "registrado_por")
    private Usuario registradoPor;

    @Column(name = "registrado_em")
    private OffsetDateTime registradoEm;

}