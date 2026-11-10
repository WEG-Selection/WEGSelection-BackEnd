package com.example.WEG_Selection.oportunidade.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * Dados de entrada para cadastro e edição de uma oportunidade. Os requisitos são
 * estruturados e substituídos por completo em cada edição; o criador e os coordenadores
 * são vinculados a partir dos respectivos ids.
 *
 * <p>Atende RF08-A1, RF08-A2, RF08-A3, RF08-A4 e RF08-A5
 * (specs/003-oportunidades-e-requisitos).</p>
 */
@Schema(name = "OportunidadeRequest", description = "Dados de entrada de uma oportunidade.")
public record OportunidadeRequestDTO(
        @Schema(description = "Título da oportunidade.", example = "Desenvolvedor Júnior")
        @NotBlank(message = "O título é obrigatório")
        @Size(max = 200)
        String titulo,

        @Schema(description = "Descrição detalhada da oportunidade.", example = "Atuação no time de desenvolvimento de software.")
        String descricao,

        @Schema(description = "Quantidade de vagas disponíveis (>= 1).", example = "2")
        Integer quantidadeVagas,

        @Schema(description = "Área de atuação da oportunidade.", example = "Tecnologia")
        String area,

        @Schema(description = "Local de trabalho.", example = "Jaraguá do Sul - SC")
        String localTrabalho,

        @Schema(description = "Turno de trabalho.", example = "MANHA_TARDE")
        String turno,

        @Schema(description = "Data de recebimento da oportunidade (ISO-8601).", example = "2026-02-01")
        LocalDate dataRecebimento,

        @Schema(description = "Prazo para indicação (ISO-8601).", example = "2026-03-01")
        LocalDate prazoIndicacao,

        @Schema(description = "Perfil de pesos: EQUILIBRADO (padrão) ou FOCO_DESEMPENHO.", example = "EQUILIBRADO")
        String perfilPesos,

        @Schema(description = "Id do usuário criador da oportunidade.", example = "10")
        Long criadoPorId,

        @Schema(description = "Status inicial da oportunidade.", example = "PENDENTE_COMPLEMENTO")
        String status,

        @Schema(description = "Ids dos coordenadores autorizados a indicar.")
        Set<Long> coordenadoresIds,

        @Schema(description = "Requisitos estruturados da oportunidade.")
        List<OportunidadeRequisitoDTO> requisitos
) {}
