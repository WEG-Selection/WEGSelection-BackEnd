package com.example.WEG_Selection.turma.dto;

import com.example.WEG_Selection.turma.model.enums.Status;
import com.example.WEG_Selection.turma.model.enums.Turno;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Dados de entrada para o cadastro manual de uma turma (formulário do front). Curso,
 * unidade e responsáveis são referenciados por id; a existência, o período, os perfis dos
 * responsáveis e o escopo são conferidos no serviço.
 *
 * <p>Atende RF04-A5, RF04-A6 e RF04-A8 (specs/001-aprendizes-e-turmas).</p>
 *
 * @param codigo        código da turma (obrigatório, único)
 * @param ano           ano da turma (obrigatório)
 * @param cursoId       curso da turma (obrigatório)
 * @param unidadeId     unidade da turma (obrigatório)
 * @param dataInicio    data de início
 * @param dataFim       data de fim; não pode ser anterior à data de início
 * @param turno         turno da turma
 * @param status        status da turma; sem valor, assume {@code PLANEJADA}
 * @param urlPlanilha   endereço {@code https} da planilha usada na importação de aprendizes
 * @param coordenadorId coordenador responsável (usuário ativo de perfil {@code COORDENADOR})
 * @param gestorId      gestor responsável (usuário ativo de perfil {@code GESTAO_CTW})
 */
@Schema(name = "TurmaRequest", description = "Dados de entrada para cadastro de turma.")
public record TurmaRequestDTO(
        @Schema(description = "Código da turma (único).", example = "MI-80",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "O código da turma é obrigatório")
        @Size(max = 50, message = "O código da turma deve ter no máximo 50 caracteres")
        String codigo,

        @Schema(description = "Ano da turma.", example = "2026", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "O ano da turma é obrigatório")
        @Min(value = 2000, message = "O ano da turma deve estar entre 2000 e 2100")
        @Max(value = 2100, message = "O ano da turma deve estar entre 2000 e 2100")
        Integer ano,

        @Schema(description = "Identificador do curso.", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "O curso é obrigatório")
        Long cursoId,

        @Schema(description = "Identificador da unidade.", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "A unidade é obrigatória")
        Long unidadeId,

        @Schema(description = "Data de início (ISO-8601).", example = "2026-02-01")
        LocalDate dataInicio,

        @Schema(description = "Data de fim (ISO-8601), igual ou posterior à data de início.", example = "2027-12-15")
        LocalDate dataFim,

        @Schema(description = "Turno da turma (valores em GET /api/v1/turnos).", example = "PRIMEIRO_TURNO")
        Turno turno,

        @Schema(description = "Status da turma; sem valor, assume PLANEJADA.", example = "PLANEJADA")
        Status status,

        @Schema(description = "Endereço https da planilha de aprendizes usada na importação.",
                example = "https://planilhas.example.com/turma-mi-80.xlsx")
        @Size(max = 500, message = "A URL da planilha deve ter no máximo 500 caracteres")
        @Pattern(regexp = "^https://\\S+$", message = "A URL da planilha deve começar com https://")
        String urlPlanilha,

        @Schema(description = "Identificador do coordenador (usuário ativo de perfil COORDENADOR). "
                + "Coordenador sem acesso total que não informar fica como coordenador da turma.",
                example = "3")
        Long coordenadorId,

        @Schema(description = "Identificador do gestor (usuário ativo de perfil GESTAO_CTW).", example = "5")
        Long gestorId
) {
}
