package com.example.WEG_Selection.usuario.model;

import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.usuario.model.enums.Role;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Usuário do sistema (colaborador). Guarda o perfil ({@link Role}) e o vínculo
 * de escopo com a unidade e as turmas ({@code usuario_turma}).
 *
 * <p>Os carimbos de data usam {@code timestamptz}, conforme o DER v3
 * (specs/000-login-perfis-e-permissoes).</p>
 */
@Entity
@Table(name = "usuario")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(name = "senha_hash", nullable = false, length = 255)
    private String senhaHash;

    @Column(unique = true, length = 50)
    private String matricula;

    /** Caminho da foto de perfil servida pelo back (ex.: /uploads/usuarios/usuario-1-abc.png). */
    @Column(name = "foto_url", length = 255)
    private String fotoUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Role role;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "unidade_id")
    private Unidade unidade;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "usuario_turma",
            joinColumns = @JoinColumn(name = "usuario_id"),
            inverseJoinColumns = @JoinColumn(name = "turma_id")
    )
    @Builder.Default
    private Set<Turma> turmas = new HashSet<>();

    @Column(nullable = false)
    @Builder.Default
    private Boolean ativo = true;

    @CreationTimestamp
    @Column(name = "criado_em", updatable = false)
    private OffsetDateTime criadoEm;

    @UpdateTimestamp
    @Column(name = "atualizado_em")
    private OffsetDateTime atualizadoEm;
}