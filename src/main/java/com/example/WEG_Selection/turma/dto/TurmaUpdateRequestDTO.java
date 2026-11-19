package com.example.WEG_Selection.turma.dto;

import com.example.WEG_Selection.turma.model.enums.Status;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

/**
 * Campos aceitos em {@code PATCH /turmas/{id}}, conforme o contrato. Todos são opcionais:
 * o que não vier fica como está. Código, curso, unidade e aprendizes não são editados
 * por aqui (antes o corpo aceitava entidades inteiras e podia apagar esses dados).
 *
 * <p>Atende RF04-A5 e RF04-A7 (specs/001-aprendizes-e-turmas).</p>
 *
 * @param dataInicio    nova data de início
 * @param dataFim       nova data de fim (não pode ficar antes do início)
 * @param status        novo status
 * @param coordenadorId novo coordenador (usuário ativo de perfil {@code COORDENADOR})
 * @param gestorId      novo gestor (usuário ativo de perfil {@code GESTAO_CTW})
 */
@Schema(name = "TurmaUpdateRequest", description = "Campos da atualização parcial de uma turma; os ausentes não mudam.")
public record TurmaUpdateRequestDTO(
        @Schema(description = "Data de início (AAAA-MM-DD).", example = "2026-02-02")
        LocalDate dataInicio,

        @Schema(description = "Data de fim (AAAA-MM-DD), igual ou posterior ao início.", example = "2027-12-18")
        LocalDate dataFim,

        @Schema(description = "Status da turma.", example = "ATIVA")
        Status status,

        @Schema(description = "Id do coordenador (perfil COORDENADOR, ativo).", example = "4")
        Long coordenadorId,

        @Schema(description = "Id do gestor (perfil GESTAO_CTW, ativo).", example = "6")
        Long gestorId
) {}
