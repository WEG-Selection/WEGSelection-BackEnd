package com.example.WEG_Selection.aprendiz.mapper;

import com.example.WEG_Selection.aprendiz.dto.AprendizResponseDTO;
import com.example.WEG_Selection.aprendiz.dto.AreaInteresseDTO;
import com.example.WEG_Selection.aprendiz.dto.NotaResponseDTO;
import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.model.AreaInteresse;
import com.example.WEG_Selection.aprendiz.model.NotaMateria;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class AprendizMapper {

    public AprendizResponseDTO toResponse(Aprendiz aprendiz) {
        return toResponseComScore(aprendiz, null);
    }

    public AprendizResponseDTO toResponseComScore(Aprendiz aprendiz, BigDecimal scoreMatch) {
        if (aprendiz == null) {
            return null;
        }

        Long turmaId = aprendiz.getTurma() != null ? aprendiz.getTurma().getId() : null;

        Set<AreaInteresseDTO> areasInteresseDTO = aprendiz.getAreasInteresse() != null
                ? aprendiz.getAreasInteresse().stream()
                .map(this::toAreaInteresseDTO)
                .collect(Collectors.toSet())
                : Collections.emptySet();

        List<NotaResponseDTO> notasDTO = aprendiz.getNotas() != null
                ? aprendiz.getNotas().stream()
                .map(this::toNotaResponseDTO)
                .toList()
                : Collections.emptyList();

        return AprendizResponseDTO.builder()
                .id(aprendiz.getId())
                .nomeCompleto(aprendiz.getNomeCompleto())
                .cpf(aprendiz.getCpf())
                .dataNascimento(aprendiz.getDataNascimento())
                .email(aprendiz.getEmail())
                .telefone(aprendiz.getTelefone())
                .endereco(aprendiz.getEndereco())
                .matricula(aprendiz.getMatricula())
                .turmaId(turmaId)
                .moduloAtual(aprendiz.getModuloAtual())
                .mediaGlobal(aprendiz.getMediaGlobal())
                .frequenciaPercentual(aprendiz.getFrequenciaPercentual())
                .status(aprendiz.getStatus())
                .dataInicioCurso(aprendiz.getDataInicioCurso())
                .dataFimCurso(aprendiz.getDataFimCurso())
                .areasInteresse(areasInteresseDTO)
                .notas(notasDTO)
                .scoreMatch(scoreMatch)
                .criadoEm(aprendiz.getCriadoEm())
                .atualizadoEm(aprendiz.getAtualizadoEm())
                .build();
    }

    private AreaInteresseDTO toAreaInteresseDTO(AreaInteresse area) {
        if (area == null) return null;
        return new AreaInteresseDTO(
                area.getId(),
                area.getNome()
        );
    }

    private NotaResponseDTO toNotaResponseDTO(NotaMateria nota) {
        if (nota == null || nota.getMateria() == null) return null;
        return new NotaResponseDTO(
                nota.getMateria().name(),
                nota.getMateria().getNomeExibicao(),
                nota.getNota()
        );
    }
}