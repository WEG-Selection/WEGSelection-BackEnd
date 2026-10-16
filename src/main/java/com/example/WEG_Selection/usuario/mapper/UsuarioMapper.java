package com.example.WEG_Selection.usuario.mapper;

import com.example.WEG_Selection.usuario.dto.UsuarioPermissoesResponseDTO;
import com.example.WEG_Selection.usuario.dto.UsuarioRequestDTO;
import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import com.example.WEG_Selection.usuario.model.Usuario;
import org.springframework.stereotype.Component;

@Component
public class UsuarioMapper {

    public Usuario toEntity(UsuarioRequestDTO request) {
        if (request == null) {
            return null;
        }

        Usuario usuario = new Usuario();
        usuario.setNome(request.nome());
        usuario.setEmail(request.email());
        usuario.setSenhaHash(request.senhaHash());
        usuario.setMatricula(request.matricula());
        usuario.setAtivo(request.ativo());
        usuario.setRole(request.role());
        usuario.setUnidadeId(request.unidadeId());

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
                .role(entity.getRole())
                .unidadeId(entity.getUnidadeId())
                .criadoEm(entity.getCriadoEm())
                .atualizadoEm(entity.getAtualizadoEm())
                .build();
    }
}
