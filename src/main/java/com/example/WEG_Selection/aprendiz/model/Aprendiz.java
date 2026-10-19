package com.example.WEG_Selection.aprendiz.model;

import com.example.WEG_Selection.turma.model.Turma;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Aprendiz do programa, com dados acadêmicos atuais e vínculo a uma turma.
 *
 * <p>Os carimbos de data usam {@code timestamptz}, conforme o DER v3
 * (specs/001-aprendizes-e-turmas).</p>
 */
@Entity
@Table(name = "aprendiz")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Aprendiz {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nome_completo", nullable = false, length = 200)
    private String nomeCompleto;

    @Column(length = 11)
    private String cpf;

    @Column(name = "data_nascimento")
    private LocalDate dataNascimento;

    @Column(length = 254)
    private String email;

    @Column(length = 30)
    private String telefone;

    @Column(length = 255)
    private String endereco;

    @Column(length = 50)
    private String matricula;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "turma_id")
    private Turma turma;

    @Column(name = "modulo_atual", length = 100)
    private String moduloAtual;

    @Column(name = "media_global", precision = 4, scale = 2)
    private BigDecimal mediaGlobal;

    @Column(name = "frequencia_percentual", precision = 5, scale = 2)
    private BigDecimal frequenciaPercentual;

    @Column(length = 30)
    private String status;

    @Column(name = "data_inicio_curso")
    private LocalDate dataInicioCurso;

    @Column(name = "data_fim_curso")
    private LocalDate dataFimCurso;

    @CreationTimestamp
    @Column(name = "criado_em", updatable = false)
    private OffsetDateTime criadoEm;

    @UpdateTimestamp
    @Column(name = "atualizado_em")
    private OffsetDateTime atualizadoEm;
}
