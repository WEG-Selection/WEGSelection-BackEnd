package com.example.WEG_Selection.interesse.service;

import com.example.WEG_Selection.interesse.dto.InteresseRequestDTO;
import com.example.WEG_Selection.interesse.dto.InteresseResponseDTO;
import com.example.WEG_Selection.interesse.mapper.InteresseMapper;
import com.example.WEG_Selection.interesse.model.Interesse;
import com.example.WEG_Selection.interesse.repository.InteresseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Regras de {@link InteresseService}: cadastro ativo, consulta, atualização, exclusão
 * lógica e validação do identificador (RF05).
 */
@DisplayName("InteresseService · regras de negócio")
class InteresseServiceTest {

    private InteresseRepository repository;
    private InteresseMapper mapper;
    private InteresseService interesseService;
    private Interesse interesse;
    private InteresseResponseDTO resposta;

    @BeforeEach
    void prepararServico() {
        repository = mock(InteresseRepository.class);
        mapper = mock(InteresseMapper.class);
        interesseService = new InteresseService(repository, mapper);

        interesse = Interesse.builder().id(1L).nome("Área Fictícia").ativo(true).build();
        resposta = InteresseResponseDTO.builder().id(1L).nome("Área Fictícia").ativo(true).build();
        when(mapper.toResponseDTO(any(Interesse.class))).thenReturn(resposta);
        when(repository.save(any(Interesse.class))).thenAnswer(chamada -> chamada.getArgument(0));
    }

    private static void assertStatus(Throwable erro, HttpStatus esperado) {
        assertThat(erro).isInstanceOf(ResponseStatusException.class);
        assertThat(((ResponseStatusException) erro).getStatusCode()).isEqualTo(esperado);
    }

    @Test
    @DisplayName("CT-SVC-05 · cadastro grava a área como ativa")
    void deveGravarAreaAtivaQuandoCadastrar() {
        // Dado
        InteresseRequestDTO request = new InteresseRequestDTO();
        request.setNome("Área Fictícia");
        Interesse nova = Interesse.builder().nome("Área Fictícia").ativo(false).build();
        when(mapper.toEntity(request)).thenReturn(nova);

        // Quando
        interesseService.criar(request);

        // Então
        assertThat(nova.isAtivo()).isTrue();
        verify(repository).save(nova);
    }

    @Test
    @DisplayName("CT-SVC-05 · listagem devolve somente as áreas ativas")
    void deveListarSomenteAreasAtivas() {
        when(repository.findByAtivoTrue()).thenReturn(List.of(interesse));

        assertThat(interesseService.listar()).containsExactly(resposta);
    }

    @ParameterizedTest(name = "CT-SVC-05 · id inválido {0} → 400")
    @NullSource
    @ValueSource(longs = {0L, -1L})
    void deveRetornar400QuandoIdForInvalido(Long idInvalido) {
        Throwable erro = catchThrowable(
                () -> interesseService.buscarPorId(idInvalido));

        assertStatus(erro, HttpStatus.BAD_REQUEST);
    }

    @Test
    @DisplayName("CT-SVC-05 · área inexistente → 404")
    void deveRetornar404QuandoAreaNaoExistir() {
        when(repository.findById(999L)).thenReturn(Optional.empty());

        Throwable erro = catchThrowable(
                () -> interesseService.buscarPorId(999L));

        assertStatus(erro, HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("CT-SVC-05 · área inativa é tratada como não encontrada → 404")
    void deveRetornar404QuandoAreaEstiverInativa() {
        interesse.setAtivo(false);
        when(repository.findById(1L)).thenReturn(Optional.of(interesse));

        Throwable erro = catchThrowable(
                () -> interesseService.buscarPorId(1L));

        assertStatus(erro, HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("CT-SVC-05 · atualização aplica os dados na área ativa")
    void deveAtualizarAreaQuandoEstiverAtiva() {
        InteresseRequestDTO request = new InteresseRequestDTO();
        request.setNome("Área Atualizada");
        when(repository.findById(1L)).thenReturn(Optional.of(interesse));

        assertThat(interesseService.atualizar(1L, request)).isEqualTo(resposta);

        verify(mapper).updateEntity(interesse, request);
        verify(repository).save(interesse);
    }

    @Test
    @DisplayName("CT-SVC-05 · exclusão é lógica: a área fica inativa e não é apagada")
    void deveInativarAreaQuandoExcluir() {
        when(repository.findById(1L)).thenReturn(Optional.of(interesse));

        interesseService.excluir(1L);

        assertThat(interesse.isAtivo()).isFalse();
        verify(repository).save(interesse);
        verify(repository, never()).delete(any(Interesse.class));
    }

    @Test
    @DisplayName("CT-SVC-05 · exclusão de área inexistente não grava nada")
    void naoDeveGravarQuandoExcluirAreaInexistente() {
        when(repository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> interesseService.excluir(999L))
                .isInstanceOf(ResponseStatusException.class);
        verify(repository, never()).save(any(Interesse.class));
    }
}
