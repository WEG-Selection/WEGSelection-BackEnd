package com.example.WEG_Selection.oportunidade.dto;

import com.example.WEG_Selection.matching.model.enums.PerfilPesos;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import java.util.List;
import com.example.WEG_Selection.oportunidade.model.enums.StatusOportunidade;
import com.example.WEG_Selection.oportunidade.model.enums.TurnoOportunidade;
import com.example.WEG_Selection.turma.model.enums.Turno;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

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

        @Schema(description = "Quantidade de vagas disponíveis (>= 1).", example = "2", minimum = "1")
        @Min(value = 1, message = "A quantidade de vagas deve ser de pelo menos 1")
        Integer quantidadeVagas,

        @Schema(description = "Área de atuação da oportunidade.", example = "Tecnologia")
        String area,

        @Schema(description = "Local de trabalho.", example = "Jaraguá do Sul - SC")
        String localTrabalho,

        @Schema(description = "Turno de trabalho.", example = "PRIMEIRO_TURNO")
        TurnoOportunidade turno,

        @Schema(description = "Data de recebimento da oportunidade (ISO-8601).", example = "2026-02-01")
        LocalDate dataRecebimento,

        @Schema(description = "Prazo para indicação (ISO-8601).", example = "2026-03-01")
        LocalDate prazoIndicacao,

        @Schema(description = "Id do usuário criador da oportunidade.", example = "10")
        Long criadoPorId,

        @Schema(description = "Status inicial da oportunidade.", example = "ABERTA")
        StatusOportunidade statusOportunidade,

        @Schema(description = "Perfil de pesos do matching. Padrão: EQUILIBRADO (RF08-A4).", example = "EQUILIBRADO")
        PerfilPesos perfilPesos,

        @Schema(description = "Requisitos da vaga; numa edição substituem todos os atuais (RF08-A2).")
        List<@Valid OportunidadeRequisitoRequestDTO> requisitos,

        @Schema(description = "Nome do responsável pela vaga na fábrica (gestor da área). Opcional.",
                example = "Gestor Fictício")
        @Size(max = 150, message = "O nome do responsável deve ter no máximo 150 caracteres")
        String responsavelNome,

        @Schema(description = "E-mail do responsável pela vaga na fábrica. Opcional.",
                example = "gestor@ficticio.test")
        @Email(message = "O e-mail do responsável é inválido")
        @Size(max = 254, message = "O e-mail do responsável deve ter no máximo 254 caracteres")
        String responsavelEmail
) {}
