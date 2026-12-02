package com.example.WEG_Selection.aprendiz.mapper;

import com.example.WEG_Selection.aprendiz.dto.AprendizElegivelIndicacaoDTO;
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

/**
 * Converte a entidade {@link Aprendiz} no DTO de resposta, achatando turma, áreas
 * de interesse e notas. O CPF nunca sai em claro: volta sempre mascarado.
 *
 * <p>Atende RF04-A1, RF04-A2 e RF07-A6 (specs/001-aprendizes-e-turmas) e a constituição,
 * regra 4.</p>
 */
@Component
public class AprendizMapper {

    /** Máscara do CPF definida em RF04-A2. */
    static final String CPF_MASCARADO = "•••.•••.•••-••";

    /**
     * Converte um aprendiz no DTO de resposta sem score de matching.
     *
     * @param aprendiz entidade a converter; pode ser {@code null}
     * @return DTO do aprendiz ou {@code null} se a entidade for {@code null}
     */
    public AprendizResponseDTO toResponse(Aprendiz aprendiz) {
        return toResponseComScore(aprendiz, null);
    }

    /**
     * Converte um aprendiz no DTO de resposta incluindo o score de matching.
     *
     * @param aprendiz   entidade a converter; pode ser {@code null}
     * @param scoreMatch score calculado no ranking, ou {@code null} quando não aplicável
     * @return DTO do aprendiz ou {@code null} se a entidade for {@code null}
     */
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
                .cpf(mascararCpf(aprendiz.getCpf()))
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

    private String mascararCpf(String cpf) {
        return cpf == null || cpf.isBlank() ? null : CPF_MASCARADO;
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

    public AprendizElegivelIndicacaoDTO toElegivelIndicacao(Aprendiz aprendiz) {
        return new AprendizElegivelIndicacaoDTO(
                aprendiz.getId(),
                aprendiz.getNomeCompleto(),
                aprendiz.getMatricula(),
                aprendiz.getTurma() != null ? aprendiz.getTurma().getId() : null,
                aprendiz.getDataFimCurso(),
                aprendiz.getStatus(),
                Boolean.TRUE.equals(aprendiz.getIndicado())
        );
    }
}