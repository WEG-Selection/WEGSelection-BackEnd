package com.example.WEG_Selection.usuario.repository;

import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.WEG_Selection.usuario.model.enums.Role;

import java.util.List;
import java.util.Optional;

/**
 * Acesso a dados dos usuários. A unidade é carregada junto nas consultas usadas
 * pelos mappers, evitando N+1.
 *
 * <p>Atende RF02-A1, RF02-A2 e RF01-A6 (specs/000-login-perfis-e-permissoes).</p>
 */
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    /**
     * Busca um usuário pelo e-mail.
     *
     * @param email e-mail do usuário
     * @return usuário encontrado, se existir
     */
    Optional<Usuario> findByEmail(String email);

    /**
     * Busca a conta sem distinguir maiúsculas de minúsculas no e-mail informado.
     * @param email e-mail informado para a busca
     * @return usuário encontrado, se existir
     */
    Optional<Usuario> findByEmailIgnoreCase(String email);

    /**
     * Lista usuários com a unidade carregada.
     *
     * @param pageable paginação e ordenação
     * @return página de usuários com unidade carregada
     */
    @EntityGraph(attributePaths = "unidade")
    Page<Usuario> findAll(Pageable pageable);

    /**
     * Busca um usuário com a unidade carregada.
     *
     * @param id identificador do usuário
     * @return usuário com unidade carregada, se existir
     */
    @EntityGraph(attributePaths = "unidade")
    Optional<Usuario> findById(Long id);

    /**
     * Lista os usuários ativos de um perfil. Usado para definir os destinatários das
     * notificações por e-mail (ex.: todos os coordenadores ao cadastrar uma oportunidade).
     *
     * @param role perfil procurado
     * @return usuários ativos com o perfil informado
     */
    List<Usuario> findByRoleAndAtivoTrue(Role role);

    /**
     * Conta os usuários ativos de um perfil. Usado para proteger o último administrador
     * ativo (RF02-A7, specs/000-login-perfis-e-permissoes; NC-17).
     * ativo (RF02-A7, specs/000-login-perfis-e-permissoes).
     *
     * @param role perfil a contar
     * @return quantidade de usuários ativos com esse perfil
     */
    long countByRoleAndAtivoTrue(Role role);
}
