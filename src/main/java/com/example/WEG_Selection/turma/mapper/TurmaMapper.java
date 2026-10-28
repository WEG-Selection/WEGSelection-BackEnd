package com.example.WEG_Selection.turma.mapper;

import com.example.WEG_Selection.compartilhado.dto.ResumoDTO;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.turma.dto.TurmaResumo;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.usuario.model.Usuario;
import org.springframework.stereotype.Component;

/**
 * Converte a entidade {@link Turma} no resumo de resposta, sem expor entidades JPA.
 *
 * <p>Atende RF04-A5 e RF04-A6 (specs/001-aprendizes-e-turmas).</p>
 */
@Component
public class TurmaMapper {

    /**
     * Converte uma turma para o DTO de saída, expondo curso, unidade, coordenador e
     * gestor apenas como id e nome.
     *
     * @param entity turma a converter
     * @return resumo da turma ou {@code null} se a entidade for {@code null}
     */
    public TurmaResumo toResumo(Turma entity) {
        if (entity == null) {
            return null;
        }

        return TurmaResumo.builder()
                .id(entity.getId())
                .codigo(entity.getCodigo())
                .ano(entity.getAno())
                .curso(paraResumo(entity.getCurso()))
                .unidade(paraResumo(entity.getUnidade()))
                .coordenador(paraResumo(entity.getCoordenador()))
                .gestor(paraResumo(entity.getGestor()))
                .dataInicio(entity.getDataInicio())
                .dataFim(entity.getDataFim())
                .status(entity.getStatus())
                .turno(entity.getTurno())
                .build();
    }

    /**
     * Converte um curso no resumo de id e nome.
     *
     * @param curso curso a converter; pode ser {@code null}
     * @return resumo do curso ou {@code null}
     */
    private ResumoDTO paraResumo(Curso curso) {
        return curso == null ? null : new ResumoDTO(curso.getId(), curso.getNome());
    }

    /**
     * Converte uma unidade no resumo de id e nome.
     *
     * @param unidade unidade a converter; pode ser {@code null}
     * @return resumo da unidade ou {@code null}
     */
    private ResumoDTO paraResumo(Unidade unidade) {
        return unidade == null ? null : new ResumoDTO(unidade.getId(), unidade.getNome());
    }

    /**
     * Converte um usuário responsável no resumo de id e nome.
     *
     * @param usuario usuário a converter; pode ser {@code null}
     * @return resumo do responsável ou {@code null}
     */
    private ResumoDTO paraResumo(Usuario usuario) {
        return usuario == null ? null : new ResumoDTO(usuario.getId(), usuario.getNome());
    }
}
