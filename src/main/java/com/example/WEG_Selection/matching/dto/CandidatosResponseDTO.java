package com.example.WEG_Selection.matching.dto;

import com.example.WEG_Selection.matching.model.enums.PerfilPesos;
import com.example.WEG_Selection.matching.model.enums.ResultadoMatching;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Resposta de {@code GET /oportunidades/{id}/candidatos}: o ranking paginado e o contexto
 * da consulta. A consulta não altera estado nenhum (RF12-A11).
 *
 * <p>Atende RF12-A1 a RF12-A8 (specs/004-matching).</p>
 *
 * @param oportunidadeId  id da oportunidade
 * @param titulo          título da oportunidade
 * @param perfilPesos     perfil usado no cálculo
 * @param simulacao       {@code true} quando o perfil veio da consulta e difere do salvo (RF12-A8)
 * @param resultado       RANQUEADO, NENHUMA_INDICACAO ou SOMENTE_VISUALIZACAO
 * @param mensagem        mensagem para a tela, quando não há ranking
 * @param totalCandidatos candidatos ranqueados (sem os eliminados)
 * @param totalEliminados aprendizes eliminados por requisito obrigatório não atendido
 * @param page            página atual (começa em 0)
 * @param size            tamanho da página
 * @param totalPages      total de páginas
 * @param candidatos      candidatos da página
 */
@Schema(name = "CandidatosResponse", description = "Candidatos ranqueados de uma oportunidade.")
public record CandidatosResponseDTO(
        @Schema(description = "Id da oportunidade.", example = "20")
        Long oportunidadeId,
        @Schema(description = "Título da oportunidade.", example = "Aprendiz de Desenvolvimento")
        String titulo,
        @Schema(description = "Perfil de pesos usado.", example = "EQUILIBRADO")
        PerfilPesos perfilPesos,
        @Schema(description = "Perfil simulado na consulta, sem salvar.", example = "false")
        boolean simulacao,
        @Schema(description = "Resultado da consulta.", example = "RANQUEADO")
        ResultadoMatching resultado,
        @Schema(description = "Mensagem para a tela quando não há ranking.", example = "Aguardando nova oportunidade", nullable = true)
        String mensagem,
        @Schema(description = "Candidatos ranqueados.", example = "12")
        int totalCandidatos,
        @Schema(description = "Eliminados por requisito obrigatório.", example = "3")
        int totalEliminados,
        @Schema(description = "Página atual.", example = "0")
        int page,
        @Schema(description = "Tamanho da página.", example = "20")
        int size,
        @Schema(description = "Total de páginas.", example = "1")
        int totalPages,
        List<CandidatoRanqueadoDTO> candidatos
) {}
