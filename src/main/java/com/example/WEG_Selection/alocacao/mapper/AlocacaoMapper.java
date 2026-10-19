package com.example.WEG_Selection.alocacao.mapper;

import com.example.WEG_Selection.alocacao.dto.AlocacaoResponseDTO;
import com.example.WEG_Selection.alocacao.model.Alocacao;
import com.example.WEG_Selection.disciplina.mapper.DisciplinaMapper;
import com.example.WEG_Selection.turma.mapper.TurmaMapper;
import com.example.WEG_Selection.usuario.mapper.UsuarioMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AlocacaoMapper {

    private final TurmaMapper turmaMapper;
    private final DisciplinaMapper disciplinaMapper;
    private final UsuarioMapper usuarioMapper;

    public AlocacaoResponseDTO toResponse(Alocacao entity) {
        if (entity == null) return null;

        return AlocacaoResponseDTO.builder()
                .id(entity.getId())
                .turma(entity.getTurma() != null ? turmaMapper.toResponse(entity.getTurma()) : null)
                .disciplina(entity.getDisciplina() != null ? disciplinaMapper.toResponse(entity.getDisciplina()) : null)
                .instrutor(entity.getInstrutor() != null ? usuarioMapper.toResponse(entity.getInstrutor()) : null)
                .cargaHorariaAlocada(entity.getCargaHorariaAlocada())
                .build();
    }
}