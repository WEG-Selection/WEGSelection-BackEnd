package com.example.WEG_Selection.alocacao.mapper;

import com.example.WEG_Selection.alocacao.dto.AlocacaoResponseDTO;
import com.example.WEG_Selection.alocacao.model.Alocacao;
import com.example.WEG_Selection.usuario.model.Usuario;
import org.springframework.stereotype.Component;

/**
 * Converte {@link Alocacao} em {@link AlocacaoResponseDTO}, expondo apenas id e nome do
 * responsável (constituição, regra 4).
 *
 * <p>Atende RF17-A1 e RF17-A2 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Component
public class AlocacaoMapper {

    /**
     * Monta a representação de saída de uma alocação.
     *
     * @param entity alocação a converter
     * @return DTO de saída, ou {@code null} se a alocação for nula
     */
    public AlocacaoResponseDTO toResponse(Alocacao entity) {
        if (entity == null) {
            return null;
        }

        Usuario responsavel = entity.getResponsavel();

        return AlocacaoResponseDTO.builder()
                .id(entity.getId())
                .indicacaoId(entity.getIndicacao() != null ? entity.getIndicacao().getId() : null)
                .areaDestino(entity.getAreaDestino())
                .dataAlocacao(entity.getDataAlocacao())
                .responsavelId(responsavel != null ? responsavel.getId() : null)
                .responsavelNome(responsavel != null ? responsavel.getNome() : null)
                .status(entity.getStatus())
                .criadoEm(entity.getCriadoEm())
                .build();
    }
}
