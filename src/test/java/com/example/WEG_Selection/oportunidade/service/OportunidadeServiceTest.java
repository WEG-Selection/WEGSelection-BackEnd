package com.example.WEG_Selection.oportunidade.service;

import com.example.WEG_Selection.notificacao.service.NotificacaoService;
import com.example.WEG_Selection.aprendiz.mapper.AprendizMapper;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.conversa.repository.CompetenciaTagRepository;
import com.example.WEG_Selection.disciplina.repository.DisciplinaRepository;
import com.example.WEG_Selection.oportunidade.dto.OportunidadeRequestDTO;
import com.example.WEG_Selection.oportunidade.dto.OportunidadeResponseDTO;
import com.example.WEG_Selection.oportunidade.mapper.OportunidadeMapper;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.model.OportunidadeRequisito;
import com.example.WEG_Selection.oportunidade.model.enums.StatusOportunidade;
import com.example.WEG_Selection.oportunidade.model.enums.TurnoOportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Regras de {@link OportunidadeService}: cadastro com status inicial e autor autenticado,
 * consulta e atualização (spec 003).
 */
@DisplayName("OportunidadeService · regras de negócio")
class OportunidadeServiceTest {

    private OportunidadeRepository oportunidadeRepository;
    private OportunidadeMapper oportunidadeMapper;
    private OportunidadeService oportunidadeService;
    private OportunidadeResponseDTO resposta;

    @BeforeEach
    void prepararServico() {
        oportunidadeRepository = mock(OportunidadeRepository.class);
        oportunidadeMapper = mock(OportunidadeMapper.class);
        oportunidadeService = new OportunidadeService(
                oportunidadeRepository,
                mock(UsuarioRepository.class),
                mock(DisciplinaRepository.class),
                mock(AprendizRepository.class),
                oportunidadeMapper,
                mock(AprendizMapper.class),
                mock(CompetenciaTagRepository.class),
                mock(NotificacaoService.class));

        resposta = OportunidadeResponseDTO.builder().id(1L).titulo("Vaga Fictícia").build();
        when(oportunidadeMapper.toResponse(any(Oportunidade.class))).thenReturn(resposta);
        when(oportunidadeRepository.save(any(Oportunidade.class))).thenAnswer(chamada -> chamada.getArgument(0));
    }

    @AfterEach
    void limparAutenticacao() {
        SecurityContextHolder.clearContext();
    }

    private static OportunidadeRequestDTO request(StatusOportunidade status) {
        return new OportunidadeRequestDTO(
                "Vaga Fictícia", "Descrição fictícia", 2, "Manutenção", "Parque Fabril Fictício",
                TurnoOportunidade.PRIMEIRO_TURNO, LocalDate.of(2026, 11, 10), LocalDate.of(2026, 12, 10),
                null, status, null, null, "  Gestor Fictício  ", "gestor@ficticio.test");
    }

    private static Usuario autenticarAutor() {
        Usuario autor = new Usuario();
        autor.setId(3L);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(autor, null, List.of()));
        return autor;
    }

    @Test
    @DisplayName("CT-SVC-03 · cadastro grava os dados, o autor autenticado e o status ABERTA")
    void deveGravarOportunidadeAbertaComAutorAutenticado() {
        // Dado
        Usuario autor = autenticarAutor();

        // Quando
        oportunidadeService.create(request(StatusOportunidade.FINALIZADA));

        // Então
        ArgumentCaptor<Oportunidade> salva = ArgumentCaptor.forClass(Oportunidade.class);
        verify(oportunidadeRepository).save(salva.capture());
        assertThat(salva.getValue().getTitulo()).isEqualTo("Vaga Fictícia");
        assertThat(salva.getValue().getQuantidadeVagas()).isEqualTo(2);
        assertThat(salva.getValue().getCriadoPor()).isSameAs(autor);
        assertThat(salva.getValue().getStatusOportunidade()).isEqualTo(StatusOportunidade.ABERTA);
    }

    @Test
    @DisplayName("CT-SVC-04 · cadastro grava o responsável da vaga (gestor da fábrica) sem espaços extras")
    void deveGravarResponsavelDaVaga() {
        // Dado
        autenticarAutor();

        // Quando
        oportunidadeService.create(request(StatusOportunidade.ABERTA));

        // Então
        ArgumentCaptor<Oportunidade> salva = ArgumentCaptor.forClass(Oportunidade.class);
        verify(oportunidadeRepository).save(salva.capture());
        assertThat(salva.getValue().getResponsavelNome()).isEqualTo("Gestor Fictício");
        assertThat(salva.getValue().getResponsavelEmail()).isEqualTo("gestor@ficticio.test");
    }

    @Test
    @DisplayName("CT-SVC-03 · cadastro sem usuário autenticado não grava nada")
    void naoDeveGravarQuandoNaoHouverUsuarioAutenticado() {
        OportunidadeRequestDTO semAutor = request(StatusOportunidade.ABERTA);

        assertThatThrownBy(() -> oportunidadeService.create(semAutor))
                .isInstanceOf(IllegalStateException.class);
        verify(oportunidadeRepository, never()).save(any(Oportunidade.class));
    }

    @Test
    @DisplayName("CT-SVC-03 · consulta de oportunidade existente devolve a oportunidade")
    void deveRetornarOportunidadeQuandoExistir() {
        when(oportunidadeRepository.findById(1L)).thenReturn(Optional.of(new Oportunidade()));

        assertThat(oportunidadeService.findById(1L)).isEqualTo(resposta);
    }

    @Test
    @DisplayName("CT-SVC-03 · consulta de oportunidade inexistente gera RecursoNaoEncontradoException")
    void deveLancarExcecaoQuandoOportunidadeNaoExistir() {
        when(oportunidadeRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> oportunidadeService.findById(999L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    @DisplayName("CT-SVC-03 · atualização troca os dados e limpa os requisitos anteriores")
    void deveAtualizarDadosELimparRequisitos() {
        // Dado
        Oportunidade existente = new Oportunidade();
        existente.setTitulo("Título Antigo");
        existente.setRequisitos(new ArrayList<>(List.of(new OportunidadeRequisito())));
        when(oportunidadeRepository.findById(1L)).thenReturn(Optional.of(existente));

        // Quando
        oportunidadeService.update(1L, request(StatusOportunidade.ABERTA));

        // Então
        assertThat(existente.getTitulo()).isEqualTo("Vaga Fictícia");
        assertThat(existente.getRequisitos()).isEmpty();
        verify(oportunidadeRepository).save(existente);
    }

    @Test
    @DisplayName("CT-SVC-03 · atualização de oportunidade inexistente não grava nada")
    void naoDeveGravarQuandoAtualizarOportunidadeInexistente() {
        when(oportunidadeRepository.findById(999L)).thenReturn(Optional.empty());
        OportunidadeRequestDTO dados = request(StatusOportunidade.ABERTA);

        assertThatThrownBy(() -> oportunidadeService.update(999L, dados))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        verify(oportunidadeRepository, never()).save(any(Oportunidade.class));
    }
}
