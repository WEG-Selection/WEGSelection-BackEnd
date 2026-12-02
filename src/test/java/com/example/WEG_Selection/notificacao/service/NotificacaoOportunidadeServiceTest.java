package com.example.WEG_Selection.notificacao.service;

import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.model.enums.TurnoOportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import jakarta.mail.MessagingException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * E-mail de nova oportunidade: um envio individual para cada coordenador ativo com
 * e-mail. Dados fictícios no domínio {@code .test}.
 */
@DisplayName("NotificacaoOportunidadeService · nova oportunidade")
class NotificacaoOportunidadeServiceTest {

    private OportunidadeRepository oportunidadeRepository;
    private UsuarioRepository usuarioRepository;
    private EmailService emailService;
    private NotificacaoOportunidadeService servico;

    @BeforeEach
    void prepararServico() {
        oportunidadeRepository = mock(OportunidadeRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        emailService = mock(EmailService.class);
        servico = new NotificacaoOportunidadeService(oportunidadeRepository, usuarioRepository, emailService);
        ReflectionTestUtils.setField(servico, "emailContato", "contato@ficticio.test");

        Oportunidade oportunidade = Oportunidade.builder()
                .id(1L)
                .titulo("Eletricista Fictício")
                .area("Manutenção")
                .quantidadeVagas(2)
                .localTrabalho("Fábrica Fictícia")
                .turno(TurnoOportunidade.PRIMEIRO_TURNO)
                .prazoIndicacao(LocalDate.of(2026, 12, 10))
                .criadoPor(Usuario.builder().nome("Autor Fictício").build())
                .build();
        when(oportunidadeRepository.findById(1L)).thenReturn(Optional.of(oportunidade));
    }

    @Test
    @DisplayName("CT-NOT-30 · envia um e-mail para cada coordenador ativo com e-mail")
    @SuppressWarnings("unchecked")
    void enviaParaCadaCoordenador() throws Exception {
        // Dado
        when(usuarioRepository.findByRoleAndAtivoTrue(Role.COORDENADOR)).thenReturn(List.of(
                Usuario.builder().id(1L).nome("Coord Um").email("um@ficticio.test").build(),
                Usuario.builder().id(2L).nome("Coord Dois").email("dois@ficticio.test").build(),
                Usuario.builder().id(3L).nome("Sem E-mail").email(" ").build()
        ));

        // Quando
        servico.notificarNovaOportunidade(1L);

        // Então
        ArgumentCaptor<Map<String, Object>> variaveis = ArgumentCaptor.forClass(Map.class);
        verify(emailService).enviarEmailHtml(eq(List.of("um@ficticio.test")), eq(List.of()),
                anyString(), eq("nova-oportunidade.html"), variaveis.capture());
        verify(emailService).enviarEmailHtml(eq(List.of("dois@ficticio.test")), eq(List.of()),
                anyString(), eq("nova-oportunidade.html"), anyMap());

        assertThat(variaveis.getValue())
                .containsEntry("nomeCoordenador", "Coord Um")
                .containsEntry("vaga", "Eletricista Fictício (Manutenção) - 2 vagas")
                .containsEntry("turno", "1° TURNO")
                .containsEntry("prazoIndicacao", "10/12/2026")
                .containsEntry("autorProcesso", "Autor Fictício");

        String html = new EmailTemplateService().renderizar("nova-oportunidade.html", variaveis.getValue());
        assertThat(html).contains("Coord Um").doesNotContain("{{");
    }

    @Test
    @DisplayName("CT-NOT-31 · falha no envio para um coordenador não impede os demais")
    void falhaEmUmCoordenador_continuaEnvio() throws Exception {
        // Dado
        when(usuarioRepository.findByRoleAndAtivoTrue(Role.COORDENADOR)).thenReturn(List.of(
                Usuario.builder().id(1L).nome("Coord Um").email("um@ficticio.test").build(),
                Usuario.builder().id(2L).nome("Coord Dois").email("dois@ficticio.test").build()
        ));
        doThrow(new MessagingException("falha simulada")).when(emailService)
                .enviarEmailHtml(eq(List.of("um@ficticio.test")), eq(List.of()), anyString(), anyString(), anyMap());

        // Quando
        servico.notificarNovaOportunidade(1L);

        // Então
        verify(emailService).enviarEmailHtml(eq(List.of("dois@ficticio.test")), eq(List.of()),
                anyString(), anyString(), anyMap());
    }
}
