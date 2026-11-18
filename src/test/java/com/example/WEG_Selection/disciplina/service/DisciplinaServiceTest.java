package com.example.WEG_Selection.disciplina.service;

import com.example.WEG_Selection.compartilhado.dto.ResumoDTO;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.curso.repository.CursoRepository;
import com.example.WEG_Selection.disciplina.dto.DisciplinaRequestDTO;
import com.example.WEG_Selection.disciplina.dto.DisciplinaResponseDTO;
import com.example.WEG_Selection.disciplina.mapper.DisciplinaMapper;
import com.example.WEG_Selection.disciplina.model.Disciplina;
import com.example.WEG_Selection.disciplina.repository.DisciplinaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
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
 * Regras de {@link DisciplinaService}: consulta, cadastro, atualização e vínculo com curso.
 */
@DisplayName("DisciplinaService · regras de negócio")
class DisciplinaServiceTest {

    private static final ResumoDTO CURSO_INFORMADO = new ResumoDTO(5L, "Curso Fictício");

    private DisciplinaRepository disciplinaRepository;
    private CursoRepository cursoRepository;
    private DisciplinaMapper disciplinaMapper;
    private DisciplinaService disciplinaService;
    private Disciplina disciplina;
    private Curso curso;
    private DisciplinaResponseDTO resposta;

    @BeforeEach
    void prepararServico() {
        disciplinaRepository = mock(DisciplinaRepository.class);
        cursoRepository = mock(CursoRepository.class);
        disciplinaMapper = mock(DisciplinaMapper.class);
        disciplinaService = new DisciplinaService(disciplinaRepository, cursoRepository, disciplinaMapper);

        curso = Curso.builder().id(5L).nome("Curso Fictício").build();
        disciplina = Disciplina.builder().id(1L).nome("Disciplina Fictícia").curso(curso).build();
        resposta = DisciplinaResponseDTO.builder().id(1L).nome("Disciplina Fictícia").build();
        when(disciplinaMapper.toResponse(any(Disciplina.class))).thenReturn(resposta);
        when(disciplinaRepository.save(any(Disciplina.class))).thenAnswer(chamada -> chamada.getArgument(0));
    }

    @Test
    @DisplayName("CT-SVC-02 · listagem devolve a página convertida")
    void deveRetornarPaginaQuandoListarDisciplinas() {
        Pageable pagina = PageRequest.of(0, 20);
        when(disciplinaRepository.findAll(pagina)).thenReturn(new PageImpl<>(List.of(disciplina), pagina, 1));

        assertThat(disciplinaService.findAll(pagina).getContent()).containsExactly(resposta);
    }

    @Test
    @DisplayName("CT-SVC-02 · consulta de disciplina inexistente gera RecursoNaoEncontradoException")
    void deveLancarExcecaoQuandoDisciplinaNaoExistir() {
        when(disciplinaRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> disciplinaService.findById(999L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    @DisplayName("CT-SVC-02 · cadastro com curso existente vincula a disciplina ao curso")
    void deveVincularCursoQuandoCadastrarComCursoExistente() {
        // Dado
        DisciplinaRequestDTO request = new DisciplinaRequestDTO("Disciplina Fictícia", CURSO_INFORMADO);
        Disciplina nova = Disciplina.builder().nome("Disciplina Fictícia").build();
        when(disciplinaMapper.toEntity(request)).thenReturn(nova);
        when(cursoRepository.findById(5L)).thenReturn(Optional.of(curso));

        // Quando
        disciplinaService.create(request);

        // Então
        assertThat(nova.getCurso()).isSameAs(curso);
        verify(disciplinaRepository).save(nova);
    }

    @Test
    @DisplayName("CT-SVC-02 · cadastro sem curso grava a disciplina sem vínculo")
    void deveGravarSemVinculoQuandoCursoNaoForInformado() {
        DisciplinaRequestDTO request = new DisciplinaRequestDTO("Disciplina Fictícia", null);
        Disciplina nova = Disciplina.builder().nome("Disciplina Fictícia").build();
        when(disciplinaMapper.toEntity(request)).thenReturn(nova);

        disciplinaService.create(request);

        assertThat(nova.getCurso()).isNull();
        verify(cursoRepository, never()).findById(any());
    }

    @Test
    @DisplayName("CT-SVC-02 · cadastro com curso inexistente não grava nada")
    void naoDeveGravarQuandoCursoNaoExistirNoCadastro() {
        DisciplinaRequestDTO request = new DisciplinaRequestDTO("Disciplina Fictícia", CURSO_INFORMADO);
        when(disciplinaMapper.toEntity(request)).thenReturn(new Disciplina());
        when(cursoRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> disciplinaService.create(request))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        verify(disciplinaRepository, never()).save(any(Disciplina.class));
    }

    @Test
    @DisplayName("CT-SVC-02 · atualização sem curso remove o vínculo existente")
    void deveRemoverVinculoQuandoAtualizarSemCurso() {
        when(disciplinaRepository.findById(1L)).thenReturn(Optional.of(disciplina));

        disciplinaService.update(1L, new DisciplinaRequestDTO("Disciplina Atualizada", null));

        assertThat(disciplina.getNome()).isEqualTo("Disciplina Atualizada");
        assertThat(disciplina.getCurso()).isNull();
    }

    @Test
    @DisplayName("CT-SVC-02 · atualização de disciplina inexistente não grava nada")
    void naoDeveGravarQuandoAtualizarDisciplinaInexistente() {
        when(disciplinaRepository.findById(999L)).thenReturn(Optional.empty());
        DisciplinaRequestDTO request = new DisciplinaRequestDTO("Disciplina Atualizada", null);

        assertThatThrownBy(() -> disciplinaService.update(999L, request))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        verify(disciplinaRepository, never()).save(any(Disciplina.class));
    }
}
