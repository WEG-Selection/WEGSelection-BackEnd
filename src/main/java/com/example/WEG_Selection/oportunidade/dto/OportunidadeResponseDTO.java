package com.example.WEG_Selection.oportunidade.dto;

import com.example.WEG_Selection.matching.model.enums.PerfilPesos;
import com.example.WEG_Selection.oportunidade.model.enums.StatusOportunidade;
import java.util.List;
import com.example.WEG_Selection.oportunidade.model.enums.TurnoOportunidade;
import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Representação de saída de uma oportunidade, com o criador e os coordenadores já
 * convertidos em DTO e os requisitos estruturados. Não expõe entidades JPA.
 *
 * <p>Atende RF10-A1 e RF10-A2 (specs/003-oportunidades-e-requisitos).</p>
 */
@Builder
@Schema(name = "Oportunidade", description = "Oportunidade com dados, requisitos e coordenadores.")
public record OportunidadeResponseDTO(
        @Schema(description = "Identificador da oportunidade.", example = "1")
        Long id,

        @Schema(description = "Título da oportunidade.", example = "Desenvolvedor Júnior")
        String titulo,

        @Schema(description = "Descrição detalhada da oportunidade.", example = "Atuação no time de desenvolvimento de software.")
        String descricao,

        @Schema(description = "Quantidade de vagas disponíveis.", example = "2")
        Integer quantidadeVagas,

        @Schema(description = "Área de atuação da oportunidade.", example = "Tecnologia")
        String area,

        @Schema(description = "Local de trabalho.", example = "Jaraguá do Sul - SC")
        String localTrabalho,

        @Schema(description = "Turno de trabalho.", example = "PRIMEIROTURNO")
        TurnoOportunidade turno,

        @Schema(description = "Data de recebimento da oportunidade (ISO-8601).", example = "2026-02-01")
        LocalDate dataRecebimento,

        @Schema(description = "Prazo para indicação (ISO-8601).", example = "2026-03-01")
        LocalDate prazoIndicacao,

        @Schema(description = "Usuário criador da oportunidade.")
        UsuarioResponseDTO criadoPor,

        @Schema(description = "Status atual da oportunidade.", example = "ABERTA")
        StatusOportunidade statusOportunidade,

        @Schema(description = "Data/hora de criação (ISO-8601 com offset).", example = "2026-02-01T10:15:30-03:00")
        OffsetDateTime criadoEm,

        @Schema(description = "Data/hora da última atualização (ISO-8601 com offset).", example = "2026-02-02T09:00:00-03:00")
        OffsetDateTime atualizadoEm,

        @Schema(description = "Perfil de pesos do matching.", example = "EQUILIBRADO")
        PerfilPesos perfilPesos,

        @Schema(description = "Requisitos estruturados da vaga.")
        List<OportunidadeRequisitoDTO> requisitos,

        @Schema(description = "Nome do responsável pela vaga na fábrica (gestor da área).",
                example = "Gestor Fictício")
        String responsavelNome,

        @Schema(description = "E-mail do responsável pela vaga na fábrica.", example = "gestor@ficticio.test")
        String responsavelEmail
) {}
