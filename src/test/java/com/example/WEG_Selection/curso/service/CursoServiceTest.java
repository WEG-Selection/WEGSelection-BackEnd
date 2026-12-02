package com.example.WEG_Selection.curso.service;

import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.curso.dto.CursoRequestDTO;
import com.example.WEG_Selection.curso.dto.CursoResponseDTO;
import com.example.WEG_Selection.curso.mapper.CursoMapper;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.curso.repository.CursoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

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
 * Regras de {@link CursoService}: consulta, cadastro e atualização de cursos.
 */
@DisplayName("CursoService · regras de negócio")
class CursoServiceTest {

    private CursoRepository cursoRepository;
    private CursoMapper cursoMapper;
    private CursoService cursoService;
    private Curso curso;
    private CursoResponseDTO resposta;

    @BeforeEach
    void prepararServico() {
        cursoRepository = mock(CursoRepository.class);
        cursoMapper = mock(CursoMapper.class);
        cursoService = new CursoService(cursoRepository, cursoMapper);

        curso = Curso.builder().id(1L).nome("Curso Fictício").cargaHorariaHoras(1600).ativo(true).build();
        resposta = CursoResponseDTO.builder().id(1L).nome("Curso Fictício").build();
        when(cursoMapper.toResponse(any(Curso.class))).thenReturn(resposta);
        when(cursoRepository.save(any(Curso.class))).thenAnswer(chamada -> chamada.getArgument(0));
    }

    @Test
    @DisplayName("CT-SVC-01 · listagem devolve a página convertida")
    void deveRetornarPaginaQuandoListarCursos() {
        Pageable pagina = PageRequest.of(0, 20);
        when(cursoRepository.findAll(pagina)).thenReturn(new PageImpl<>(List.of(curso), pagina, 1));

        Page<CursoResponseDTO> resultado = cursoService.findAll(pagina);

        assertThat(resultado.getContent()).containsExactly(resposta);
    }

    @Test
    @DisplayName("CT-SVC-01 · consulta de curso existente devolve o curso")
    void deveRetornarCursoQuandoExistir() {
        when(cursoRepository.findById(1L)).thenReturn(Optional.of(curso));

        assertThat(cursoService.findById(1L)).isEqualTo(resposta);
    }

    @Test
    @DisplayName("CT-SVC-01 · consulta de curso inexistente gera RecursoNaoEncontradoException")
    void deveLancarExcecaoQuandoCursoNaoExistir() {
        when(cursoRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cursoService.findById(999L))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessageContaining("999");
    }

    @Test
    @DisplayName("CT-SVC-01 · cadastro grava o curso convertido do request")
    void deveGravarCursoQuandoCadastrar() {
        CursoRequestDTO request = new CursoRequestDTO("Curso Fictício", 1600, true);
        when(cursoMapper.toEntity(request)).thenReturn(curso);

        assertThat(cursoService.create(request)).isEqualTo(resposta);
        verify(cursoRepository).save(curso);
    }

    @Test
    @DisplayName("CT-SVC-01 · atualização altera nome, carga horária e situação")
    void deveAtualizarCamposQuandoCursoExistir() {
        when(cursoRepository.findById(1L)).thenReturn(Optional.of(curso));

        cursoService.update(1L, new CursoRequestDTO("Curso Atualizado", 800, false));

        assertThat(curso.getNome()).isEqualTo("Curso Atualizado");
        assertThat(curso.getCargaHorariaHoras()).isEqualTo(800);
        assertThat(curso.getAtivo()).isFalse();
    }

    @Test
    @DisplayName("CT-SVC-01 · atualização sem o campo ativo preserva a situação atual")
    void devePreservarSituacaoQuandoAtivoForNulo() {
        when(cursoRepository.findById(1L)).thenReturn(Optional.of(curso));

        cursoService.update(1L, new CursoRequestDTO("Curso Atualizado", 800, null));

        assertThat(curso.getAtivo()).isTrue();
    }

    @Test
    @DisplayName("CT-SVC-01 · atualização de curso inexistente não grava nada")
    void naoDeveGravarQuandoAtualizarCursoInexistente() {
        when(cursoRepository.findById(999L)).thenReturn(Optional.empty());
        CursoRequestDTO request = new CursoRequestDTO("Curso Atualizado", 800, true);

        assertThatThrownBy(() -> cursoService.update(999L, request))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        verify(cursoRepository, never()).save(any(Curso.class));
    }
}
