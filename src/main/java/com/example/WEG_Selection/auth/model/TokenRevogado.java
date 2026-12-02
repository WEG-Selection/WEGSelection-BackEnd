package com.example.WEG_Selection.auth.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

/** Registro de revogação de um JWT, identificado por hash e mantido até a expiração do token. Atende RF01-A4. */
@Entity
@Table(name = "token_revogado", uniqueConstraints =
        @UniqueConstraint(name = "uk_token_revogado_hash", columnNames = "token_hash"))
@Getter
@Setter
@NoArgsConstructor
public class TokenRevogado {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "token_hash", nullable = false, length = 64, unique = true)
    private String tokenHash;

    @Column(name = "expira_em", nullable = false)
    private OffsetDateTime expiraEm;
}
