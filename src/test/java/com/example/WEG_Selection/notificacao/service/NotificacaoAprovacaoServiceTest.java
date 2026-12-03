package com.example.WEG_Selection.notificacao.service;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.usuario.model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * E-mails de resultado da entrevista: aprovação (com cópia para o coordenador) e
 * reprovação (somente para o aprendiz). Dados fictícios no domínio {@code .test}.
 */
@DisplayName("NotificacaoAprovacaoService · aprovação e reprovação")
class NotificacaoAprovacaoServiceTest {

    private static final String EMAIL_APRENDIZ = "aprendiz@ficticio.test";
    private static final String EMAIL_COORDENADOR = "coordenador@ficticio.test";

    private IndicacaoRepository indicacaoRepository;
    private OportunidadeRepository oportunidadeRepository;
    private EmailService emailService;
    private NotificacaoAprovacaoService servico;

    @BeforeEach
    void prepararServico() {
        indicacaoRepository = mock(IndicacaoRepository.class);
        oportunidadeRepository = mock(OportunidadeRepository.class);
        emailService = mock(EmailService.class);
        servico = new NotificacaoAprovacaoService(indicacaoRepository, oportunidadeRepository, emailService);
        ReflectionTestUtils.setField(servico, "emailContato", "contato@ficticio.test");

        Turma turma = Turma.builder().id(1L)
                .coordenador(Usuario.builder().email(EMAIL_COORDENADOR).build()).build();
        Aprendiz aprendiz = Aprendiz.builder().id(2L).nomeCompleto("Aprendiz Fictício")
                .email(EMAIL_APRENDIZ).turma(turma).build();
        Indicacao indicacao = Indicacao.builder().id(3L).oportunidadeId(4L).aprendiz(aprendiz).build();

        when(indicacaoRepository.findById(3L)).thenReturn(Optional.of(indicacao));
        when(oportunidadeRepository.findById(4L))
                .thenReturn(Optional.of(Oportunidade.builder().titulo("Técnico Fictício").build()));
    }

    @Test
    @DisplayName("CT-NOT-20 · reprovação envia o template de reprovação só para o aprendiz")
    @SuppressWarnings("unchecked")
    void reprovacao_enviaSomenteParaAprendiz() throws Exception {
        // Quando
        servico.notificarAprendizReprovado(3L);

        // Então
        ArgumentCaptor<Map<String, Object>> variaveis = ArgumentCaptor.forClass(Map.class);
        verify(emailService).enviarEmailHtml(eq(List.of(EMAIL_APRENDIZ)), eq(List.of()),
                anyString(), eq("aprendiz-reprovado.html"), variaveis.capture());
        assertThat(variaveis.getValue())
                .containsEntry("nomeAprendiz", "Aprendiz Fictício")
                .containsEntry("vaga", "Técnico Fictício");

        String html = new EmailTemplateService().renderizar("aprendiz-reprovado.html", variaveis.getValue());
        assertThat(html).contains("Técnico Fictício").doesNotContain("{{");
    }

    @Test
    @DisplayName("CT-NOT-21 · aprovação envia ao aprendiz com o coordenador em cópia")
    @SuppressWarnings("unchecked")
    void aprovacao_enviaComCoordenadorEmCopia() throws Exception {
        // Quando
        servico.notificarAprendizAprovado(3L);

        // Então
        ArgumentCaptor<Map<String, Object>> variaveis = ArgumentCaptor.forClass(Map.class);
        verify(emailService).enviarEmailHtml(eq(List.of(EMAIL_APRENDIZ)), eq(List.of(EMAIL_COORDENADOR)),
                anyString(), eq("aprendiz-aprovado.html"), variaveis.capture());
        // O e-mail informa para qual vaga o aprendiz foi selecionado.
        assertThat(variaveis.getValue()).containsEntry("vaga", "Técnico Fictício");

        String html = new EmailTemplateService().renderizar("aprendiz-aprovado.html", variaveis.getValue());
        assertThat(html).contains("Técnico Fictício").doesNotContain("{{");
    }
}
