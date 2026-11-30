package com.example.WEG_Selection.usuario.service;

import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RegraDeNegocioException;
import com.example.WEG_Selection.notificacao.service.NotificacaoService;
import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.unidade.repository.UnidadeRepository;
import com.example.WEG_Selection.usuario.dto.UsuarioPermissoesResponseDTO;
import com.example.WEG_Selection.usuario.dto.UsuarioRequestDTO;
import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import com.example.WEG_Selection.usuario.dto.UsuarioUpdateRequestDTO;
import com.example.WEG_Selection.usuario.mapper.UsuarioMapper;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Regras de gerenciamento de colaboradores (spec 000, RF02).
 *
 * <p>A senha do cadastro é gravada apenas como hash BCrypt, nunca em texto puro
 * (RF01-A5); por isso a codificação fica aqui, não no mapper. Perfis, permissões e
 * escopo são resolvidos fora daqui (constituição, regra 3).</p>
 */
@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final UnidadeRepository unidadeRepository;
    private final UsuarioMapper usuarioMapper;
    private final PasswordEncoder passwordEncoder;
    private final NotificacaoService notificacaoService;

    /**
     * Lista colaboradores de forma paginada.
     *
     * @param pageable paginação e ordenação
     * @return página de colaboradores convertidos para DTO
     */
    @Transactional(readOnly = true)
    public Page<UsuarioResponseDTO> findAll(Pageable pageable) {
        return usuarioRepository.findAll(pageable)
                .map(usuarioMapper::toResponse);
    }

    /**
     * Busca um colaborador pelo identificador.
     *
     * @param id identificador do usuário
     * @return o colaborador convertido para DTO
     * @throws RecursoNaoEncontradoException se o usuário não existir
     */
    @Transactional(readOnly = true)
    public UsuarioResponseDTO findById(Long id) {
        return usuarioRepository.findById(id)
                .map(usuarioMapper::toResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com id: " + id));
    }

    /**
     * Cadastra um colaborador, gravando a senha como hash BCrypt.
     *
     * <p>Cria o vínculo com a unidade quando informada. Cada perfil passa a poder fazer login
     * com as credenciais cadastradas, pois a senha é persistida de forma verificável.</p>
     *
     * <p>Após a confirmação da transação, o novo usuário recebe o e-mail de apresentação
     * do WEG Selection com o login e a senha pré-cadastrada. A senha em texto puro só
     * existe em memória para montar esse e-mail; não é gravada nem registrada em log.</p>
     *
     * @param request dados do cadastro (nome, e-mail, senha, matrícula, perfil e unidade)
     * @return o colaborador criado
     * @throws RecursoNaoEncontradoException se a unidade informada não existir
     */
    @Transactional
    public UsuarioResponseDTO create(UsuarioRequestDTO request) {
        Usuario usuario = usuarioMapper.toEntity(request);
        usuario.setSenhaHash(passwordEncoder.encode(request.senha()));

        if (request.unidade() != null && request.unidade().id() != null) {
            Unidade unidade = unidadeRepository.findById(request.unidade().id())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Unidade não encontrada com id: " + request.unidade().id()));
            usuario.setUnidade(unidade);
        }

        usuario = usuarioRepository.save(usuario);

        // N-17: a senha não vai mais no e-mail; o usuário cria a dele pelo "Esqueci minha senha".
        notificacaoService.notificarUsuarioCadastrado(usuario.getId());

        return usuarioMapper.toResponse(usuario);
    }

    /**
     * Devolve o perfil e o escopo do usuário para a tela de permissões (somente leitura).
     *
     * @param id identificador do usuário
     * @return o DTO com perfil, unidade e ids das turmas
     * @throws RecursoNaoEncontradoException se o usuário não existir
     */
    @Transactional(readOnly = true)
    public UsuarioPermissoesResponseDTO findPermissoesByUsuarioId(Long id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com id: " + id));

        return usuarioMapper.toResponsePermission(usuario);
    }

    /**
     * Atualiza apenas os campos informados, ignorando os nulos (edição parcial).
     *
     * @param id identificador do usuário
     * @param request campos a atualizar
     * @return o usuário atualizado
     * @throws RecursoNaoEncontradoException se o usuário ou a unidade informada não existirem
     * @throws RegraDeNegocioException se rebaixar ou desativar o último administrador ativo (RF02-A7)
     */
    @Transactional
    public UsuarioResponseDTO partialUpdate(Long id, UsuarioUpdateRequestDTO request) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com id: " + id));

        garantirOutroAdministradorAtivo(usuario,
                request.role() != null ? request.role() : usuario.getRole(),
                request.ativo() != null ? request.ativo() : usuario.getAtivo());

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

    /**
     * Substitui todos os dados editáveis do usuário.
     *
     * @param id identificador do usuário
     * @param request dados completos do usuário
     * @return o usuário atualizado
     * @throws RecursoNaoEncontradoException se o usuário ou a unidade informada não existirem
     * @throws RegraDeNegocioException se rebaixar ou desativar o último administrador ativo (RF02-A7)
     */
    @Transactional
    public UsuarioResponseDTO fullUpdate(Long id, UsuarioUpdateRequestDTO request) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com id: " + id));

        garantirOutroAdministradorAtivo(usuario, request.role(), request.ativo());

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

    /**
     * Desativa um colaborador em vez de excluí-lo: ele deixa de fazer login e o histórico
     * fica preservado. O último administrador ativo não pode ser desativado.
     *
     * <p>Atende RF02-A3 e RF02-A7 (specs/000-login-perfis-e-permissoes); corrige a NC-17.</p>
     *
     * @param id identificador do usuário
     * @throws RecursoNaoEncontradoException se o usuário não existir
     * @throws RegraDeNegocioException se o usuário for o último administrador ativo (RF02-A7)
     */
    @Transactional
    public void delete(Long id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com id: " + id));

        garantirOutroAdministradorAtivo(usuario, usuario.getRole(), false);
        usuario.setAtivo(false);
        usuarioRepository.save(usuario);
    }

    /**
     * Impede que a alteração deixe o sistema sem administrador ativo (RF02-A7): recusa
     * rebaixar ou desativar o usuário quando ele é o único {@code ADMINISTRADOR} ativo.
     *
     * @param usuario   usuário como está hoje
     * @param novoRole  perfil que ele terá depois da alteração
     * @param novoAtivo situação que ele terá depois da alteração
     * @throws RegraDeNegocioException se ele for o último administrador ativo
     */
    private void garantirOutroAdministradorAtivo(Usuario usuario, Role novoRole, Boolean novoAtivo) {
        boolean eraAdministradorAtivo = usuario.getRole() == Role.ADMINISTRADOR && Boolean.TRUE.equals(usuario.getAtivo());
        boolean continuaAdministradorAtivo = novoRole == Role.ADMINISTRADOR && Boolean.TRUE.equals(novoAtivo);

        if (eraAdministradorAtivo && !continuaAdministradorAtivo
                && usuarioRepository.countByRoleAndAtivoTrue(Role.ADMINISTRADOR) <= 1) {
            throw new RegraDeNegocioException(
                    "Não é possível rebaixar nem desativar o último administrador ativo.");
        }
    }
}