package com.example.WEG_Selection.oportunidade.dto;

import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import lombok.Builder;
import org.springframework.cglib.core.Local;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

@Builder
public record OportunidadeResponseDTO(
        Long id,
        String titulo,
        String descricao,
        Integer quantidadeVagas,
        String area,
        String localTrabalho,
        String turno,
        LocalDate dataRecebimento,
        LocalDate prazoIndicacao,
        String perfilPesos,
        UsuarioResponseDTO criadoPor,
        String status,
        OffsetDateTime criadoEm,
        OffsetDateTime atualizadoEm,
        Set<UsuarioResponseDTO> coordenadores,
        List<OportunidadeRequisitoDTO> requisitos
) {}