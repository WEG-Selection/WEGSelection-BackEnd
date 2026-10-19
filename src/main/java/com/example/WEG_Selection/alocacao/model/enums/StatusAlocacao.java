package com.example.WEG_Selection.alocacao.model.enums;

/**
 * Estados da alocação conforme a máquina de estados da spec 005.
 *
 * <p>A alocação nasce {@code ATIVA} e só pode ir para {@code ENCERRADA} ou {@code CANCELADA}
 * (transições finais) — RF17-A2. Enquanto {@code ATIVA}, a situação (derivada) do aprendiz é
 * {@code ALOCADO}. Persistida como texto ({@code varchar(30)}) em {@code alocacao.status}.</p>
 *
 * <p>Atende RF17-A1 e RF17-A2 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
public enum StatusAlocacao {
    ATIVA,
    ENCERRADA,
    CANCELADA
}
