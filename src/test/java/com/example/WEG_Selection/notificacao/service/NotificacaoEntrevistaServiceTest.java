package com.example.WEG_Selection.notificacao.service;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.entrevista.model.Entrevista;
import com.example.WEG_Selection.entrevista.model.enums.StatusEntrevista;
import com.example.WEG_Selection.entrevista.repository.EntrevistaRepository;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.notificacao.config.NotificacaoProperties;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.usuario.model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * E-mail de entrevista agendada: aprendiz como destinatário e coordenador da turma e
 * recepção do CentroWEG em cópia. Dados fictícios no domínio {@code .test}.
 */
@DisplayName("NotificacaoEntrevistaService · entrevista agendada")
class NotificacaoEntrevistaServiceTest {

    private static final String EMAIL_APRENDIZ = "aprendiz@ficticio.test";
    private static final String EMAIL_COORDENADOR = "coordenador@ficticio.test";
    private static final String EMAIL_RECEPCAO_1 = "recepcao1@ficticio.test";
    private static final String EMAIL_RECEPCAO_2 = "recepcao2@ficticio.test";

    private EntrevistaRepository entrevistaRepository;
    private OportunidadeRepository oportunidadeRepository;
    private EmailService emailService;
    private NotificacaoEntrevistaService servico;

    @BeforeEach
    void prepararServico() {
        entrevistaRepository = mock(EntrevistaRepository.class);
        oportunidadeRepository = mock(OportunidadeRepository.class);
        emailService = mock(EmailService.class);
        NotificacaoProperties propriedades = new NotificacaoProperties(List.of(
                new NotificacaoProperties.Contato("Recepção 1", EMAIL_RECEPCAO_1),
                new NotificacaoProperties.Contato("Recepção 2", EMAIL_RECEPCAO_2)
        ));

        servico = new NotificacaoEntrevistaService(
                entrevistaRepository, oportunidadeRepository, emailService, propriedades);
        ReflectionTestUtils.setField(servico, "emailContato", "contato@ficticio.test");
    }

    private Entrevista entrevista(Usuario coordenadorTurma, Usuario coordenadorIndicacao, String emailAprendiz) {
        Turma turma = Turma.builder().id(1L).coordenador(coordenadorTurma).build();
        Aprendiz aprendiz = Aprendiz.builder().id(2L).nomeCompleto("Aprendiz Fictício")
                .email(emailAprendiz).turma(turma).build();
        Indicacao indicacao = Indicacao.builder().id(3L).oportunidadeId(4L)
                .aprendiz(aprendiz).coordenador(coordenadorIndicacao).build();
        return Entrevista.builder().id(5L).indicacao(indicacao)
                .agendadoPor(Usuario.builder().nome("Autor Fictício").build())
                .dataHora(OffsetDateTime.of(2026, 12, 1, 14, 30, 0, 0, ZoneOffset.ofHours(-3)))
                .localEntrevista("Sala 10 - CentroWEG")
                .status(StatusEntrevista.AGENDADA)
                .build();
    }

    @Test
    @DisplayName("CT-NOT-10 · envia ao aprendiz com coordenador da turma e recepção em cópia")
    @SuppressWarnings("unchecked")
    void enviaComCoordenadorERecepcaoEmCopia() throws Exception {
        // Dado
        Usuario coordenador = Usuario.builder().id(9L).email(EMAIL_COORDENADOR).build();
        when(entrevistaRepository.findById(5L)).thenReturn(Optional.of(entrevista(coordenador, null, EMAIL_APRENDIZ)));
        when(oportunidadeRepository.findById(4L))
                .thenReturn(Optional.of(Oportunidade.builder().titulo("Técnico Fictício").build()));

        // Quando
        servico.notificarEntrevistaAgendada(5L);

        // Então
        ArgumentCaptor<List<String>> copias = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<Map<String, Object>> variaveis = ArgumentCaptor.forClass(Map.class);
        verify(emailService).enviarEmailHtml(eq(List.of(EMAIL_APRENDIZ)), copias.capture(),
                anyString(), eq("entrevista-agendada.html"), variaveis.capture());

        assertThat(copias.getValue()).containsExactly(EMAIL_COORDENADOR, EMAIL_RECEPCAO_1, EMAIL_RECEPCAO_2);
        assertThat(variaveis.getValue())
                .containsEntry("vaga", "Técnico Fictício")
                .containsEntry("dataEntrevista", "01/12/2026 às 14h30")
                .containsEntry("localEntrevista", "Sala 10 - CentroWEG")
                .containsEntry("entrevistador", "Autor Fictício");

        // O template precisa ter todas as variáveis preenchidas
        new EmailTemplateService().renderizar("entrevista-agendada.html", variaveis.getValue());
    }

    @Test
    @DisplayName("CT-NOT-13 · mostra o gestor da vaga e o entrevistador informado no agendamento")
    @SuppressWarnings("unchecked")
    void mostraGestorDaVagaEEntrevistador() throws Exception {
        // Dado
        Entrevista entrevista = entrevista(null, null, EMAIL_APRENDIZ);
        entrevista.setGestor("Entrevistador Fictício");
        when(entrevistaRepository.findById(5L)).thenReturn(Optional.of(entrevista));
        when(oportunidadeRepository.findById(4L)).thenReturn(Optional.of(Oportunidade.builder()
                .titulo("Técnico Fictício").responsavelNome("Gestor da Vaga Fictício").build()));

        // Quando
        servico.notificarEntrevistaAgendada(5L);

        // Então
        ArgumentCaptor<Map<String, Object>> variaveis = ArgumentCaptor.forClass(Map.class);
        verify(emailService).enviarEmailHtml(anyList(), anyList(), anyString(),
                eq("entrevista-agendada.html"), variaveis.capture());
        assertThat(variaveis.getValue())
                .containsEntry("gestorVaga", "Gestor da Vaga Fictício")
                .containsEntry("entrevistador", "Entrevistador Fictício");

        String html = new EmailTemplateService().renderizar("entrevista-agendada.html", variaveis.getValue());
        assertThat(html).contains("Gestor da Vaga Fictício").doesNotContain("{{");
    }

    @Test
    @DisplayName("CT-NOT-11 · sem coordenador na turma, copia o coordenador da indicação")
    @SuppressWarnings("unchecked")
    void semCoordenadorNaTurma_usaCoordenadorDaIndicacao() throws Exception {
        // Dado
        Usuario coordenadorIndicacao = Usuario.builder().id(8L).email(EMAIL_COORDENADOR).build();
        when(entrevistaRepository.findById(5L))
                .thenReturn(Optional.of(entrevista(null, coordenadorIndicacao, EMAIL_APRENDIZ)));

        // Quando
        servico.notificarEntrevistaAgendada(5L);

        // Então
        ArgumentCaptor<List<String>> copias = ArgumentCaptor.forClass(List.class);
        verify(emailService).enviarEmailHtml(anyList(), copias.capture(), anyString(), anyString(), anyMap());
        assertThat(copias.getValue()).startsWith(EMAIL_COORDENADOR);
    }

    @Test
    @DisplayName("CT-NOT-12 · aprendiz sem e-mail não gera envio")
    void aprendizSemEmail_naoEnvia() throws Exception {
        // Dado
        when(entrevistaRepository.findById(5L)).thenReturn(Optional.of(entrevista(null, null, " ")));

        // Quando
        servico.notificarEntrevistaAgendada(5L);

        // Então
        verify(emailService, never()).enviarEmailHtml(anyList(), anyList(), anyString(), anyString(), any());
    }
}
