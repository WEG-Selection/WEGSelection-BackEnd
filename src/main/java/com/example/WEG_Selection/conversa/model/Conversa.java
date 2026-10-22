package com.example.WEG_Selection.conversa.model;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.usuario.model.Usuario;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.BatchSize;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Conversa registrada com o aprendiz: registro imutável do que foi dito, com as
 * competências marcadas como evidência para o matching.
 *
 * <p>O autor é o usuário logado que registrou a conversa ({@code usuario_id});
 * a correção de uma conversa é uma nova conversa, nunca a edição desta
 * (RF05-A3). As competências marcadas vivem na tabela de junção
 * {@code conversa_tag} e são mapeadas aqui, sem entidade própria.</p>
 *
 * <p>{@code data_conversa} e {@code criado_em} são {@code NOT NULL} sem default
 * no banco: quem preenche é o serviço, com o instante atual.</p>
 *
 * <p>Atende RF05-A1, RF05-A3, RF05-A6 e RF06-A1 (specs/002-conversas-e-interesses).</p>
 */
@Entity
@Table(name = "conversa")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Conversa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Aprendiz da conversa. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "aprendiz_id", nullable = false)
    private Aprendiz aprendiz;

    /** Autor da conversa: o usuário logado que a registrou (RF05-A1). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    /** Instante da conversa; preenchido pelo serviço com o momento atual. */
    @Column(name = "data_conversa", nullable = false)
    private OffsetDateTime dataConversa;

    /** Assunto opcional da conversa. */
    @Column(length = 200)
    private String assunto;

    /** Texto livre da conversa (até 5000 caracteres) — RF05-A5. */
    @Column(nullable = false)
    private String conteudo;

    /** Instante de registro; preenchido pelo serviço com o momento atual. */
    @Column(name = "criado_em", nullable = false)
    private OffsetDateTime criadoEm;

    /**
     * Competências marcadas na conversa.
     *
     * <p>Carregadas em lote ({@link BatchSize}) para não gerar uma consulta por
     * conversa na listagem paginada (RF06-A1).</p>
     */
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "conversa_tag",
            joinColumns = @JoinColumn(name = "conversa_id"),
            inverseJoinColumns = @JoinColumn(name = "competencia_id")
    )
    @BatchSize(size = 100)
    @Builder.Default
    private Set<CompetenciaTag> competencias = new HashSet<>();
}
