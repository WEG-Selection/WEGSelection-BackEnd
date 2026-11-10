package com.example.WEG_Selection.oportunidade.dto;

import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

/**
 * Representação de saída de uma oportunidade, com requisitos, coordenadores e criador.
 *
 * <p>Atende RF10-A2 (specs/003-oportunidades-e-requisitos).</p>
 */
@Builder
@Schema(name = "Oportunidade", description = "Oportunidade com requisitos e coordenadores.")
public record OportunidadeResponseDTO(

        @Schema(description = "Identificador da oportunidade.", example = "10")
        Long id,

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

        @Schema(description = "Usuário criador da oportunidade.")
        UsuarioResponseDTO criadoPor,

        @Schema(description = "Status da vaga.", example = "ABERTA")
        String status,

        @Schema(description = "Data de criação.", example = "2026-02-01T09:00:00-03:00")
        OffsetDateTime criadoEm,

        @Schema(description = "Data da última atualização.", example = "2026-02-02T10:00:00-03:00")
        OffsetDateTime atualizadoEm,

        @Schema(description = "Coordenadores responsáveis pela vaga.")
        Set<UsuarioResponseDTO> coordenadores,

        @Schema(description = "Requisitos da vaga.")
        List<OportunidadeRequisitoDTO> requisitos
) {}
