package com.example.WEG_Selection.usuario.service;

import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.unidade.repository.UnidadeRepository;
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

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final UnidadeRepository unidadeRepository;
    private final UsuarioMapper usuarioMapper;

    @Transactional(readOnly = true)
    public Page<UsuarioResponseDTO> findAll(Pageable pageable) {
        return usuarioRepository.findAll(pageable)
                .map(usuarioMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public UsuarioResponseDTO findById(Long id) {
        return usuarioRepository.findById(id)
                .map(usuarioMapper::toResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com id: " + id));
    }

    @Transactional
    public UsuarioResponseDTO create(UsuarioRequestDTO request) {
        Usuario usuario = usuarioMapper.toEntity(request);

        if (request.unidade().id() != null) {
            Unidade unidade = unidadeRepository.findById(request.unidade().id())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Unidade não encontrada com id: " + request.unidade().id()));
            usuario.setUnidade(unidade);
        }

        usuario = usuarioRepository.save(usuario);
        return usuarioMapper.toResponse(usuario);
    }

    @Transactional(readOnly = true)
    public UsuarioPermissoesResponseDTO findPermissoesByUsuarioId(Long id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com id: " + id));

        return usuarioMapper.toResponsePermission(usuario);
    }

    @Transactional
    public UsuarioResponseDTO partialUpdate(Long id, UsuarioUpdateRequestDTO request) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com id: " + id));

        if (request.nome() != null) usuario.setNome(request.nome());
        if (request.email() != null) usuario.setEmail(request.email());
        if (request.matricula() != null) usuario.setMatricula(request.matricula());
        if (request.role() != null) usuario.setRole(request.role());
        if (request.ativo() != null) usuario.setAtivo(request.ativo());

        if (request.unidade() != null && request.unidade().id() != null) {
            Unidade unidade = unidadeRepository.findById(request.unidade().id())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Unidade não encontrada com id: " + request.unidade().id()));
            usuario.setUnidade(unidade);
        }

        usuario = usuarioRepository.save(usuario);
        return usuarioMapper.toResponse(usuario);
    }

    @Transactional
    public UsuarioResponseDTO fullUpdate(Long id, UsuarioUpdateRequestDTO request) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com id: " + id));

        usuario.setNome(request.nome());
        usuario.setEmail(request.email());
        usuario.setMatricula(request.matricula());
        usuario.setRole(request.role());
        usuario.setAtivo(request.ativo());

        if (request.unidade() != null) {
            Unidade unidade = unidadeRepository.findById(request.unidade().id())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Unidade não encontrada com id: " + request.unidade().id()));
            usuario.setUnidade(unidade);
        } else {
            usuario.setUnidade(null);
        }

        usuario = usuarioRepository.save(usuario);
        return usuarioMapper.toResponse(usuario);
    }
}