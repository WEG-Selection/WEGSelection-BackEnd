package com.example.WEG_Selection.interesse.mapper;

import com.example.WEG_Selection.interesse.dto.InteresseRequestDTO;
import com.example.WEG_Selection.interesse.dto.InteresseResponseDTO;
import com.example.WEG_Selection.interesse.model.Interesse;
import lombok.Builder;
import org.springframework.stereotype.Component;

/**
 * Conversão entre as áreas de interesse e seus DTOs da API.
 *
 * <p>Atende RF05-A7 (specs/002-conversas-e-interesses).</p>
 */
@Component

public class InteresseMapper {

    /**
     * Cria uma entidade a partir do corpo da requisição, já ativa.
     *
     * @param dto nome e descrição informados
     * @return nova entidade de área de interesse
     */
    public Interesse toEntity(InteresseRequestDTO dto){
        Interesse area = new Interesse();
        area.setNome(dto.getNome());
        area.setDescricao(dto.getDescricao());
        area.setAtivo(true);

        return area;
    }

    /**
     * Copia nome e descrição do corpo da requisição para a entidade existente.
     *
     * @param area entidade a atualizar
     * @param dto  novos dados
     */
    public void updateEntity(Interesse area, InteresseRequestDTO dto){
        area.setNome(dto.getNome());
        area.setDescricao(dto.getDescricao());
    }

    /**
     * Converte a entidade no DTO de resposta.
     *
     * @param area entidade de área de interesse
     * @return DTO correspondente
     */
    public InteresseResponseDTO toResponseDTO(Interesse area){
        return InteresseResponseDTO.builder()
                .id(area.getId())
                .nome(area.getNome())
                .descricao(area.getDescricao())
                .ativo(area.isAtivo())
                .build();
    }
}
