package com.example.WEG_Selection.oportunidade.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * Dados aceitos no cadastro ou na edição de uma oportunidade, incluindo requisitos e
 * coordenadores.
 *
 * <p>Atende RF08-A1, RF08-A2, RF08-A3, RF08-A4, RF08-A5 e RF09
 * (specs/003-oportunidades-e-requisitos).</p>
 *
 * @param titulo           título da vaga
 * @param descricao        descrição da vaga
 * @param quantidadeVagas  quantidade de vagas
 * @param area             área da vaga
 * @param localTrabalho    local de trabalho
 * @param turno            turno de trabalho
 * @param dataRecebimento  data de recebimento da vaga
 * @param prazoIndicacao   prazo limite para indicações
 * @param perfilPesos      perfil de pesos do matching
 * @param criadoPorId      identificador do usuário criador
 * @param status           status da vaga
 * @param coordenadoresIds identificadores dos coordenadores responsáveis
 * @param requisitos       requisitos da vaga
 */
@Schema(name = "OportunidadeRequest",
        description = "Dados para criação ou edição de oportunidade.")
public record OportunidadeRequestDTO(
        @NotBlank(message = "O título é obrigatório")
        @Size(max = 200)
        @Schema(description = "Título da vaga.", example = "Aprendiz de Desenvolvimento")
        String titulo,

        @Schema(description = "Descrição da vaga.", example = "Atuação no time de sistemas.")
        String descricao,

        @Schema(description = "Quantidade de vagas.", example = "1")
        Integer quantidadeVagas,

        @Schema(description = "Área da vaga.", example = "Tecnologia")
        String area,

        @Schema(description = "Local de trabalho.", example = "Jaraguá do Sul")
        String localTrabalho,

        @Schema(description = "Turno de trabalho.", example = "Manhã")
        String turno,

        @Schema(description = "Data de recebimento da vaga.", example = "2026-02-01")
        LocalDate dataRecebimento,

        @Schema(description = "Prazo limite para indicações.", example = "2026-03-01")
        LocalDate prazoIndicacao,

        @Schema(description = "Perfil de pesos do matching.", example = "EQUILIBRADO")
        String perfilPesos,

        @Schema(description = "Identificador do usuário criador.", example = "12")
        Long criadoPorId,

        @Schema(description = "Status da vaga.", example = "ABERTA")
        String status,

        @Schema(description = "Identificadores dos coordenadores.", example = "[12, 13]")
        Set<Long> coordenadoresIds,

        @Schema(description = "Requisitos da vaga.")
        List<OportunidadeRequisitoDTO> requisitos
) {}
