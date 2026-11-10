package com.example.WEG_Selection.notificacao.model;

import com.example.WEG_Selection.entrevista.model.Entrevista;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.notificacao.model.enums.*;
import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Notificação gerada para uma indicação ou entrevista, com assunto, conteúdo, status e
 * destinatários.
 *
 * <p>Apoia RF16-A1 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Entity
@Table(name = "notificacao", schema = "weg_selection")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notificacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private TipoNotificacao tipo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "indicacao_id")
    private Indicacao indicacao;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entrevista_id")
    private Entrevista entrevista;

    @Column(nullable = false, length = 255)
    private String assunto;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String conteudo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private StatusNotificacao status = StatusNotificacao.PENDENTE;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @Column(name = "enviado_em")
    private OffsetDateTime enviadoEm;

    @OneToMany(
            mappedBy = "notificacao",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @Builder.Default
    private List<NotificacaoDestinatario> destinatarios =
            new ArrayList<>();

    @PrePersist
    void prePersist() {
        if (criadoEm == null) {
            criadoEm = OffsetDateTime.now();
        }
    }
}