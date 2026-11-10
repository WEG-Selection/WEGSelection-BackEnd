package com.example.WEG_Selection.notificacao.model;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.notificacao.model.enums.*;
import com.example.WEG_Selection.usuario.model.Usuario;
import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;

/**
 * Destinatário de uma notificação (usuário, aprendiz ou contato externo), com o status do
 * envio e eventual erro.
 *
 * <p>Apoia RF16-A1 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Entity
@Table(name = "notificacao_destinatario", schema = "weg_selection")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificacaoDestinatario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "notificacao_id", nullable = false)
    private Notificacao notificacao;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(nullable = false, length = 254)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(name = "origem_destinatario", nullable = false, length = 30)
    private OrigemDestinatario origemDestinatario;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_destinatario", nullable = false, length = 3)
    private TipoDestinatario tipoDestinatario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "aprendiz_id")
    private Aprendiz aprendiz;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_envio", nullable = false, length = 20)
    @Builder.Default
    private StatusEnvio statusEnvio = StatusEnvio.PENDENTE;

    @Column(name = "enviado_em")
    private OffsetDateTime enviadoEm;

    @Column(columnDefinition = "TEXT")
    private String erro;
}