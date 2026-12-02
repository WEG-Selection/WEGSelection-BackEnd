package com.example.WEG_Selection.auth.service;

import com.example.WEG_Selection.acesso.model.enums.Permissao;
import com.example.WEG_Selection.acesso.service.MatrizPermissoes;
import com.example.WEG_Selection.auth.dto.LoginRequest;
import com.example.WEG_Selection.auth.dto.LoginResponse;
import com.example.WEG_Selection.auth.dto.UsuarioLogadoResponse;
import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.compartilhado.exception.CredenciaisInvalidasException;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Regra de negócio do login (RF01). Localiza o usuário pelo e-mail, confere a senha contra o
 * hash BCrypt armazenado, exige usuário ativo e, em caso de sucesso, emite o token e monta a
 * resposta com perfil e permissões do perfil atual.
 *
 * <p>E-mail inexistente, senha incorreta ou usuário inativo falham sempre com a
 * <strong>mesma</strong> {@link CredenciaisInvalidasException}, sem revelar o motivo e sem
 * registrar a senha (RF01-A2 e RF01-A5).</p>
 *
 * <p>Atende RF01-A1, RF01-A2, RF01-A3, RF01-A5 e RF01-A6 (specs/000-login-perfis-e-permissoes).</p>
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final MatrizPermissoes matrizPermissoes;
    private final EscopoService escopoService;
    private final LimiteTentativasLogin limiteTentativasLogin;

    /**
     * Hash usado quando o e-mail não existe, só para gastar o mesmo tempo do BCrypt (N-12).
     * Gerado uma vez, na primeira tentativa com e-mail desconhecido.
     */
    private volatile String hashParaEmailInexistente;

    /** Conta a falha no limite de tentativas e devolve a exceção genérica de login (RF01-A2). */
    private CredenciaisInvalidasException falhaDeLogin(String email) {
        limiteTentativasLogin.registrarFalha(email);
        return new CredenciaisInvalidasException();
    }

    private String hashParaEmailInexistente() {
        String hash = hashParaEmailInexistente;
        if (hash == null) {
            hash = passwordEncoder.encode("email-inexistente-" + java.util.UUID.randomUUID());
            hashParaEmailInexistente = hash;
        }
        return hash;
    }

    /**
     * Autentica as credenciais e devolve o token com perfil e permissões.
     *
     * @param request credenciais informadas no login
     * @return {@link LoginResponse} com token, tipo, expiração e dados do usuário autenticado
     * @throws CredenciaisInvalidasException se o e-mail não existir, a senha não conferir ou o usuário estiver inativo
     * @throws com.example.WEG_Selection.compartilhado.exception.MuitasTentativasException se o e-mail
     *         passou do limite de tentativas (429, NC-19)
     */
    @Transactional(readOnly = true)
    public LoginResponse autenticar(LoginRequest request) {
        // NC-19: e-mail com tentativas demais é barrado antes de conferir a senha.
        limiteTentativasLogin.exigirLiberado(request.email());

        Usuario usuario = usuarioRepository.findByEmail(request.email()).orElse(null);

        if (usuario == null) {
            // N-12: sem esta comparação, e-mail inexistente respondia na hora e e-mail
            // existente levava o tempo do BCrypt, o que revelava quais e-mails têm conta.
            passwordEncoder.matches(request.senha(), hashParaEmailInexistente());
            throw falhaDeLogin(request.email());
        }

        if (!passwordEncoder.matches(request.senha(), usuario.getSenhaHash())) {
            throw falhaDeLogin(request.email());
        }

        if (!Boolean.TRUE.equals(usuario.getAtivo())) {
            throw falhaDeLogin(request.email());
        }

        limiteTentativasLogin.registrarSucesso(request.email());

        List<String> permissoes = matrizPermissoes.permissoesDe(usuario.getRole()).stream()
                .map(Permissao::name)
                .sorted()
                .toList();

        LoginResponse.UsuarioAutenticado autenticado = LoginResponse.UsuarioAutenticado.builder()
                .id(usuario.getId())
                .nome(usuario.getNome())
                .perfil(usuario.getRole())
                .permissoes(permissoes)
                .build();

        return LoginResponse.builder()
                .token(jwtService.gerarToken(usuario.getId()))
                .tipo("Bearer")
                .expiraEm(jwtService.expiracaoEm())
                .usuario(autenticado)
                .build();
    }

    /**
     * Monta os dados do usuário logado para o {@code GET /auth/me}, relendo o usuário e as
     * permissões do seu perfil <strong>atual</strong> no banco a cada chamada — por isso a troca
     * de perfil vale imediatamente, sem depender do conteúdo do token (RF01-A6).
     *
     * <p>O escopo devolvido (unidade e turmas) é montado pelo {@link EscopoService}, o mesmo
     * componente que restringe a leitura de dados no restante da API — a regra de escopo fica
     * em um único lugar (constituição, regra 2).</p>
     *
     * @param usuarioId id do usuário autenticado, extraído do token pelo filtro
     * @return {@link UsuarioLogadoResponse} com id, nome, perfil, permissões e escopo
     * @throws CredenciaisInvalidasException se o usuário não existir ou estiver inativo
     */
    @Transactional(readOnly = true)
    public UsuarioLogadoResponse usuarioLogado(Long usuarioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .filter(u -> Boolean.TRUE.equals(u.getAtivo()))
                .orElseThrow(CredenciaisInvalidasException::new);

        List<String> permissoes = matrizPermissoes.permissoesDe(usuario.getRole()).stream()
                .map(Permissao::name)
                .sorted()
                .toList();

        List<Long> turmaIds = escopoService.turmaIdsNoEscopo(usuario);

        Long unidadeId = usuario.getUnidade() != null ? usuario.getUnidade().getId() : null;

        return UsuarioLogadoResponse.builder()
                .id(usuario.getId())
                .nome(usuario.getNome())
                .perfil(usuario.getRole())
                .permissoes(permissoes)
                .escopo(new UsuarioLogadoResponse.Escopo(unidadeId, turmaIds))
                .fotoUrl(usuario.getFotoUrl())
                .build();
    }

}