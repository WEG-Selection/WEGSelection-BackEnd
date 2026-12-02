package com.example.WEG_Selection.auth.service;

import com.example.WEG_Selection.auth.dto.ForgotPasswordRequest;
import com.example.WEG_Selection.auth.dto.ResetPasswordRequest;
import com.example.WEG_Selection.auth.event.CodigoRecuperacaoSenhaEvent;
import com.example.WEG_Selection.auth.model.RecuperacaoSenha;
import com.example.WEG_Selection.auth.repository.RecuperacaoSenhaRepository;
import com.example.WEG_Selection.compartilhado.exception.RequisicaoInvalidaException;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Testes das regras de recuperação de senha (spec 000, RF03-A1 a RF03-A5). */
class RecuperacaoSenhaServiceTest {
    private final UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
    private final RecuperacaoSenhaRepository recuperacaoRepository = mock(RecuperacaoSenhaRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
    private final RecuperacaoSenhaService service = new RecuperacaoSenhaService(
            usuarioRepository, recuperacaoRepository, passwordEncoder, eventPublisher);

    private Usuario usuario;

    @BeforeEach
    void preparar() {
        usuario = new Usuario();
        usuario.setId(7L);
        usuario.setEmail("pessoa@exemplo.test");
        usuario.setAtivo(true);
    }

    @Test
    void rf03_a1_email_inexistente_nao_revela_conta_nem_publica_evento() {
        when(usuarioRepository.findByEmailIgnoreCase("inexistente@exemplo.test")).thenReturn(Optional.empty());
        service.solicitar(new ForgotPasswordRequest("inexistente@exemplo.test"));
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void rf03_a2_conta_ativa_persiste_hash_e_publica_evento_de_entrega() {
        when(usuarioRepository.findByEmailIgnoreCase(usuario.getEmail())).thenReturn(Optional.of(usuario));
        when(passwordEncoder.encode(any())).thenReturn("hash-codigo");
        when(recuperacaoRepository.buscarParaConsumo(7L)).thenReturn(Optional.empty());

        service.solicitar(new ForgotPasswordRequest(usuario.getEmail()));

        verify(recuperacaoRepository).save(argThat(c -> c.getCodigoHash().equals("hash-codigo")
                && c.getExpiraEm().isAfter(OffsetDateTime.now().plusMinutes(14))));
        ArgumentCaptor<Object> evento = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher).publishEvent(evento.capture());
        assertTrue(evento.getValue() instanceof CodigoRecuperacaoSenhaEvent);
    }

    @Test
    void rf03_a4_codigo_expirado_nao_altera_senha() {
        when(usuarioRepository.findByEmailIgnoreCase(usuario.getEmail())).thenReturn(Optional.of(usuario));
        RecuperacaoSenha recuperacao = new RecuperacaoSenha();
        recuperacao.setCodigoHash("hash-codigo");
        recuperacao.setExpiraEm(OffsetDateTime.now().minusSeconds(1));
        when(recuperacaoRepository.buscarParaConsumo(7L)).thenReturn(Optional.of(recuperacao));

        assertThrows(RequisicaoInvalidaException.class,
                () -> service.redefinir(new ResetPasswordRequest(usuario.getEmail(), "123456", "NovaSenha123!")));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void rf03_a5_codigo_valido_atualiza_hash_e_consume_codigo() {
        when(usuarioRepository.findByEmailIgnoreCase(usuario.getEmail())).thenReturn(Optional.of(usuario));
        RecuperacaoSenha recuperacao = new RecuperacaoSenha();
        recuperacao.setCodigoHash("hash-codigo");
        recuperacao.setExpiraEm(OffsetDateTime.now().plusMinutes(15));
        when(recuperacaoRepository.buscarParaConsumo(7L)).thenReturn(Optional.of(recuperacao));
        when(passwordEncoder.matches("123456", "hash-codigo")).thenReturn(true);
        when(passwordEncoder.encode("NovaSenha123!")).thenReturn("hash-nova-senha");

        service.redefinir(new ResetPasswordRequest(usuario.getEmail(), "123456", "NovaSenha123!"));

        assertTrue(usuario.getSenhaHash().equals("hash-nova-senha"));
        assertTrue(recuperacao.getUtilizadoEm() != null);
        verify(usuarioRepository).save(usuario);
        verify(recuperacaoRepository).save(recuperacao);
    }
}
