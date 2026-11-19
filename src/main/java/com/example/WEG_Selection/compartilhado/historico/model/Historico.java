package com.example.WEG_Selection.compartilhado.historico.model;

import com.example.WEG_Selection.usuario.model.Usuario;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.Immutable;
import org.hibernate.type.SqlTypes;
import java.time.OffsetDateTime;
import java.util.Map;

/** Registro imutável de uma mudança relevante no processo seletivo.
 * Atende RF21-A1 a RF21-A3 (specs/007-historico-e-carga-de-dados).
 */
@Entity
@Immutable
@Table(name = "historico_processo")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Historico {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "entidade_tipo", nullable = false, length = 30)
    private String entidadeTipo;
    @Column(name = "entidade_id", nullable = false)
    private Long entidadeId;
    @Column(nullable = false, length = 80)
    private String evento;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
    private Usuario usuario;
    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;
    @Column(name = "status_anterior", length = 50)
    private String statusAnterior;
    @Column(name = "status_novo", length = 50)
    private String statusNovo;
    @JdbcTypeCode(SqlTypes.JSON) @Column(name = "dados", columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> dados;

    /** Preenche a data do evento se ela ainda não foi definida.
     */
    @PrePersist
    protected void preencherData() { if (criadoEm == null) criadoEm = OffsetDateTime.now(); }
}
