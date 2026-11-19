package com.example.WEG_Selection.entrevista.mapper;

import com.example.WEG_Selection.entrevista.dto.EntrevistaResponseDTO;
import com.example.WEG_Selection.entrevista.dto.ResultadoEntrevistaDTO;
import com.example.WEG_Selection.entrevista.model.Entrevista;
import com.example.WEG_Selection.entrevista.model.ResultadoEntrevista;
import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import com.example.WEG_Selection.usuario.mapper.UsuarioMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Converte entidades de entrevista e de resultado de entrevista nos respectivos DTOs de
 * saída, resolvendo o usuário relacionado por meio do {@link UsuarioMapper}.
 *
 * <p>Atende RF16-A1, RF16-A2 e RF16-A3 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Component
@RequiredArgsConstructor
public class EntrevistaMapper {

    private final UsuarioMapper usuarioMapper;

    /**
     * Converte uma entrevista em DTO de saída.
     *
     * @param entity entrevista de origem; pode ser {@code null}
     * @return DTO correspondente ou {@code null} quando a origem for {@code null}
     */
    public EntrevistaResponseDTO toResponse(Entrevista entity) {
        if (entity == null) return null;

        UsuarioResponseDTO agendadoPorDTO = (entity.getAgendadoPor() != null)
                ? usuarioMapper.toResponse(entity.getAgendadoPor())
                : null;

        ResultadoEntrevistaDTO resultadoDTO = (entity.getResultado() != null)
                ? toResultadoDTO(entity.getResultado())
                : null;

        return EntrevistaResponseDTO.builder()
                .id(entity.getId())
                .indicacaoId(entity.getIndicacao() != null ? entity.getIndicacao().getId() : null)
                .agendadoPor(agendadoPorDTO)
                .gestor(entity.getGestor())
                .dataHora(entity.getDataHora())
                .localEntrevista(entity.getLocalEntrevista())
                .observacao(entity.getObservacao())
                .status(entity.getStatus())
                .criadoEm(entity.getCriadoEm())
                .atualizadoEm(entity.getAtualizadoEm())
                .resultado(resultadoDTO)
                .build();
    }

    /**
     * Converte um resultado de entrevista em DTO de saída.
     *
     * @param entity resultado de entrevista de origem; pode ser {@code null}
     * @return DTO correspondente ou {@code null} quando a origem for {@code null}
     */
    public ResultadoEntrevistaDTO toResultadoDTO(ResultadoEntrevista entity) {
        if (entity == null) return null;

        UsuarioResponseDTO registradoPorDTO = (entity.getRegistradoPor() != null)
                ? usuarioMapper.toResponse(entity.getRegistradoPor())
                : null;

        return new ResultadoEntrevistaDTO(
                entity.getId(),
                entity.getResultado(),
                entity.getObservacao(),
                registradoPorDTO,
                entity.getRegistradoEm()
        );
    }
}