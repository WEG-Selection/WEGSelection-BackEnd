package com.example.WEG_Selection.aprendiz.mapper;

import com.example.WEG_Selection.aprendiz.dto.AprendizResponseDTO;
import com.example.WEG_Selection.aprendiz.dto.AreaInteresseDTO;
import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.model.AreaInteresse;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.stream.Collectors;

@Component
public class AprendizMapper {

    public AprendizResponseDTO toResponse(Aprendiz entity) {
        if (entity == null) return null;

        var areasDTO = (entity.getAreasInteresse() != null)
                ? entity.getAreasInteresse().stream()
                .map(this::toAreaInteresseDTO)
                .collect(Collectors.toSet())
                : Collections.<AreaInteresseDTO>emptySet();

        return AprendizResponseDTO.builder()
                .id(entity.getId())
                .nomeCompleto(entity.getNomeCompleto())
                .cpf(entity.getCpf())
                .dataNascimento(entity.getDataNascimento())
                .email(entity.getEmail())
                .telefone(entity.getTelefone())
                .endereco(entity.getEndereco())
                .matricula(entity.getMatricula())
                .turmaId(entity.getTurma() != null ? entity.getTurma().getId() : null)
                .moduloAtual(entity.getModuloAtual())
                .mediaGlobal(entity.getMediaGlobal())
                .frequenciaPercentual(entity.getFrequenciaPercentual())
                .status(entity.getStatus())
                .dataInicioCurso(entity.getDataInicioCurso())
                .dataFimCurso(entity.getDataFimCurso())
                .areasInteresse(areasDTO)
                .criadoEm(entity.getCriadoEm())
                .atualizadoEm(entity.getAtualizadoEm())
                .build();
    }

    public AreaInteresseDTO toAreaInteresseDTO(AreaInteresse entity) {
        if (entity == null) return null;
        return new AreaInteresseDTO(
                entity.getId(),
                entity.getNome(),
                entity.getDescricao(),
                entity.getAtivo()
        );
    }
}