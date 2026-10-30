package com.example.WEG_Selection.entrevista.model;

import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.usuario.model.Usuario;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.cglib.core.Local;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "entrevista")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Entrevista {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "indicacao_id", nullable = false)
    private Indicacao indicacao;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agendado_por")
    private Usuario agendadoPor;

    @Column(name = "data_hora")
    private OffsetDateTime dataHora;

    @Column(name = "local_entrevista", length = 255)
    private String localEntrevista;

    @Column(columnDefinition = "TEXT")
    private String observacao;

    @Column(length = 30)
    private String status;

    @Column(name = "criado_em", updatable = false)
    private OffsetDateTime criadoEm;

    @Column(name = "atualizado_em")
    private OffsetDateTime atualizadoEm;
    
    private String gestor;

    @OneToOne(mappedBy = "entrevista", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private ResultadoEntrevista resultado;
}