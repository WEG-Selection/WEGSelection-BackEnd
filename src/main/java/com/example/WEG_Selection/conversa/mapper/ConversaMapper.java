package com.example.WEG_Selection.conversa.mapper;

import com.example.WEG_Selection.conversa.dto.ConversaResponseDTO;
import com.example.WEG_Selection.conversa.model.Conversa;
import com.example.WEG_Selection.usuario.model.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Conversão das conversas nos DTOs da API.
 *
 * <p>Atende RF05-A1 (specs/002-conversas-e-interesses).</p>
 */
@Component
@RequiredArgsConstructor
public class ConversaMapper {

    private final CompetenciaMapper competenciaMapper;

    /**
     * Converte uma conversa na resposta da API.
     *
     * @param conversa conversa persistida
     * @return DTO da conversa, ou {@code null} quando a entidade é {@code null}
     */
    public ConversaResponseDTO toResponse(Conversa conversa) {
        if (conversa == null) {
            return null;
        }

        return new ConversaResponseDTO(
                conversa.getId(),
                conversa.getAprendiz() != null ? conversa.getAprendiz().getId() : null,
                toAutor(conversa.getUsuario()),
                conversa.getDataConversa(),
                conversa.getAssunto(),
                conversa.getConteudo(),
                competenciaMapper.toRespostas(conversa.getCompetencias()),
                conversa.getCriadoEm()
        );
    }

    /**
     * Converte o autor da conversa no DTO de autor.
     *
     * @param usuario usuário autor, ou {@code null}
     * @return DTO do autor, ou {@code null} quando não há autor
     */
    public ConversaResponseDTO.Autor toAutor(Usuario usuario) {
        if (usuario == null) {
            return null;
        }
        return new ConversaResponseDTO.Autor(usuario.getId(), usuario.getNome());
    }
}
