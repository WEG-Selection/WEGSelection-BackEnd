package com.example.WEG_Selection.oportunidade.mapper;

import com.example.WEG_Selection.disciplina.model.Disciplina;
import com.example.WEG_Selection.matching.model.enums.PerfilPesos;
import com.example.WEG_Selection.oportunidade.dto.OportunidadeRequisitoDTO;
import com.example.WEG_Selection.oportunidade.dto.OportunidadeResponseDTO;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.model.OportunidadeRequisito;
import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import com.example.WEG_Selection.usuario.mapper.UsuarioMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Converte entidades de oportunidade e de requisito nos respectivos DTOs de saída,
 * convertendo o criador e os coordenadores para não expor entidades JPA.
 *
 * <p>Atende RF10-A2 (specs/003-oportunidades-e-requisitos).</p>
 */
@Component
@RequiredArgsConstructor
public class OportunidadeMapper {

    private final UsuarioMapper usuarioMapper;

    /**
     * Converte uma oportunidade para o DTO de saída, incluindo criador, coordenadores e
     * requisitos.
     *
     * @param entity oportunidade a converter
     * @return DTO da oportunidade ou {@code null} se a entidade for {@code null}
     */
    public OportunidadeResponseDTO toResponse(Oportunidade entity) {
        if (entity == null) return null;

        UsuarioResponseDTO criadoPorDTO = (entity.getCriadoPor() != null)
                ? usuarioMapper.toResponse(entity.getCriadoPor())
                : null;

        Set<UsuarioResponseDTO> coordenadoresDTO = (entity.getCoordenadores() != null)
                ? entity.getCoordenadores().stream()
                .map(usuarioMapper::toResponse)
                .collect(Collectors.toSet())
                : Collections.emptySet();

        List<OportunidadeRequisitoDTO> requisitosDTO = (entity.getRequisitos() != null)
                ? entity.getRequisitos().stream()
                .map(this::toRequisitoDTO)
                .toList()
                : Collections.emptyList();

        return OportunidadeResponseDTO.builder()
                .id(entity.getId())
                .titulo(entity.getTitulo())
                .descricao(entity.getDescricao())
                .quantidadeVagas(entity.getQuantidadeVagas())
                .area(entity.getArea())
                .localTrabalho(entity.getLocalTrabalho())
                .turno(entity.getTurno())
                .dataRecebimento(entity.getDataRecebimento())
                .prazoIndicacao(entity.getPrazoIndicacao())
                .criadoPor(criadoPorDTO)
                .statusOportunidade(entity.getStatusOportunidade())
                .criadoEm(entity.getCriadoEm())
                .atualizadoEm(entity.getAtualizadoEm())
                .perfilPesos(PerfilPesos.deValorGravado(entity.getPerfilPesos()))
                .requisitos(requisitosDTO)
                .responsavelNome(entity.getResponsavelNome())
                .responsavelEmail(entity.getResponsavelEmail())
                .build();
    }

    /**
     * Converte um requisito para o DTO de saída, trazendo apenas os ids das disciplinas.
     *
     * @param entity requisito a converter
     * @return DTO do requisito ou {@code null} se a entidade for {@code null}
     */
    public OportunidadeRequisitoDTO toRequisitoDTO(OportunidadeRequisito entity) {
        if (entity == null) return null;

        Set<Long> disciplinasIds = (entity.getDisciplinas() != null)
                ? entity.getDisciplinas().stream()
                .map(Disciplina::getId)
                .collect(Collectors.toSet())
                : Collections.emptySet();

        return new OportunidadeRequisitoDTO(
                entity.getId(),
                entity.getDescricao(),
                entity.getTipo(),
                entity.getObrigatorio(),
                entity.getNotaMinima(),
                disciplinasIds,
                entity.getCompetenciaId()
        );
    }
}
