package com.example.WEG_Selection.auth.service;

import com.example.WEG_Selection.auth.dto.ForgotPasswordRequest;
import com.example.WEG_Selection.auth.dto.ResetPasswordRequest;
import com.example.WEG_Selection.auth.event.CodigoRecuperacaoSenhaEvent;
import com.example.WEG_Selection.auth.model.RecuperacaoSenha;
import com.example.WEG_Selection.auth.repository.RecuperacaoSenhaRepository;
import com.example.WEG_Selection.compartilhado.exception.RequisicaoInvalidaException;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.OffsetDateTime;

/** Regras para emitir, validar e consumir códigos temporários de recuperação de senha. */
@Service
@RequiredArgsConstructor
public class RecuperacaoSenhaService {
    private static final int VALIDADE_MINUTOS = 15;
    private static final String ERRO_CODIGO = "Código inválido ou expirado.";
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final UsuarioRepository usuarioRepository;
    private final RecuperacaoSenhaRepository recuperacaoRepository;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * Cria novo código para usuário ativo e publica evento interno para integração de email;
     * sempre mantém a mesma resposta pública independentemente da existência da conta.
     * @param request e-mail informado no formulário
     */
    @Transactional
    public void solicitar(ForgotPasswordRequest request) {
        usuarioRepository.findByEmailIgnoreCase(request.email().trim())
                .filter(usuario -> Boolean.TRUE.equals(usuario.getAtivo()))
                .ifPresent(usuario -> emitirCodigo(usuario));
    }

    /**
     * Valida o código, troca o hash BCrypt da senha e marca o código como utilizado na mesma transação.
     * @param request e-mail, código temporário e nova senha
     */
    @Transactional
    public void redefinir(ResetPasswordRequest request) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(request.email().trim())
                .filter(conta -> Boolean.TRUE.equals(conta.getAtivo()))
                .orElseThrow(() -> new RequisicaoInvalidaException(ERRO_CODIGO));

        RecuperacaoSenha recuperacao = recuperacaoRepository.buscarParaConsumo(usuario.getId())
                .orElseThrow(() -> new RequisicaoInvalidaException(ERRO_CODIGO));
        OffsetDateTime agora = OffsetDateTime.now();
        if (recuperacao.getUtilizadoEm() != null
                || !recuperacao.getExpiraEm().isAfter(agora)
                || !passwordEncoder.matches(request.codigo(), recuperacao.getCodigoHash())) {
            throw new RequisicaoInvalidaException(ERRO_CODIGO);
        }

        usuario.setSenhaHash(passwordEncoder.encode(request.novaSenha()));
        recuperacao.setUtilizadoEm(agora);
        usuarioRepository.save(usuario);
        recuperacaoRepository.save(recuperacao);
    }

    private void emitirCodigo(Usuario usuario) {
        String codigo = String.format("%06d", ALEATORIO.nextInt(1_000_000));
        RecuperacaoSenha recuperacao = recuperacaoRepository.buscarParaConsumo(usuario.getId())
                .orElseGet(RecuperacaoSenha::new);
        recuperacao.setUsuario(usuario);
        recuperacao.setCodigoHash(passwordEncoder.encode(codigo));
        recuperacao.setExpiraEm(OffsetDateTime.now().plusMinutes(VALIDADE_MINUTOS));
        recuperacao.setUtilizadoEm(null);
        recuperacaoRepository.save(recuperacao);
        eventPublisher.publishEvent(new CodigoRecuperacaoSenhaEvent(usuario.getEmail(), codigo));
    }
}
