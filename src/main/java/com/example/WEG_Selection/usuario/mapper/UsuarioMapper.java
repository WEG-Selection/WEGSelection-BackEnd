package com.example.WEG_Selection.usuario.mapper;

import com.example.WEG_Selection.usuario.dto.UsuarioRequestDTO;
import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import com.example.WEG_Selection.usuario.model.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashSet;

@RequiredArgsConstructor
@Component
public class UsuarioMapper {

    private final UnidadeMapper unidadeMapper;
    private final TurmaMapper turmaMapper;

    public Usuario toEntity(UsuarioRequestDTO request) {
        if (request == null) {
            return null;
        }

        Usuario usuario = new Usuario();
        usuario.setNome(request.nome());
        usuario.setEmail(request.email());
        usuario.setMatricula(request.matricula());
        usuario.setAtivo(request.ativo() != null ? request.ativo() : true);
        usuario.setRole(request.role());

        return usuario;
    }

    public UsuarioResponseDTO toResponse(Usuario entity) {
        if (entity == null) {
            return null;
        }

        return UsuarioResponseDTO.builder()
                .id(entity.getId())
                .nome(entity.getNome())
                .email(entity.getEmail())
                .matricula(entity.getMatricula())
                .ativo(entity.getAtivo())
                .funcao(entity.getFuncao())
                .criadoEm(entity.getCriadoEm())
                .atualizadoEm(entity.getAtualizadoEm())
                .unidades(entity.getUnidades().stream()
                        .map(unidadeMapper::toResponse)
                        .toList())
                .turmas(entity.getTurmas().stream()
                        .map(turmaMapper::toResponse)
                        .toList())
                .build();
    }
}