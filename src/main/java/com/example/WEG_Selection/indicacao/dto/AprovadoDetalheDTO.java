package com.example.WEG_Selection.indicacao.dto;

import com.example.WEG_Selection.alocacao.model.enums.StatusAlocacao;
import com.example.WEG_Selection.aprendiz.dto.AprendizResponseDTO;
import com.example.WEG_Selection.oportunidade.model.enums.TurnoOportunidade;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Map;

/**
 * Detalhe do aprovado (RF15-A4): aprendiz (CPF mascarado), vaga, contratação e o bloco
 * "por que foi indicado".
 *
 * @param indicacaoId    id da indicação aprovada
 * @param aprendiz       dados do aprendiz, com CPF mascarado
 * @param vaga           dados da vaga
 * @param contratacao    alocação registrada, ou {@code null} se ainda não houver
 * @param porQueIndicado registro do momento da indicação
 */
@Schema(description = "Detalhe do aprovado, da vaga e da contratação")
public record AprovadoDetalheDTO(
        Long indicacaoId,
        AprendizResponseDTO aprendiz,
        Vaga vaga,
        Contratacao contratacao,
        PorQueIndicado porQueIndicado
) {

    /**
     * Dados da vaga.
     *
     * @param id               id da oportunidade
     * @param titulo           título
     * @param area             área
     * @param localTrabalho    local de trabalho
     * @param turno            turno da vaga
     * @param responsavelNome  gestor da fábrica responsável
     * @param responsavelEmail e-mail do responsável
     */
    public record Vaga(Long id, String titulo, String area, String localTrabalho, TurnoOportunidade turno,
                       String responsavelNome, String responsavelEmail) {
    }

    /**
     * Dados da contratação (alocação).
     *
     * @param alocacaoId      id da alocação
     * @param areaDestino     área onde o aprendiz foi alocado
     * @param dataAlocacao    data da alocação
     * @param status          status da alocação
     * @param responsavelNome responsável pela alocação
     */
    public record Contratacao(Long alocacaoId, String areaDestino, LocalDate dataAlocacao, StatusAlocacao status,
                              String responsavelNome) {
    }

    /**
     * Registro do momento da indicação (RF14-A8).
     *
     * @param score       score no momento da indicação
     * @param perfilPesos perfil de pesos usado
     * @param composicao  composição do score por critério
     * @param indicadoPor nome de quem indicou
     * @param indicadoEm  quando a indicação foi feita
     */
    public record PorQueIndicado(BigDecimal score, String perfilPesos, Map<String, Object> composicao,
                                 String indicadoPor, OffsetDateTime indicadoEm) {
    }
}
