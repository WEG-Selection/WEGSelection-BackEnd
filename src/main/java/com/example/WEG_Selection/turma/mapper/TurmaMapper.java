package com.example.WEG_Selection.turma.mapper;

import com.example.WEG_Selection.turma.dto.ResponsavelTurmaDTO;
import com.example.WEG_Selection.turma.dto.TurmaResponseDTO;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.usuario.model.Usuario;
import org.springframework.stereotype.Component;

/**
 * Converte a entidade {@link Turma} no DTO de resposta.
 *
 * <p>Atende RF04-A5 e RF04-A6 (specs/001-aprendizes-e-turmas).</p>
 */
@Component
public class TurmaMapper {

    /**
     * Converte uma turma para o DTO de saída, expondo coordenador e gestor
     * apenas como id e nome.
     *
     * @param entity turma a converter
     * @return DTO de resposta ou {@code null} se a entidade for {@code null}
     */
    public TurmaResponseDTO toResponse(Turma entity){
        if (entity == null) {
            return null;
        }

        return TurmaResponseDTO.builder()
                .id(entity.getId())
                .codigo(entity.getCodigo())
                .ano(entity.getAno())
                .curso(entity.getCurso())
                .unidade(entity.getUnidade())
                .coordenador(paraResponsavel(entity.getCoordenador()))
                .gestor(paraResponsavel(entity.getGestor()))
                .aprendizes(entity.getAprendizes())
                .dataInicio(entity.getDataInicio())
                .dataFim(entity.getDataFim())
                .status(entity.getStatus())
                .turno(entity.getTurno())
                .build();
    }

    /**
     * Converte um usuário responsável no resumo de id e nome.
     *
     * @param usuario usuário a converter; pode ser {@code null}
     * @return resumo do responsável ou {@code null} se não houver
     */
    private ResponsavelTurmaDTO paraResponsavel(Usuario usuario) {
        if (usuario == null) {
            return null;
        }
        return new ResponsavelTurmaDTO(usuario.getId(), usuario.getNome());
    }
}
