package com.example.WEG_Selection.auth.model;

import com.example.WEG_Selection.usuario.model.Usuario;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

/** Guarda o hash e o ciclo de vida do código de recuperação de um usuário. Atende RF03-A2 a RF03-A5. */
@Entity
@Table(name = "recuperacao_senha", uniqueConstraints = @UniqueConstraint(name = "uk_recuperacao_senha_usuario", columnNames = "usuario_id"))
@Getter @Setter @NoArgsConstructor
public class RecuperacaoSenha {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false, unique = true)
    private Usuario usuario;
    @Column(name = "codigo_hash", nullable = false, length = 100)
    private String codigoHash;
    @Column(name = "expira_em", nullable = false)
    private OffsetDateTime expiraEm;
    @Column(name = "utilizado_em")
    private OffsetDateTime utilizadoEm;
}
