package com.example.WEG_Selection.usuario.service;

import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.usuario.dto.UsuarioPermissoesResponseDTO;
import com.example.WEG_Selection.usuario.dto.UsuarioRequestDTO;
import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import com.example.WEG_Selection.usuario.dto.UsuarioUpdateRequestDTO;
import com.example.WEG_Selection.usuario.mapper.UsuarioMapper;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final UsuarioMapper usuarioMapper;

    @Transactional(readOnly = true)
    public Page<UsuarioResponseDTO> findAll(Pageable pageable) {
        return usuarioRepository.findAll(pageable)
                .map(usuarioMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public UsuarioResponseDTO findById(UUID id) {
        return usuarioRepository.findById(id)
                .map(usuarioMapper::toResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com id: " + id));
    }

    @Transactional
    public UsuarioResponseDTO create(UsuarioRequestDTO request) {
        Usuario usuario = usuarioMapper.toEntity(request);
        usuario = usuarioRepository.save(usuario);
        return usuarioMapper.toResponse(usuario);
    }

    @Transactional(readOnly = true)
    public UsuarioPermissoesResponseDTO findPermissoesByUsuarioId(UUID id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com id: " + id));

        return usuarioMapper.toResponsePermission(
                usuario
        );
    }

    public UsuarioResponseDTO fullUpdate(UUID id, UsuarioUpdateRequestDTO request){
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com id: " + id));

        usuario.setNome(request.nome());
        usuario.setEmail(request.email());
        usuario.setMatricula(request.matricula());
        usuario.setRole(request.role());
        usuario.setAtivo(request.ativo());
        usuario.setAtualizadoEm(request.atualizadoEm());
        usuario.setCriadoEm(request.criadoEm());
        usuario.setUnidade(request.unidade());
        usuario.setTurmas(request.turmas());

        return usuarioMapper.toResponse(
                usuario
        );
    }
}