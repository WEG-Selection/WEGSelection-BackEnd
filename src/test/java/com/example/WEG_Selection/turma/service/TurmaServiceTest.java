package com.example.WEG_Selection.turma.service;

import com.example.WEG_Selection.compartilhado.NaoConformidade;

import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.compartilhado.exception.RequisicaoInvalidaException;
import com.example.WEG_Selection.turma.dto.TurnoResponseDTO;
import com.example.WEG_Selection.turma.mapper.TurmaMapper;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.model.enums.Turno;
import com.example.WEG_Selection.turma.repository.TurmaRepository;
import com.example.WEG_Selection.curso.repository.CursoRepository;
import com.example.WEG_Selection.unidade.repository.UnidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Testa a listagem filtrada de turmas e o catálogo de turnos (RF04-A10, RF04-A12 e
 * RF04-A13): encaminhamento dos filtros e do escopo ao repositório, rejeição de
 * período invertido e devolução dos turnos com rótulo (spec 001).
 *
 * <p>Teste de regra puro, sem Spring nem banco: usa dublês para o repositório e o
 * {@link TurmaMapper} real (constituição, regra 5).</p>
 */
class TurmaServiceTest {

    private TurmaRepository turmaRepository;
    private EscopoService escopoService;
    private TurmaService turmaService;

    @BeforeEach
    void setUp() {
        turmaRepository = mock(TurmaRepository.class);
        escopoService = mock(EscopoService.class);
        turmaService = new TurmaService(turmaRepository, new TurmaMapper(), escopoService,
                mock(CursoRepository.class), mock(UnidadeRepository.class), mock(UsuarioRepository.class));
    }

    @Test
    void rf04_a13_data_de_apos_data_ate_retorna_400() {
        LocalDate dataDe = LocalDate.parse("2026-03-01");
        LocalDate dataAte = LocalDate.parse("2026-02-01");

        assertThrows(RequisicaoInvalidaException.class,
                () -> turmaService.findAll(null, null, dataDe, dataAte, Pageable.unpaged()));

        verifyNoInteractions(turmaRepository);
    }

    @Test
    void rf04_a13_data_de_igual_data_ate_nao_retorna_erro() {
        LocalDate data = LocalDate.parse("2026-02-01");
        when(turmaRepository.buscarNoEscopo(isNull(), isNull(), eq(false), isNull(), eq(data), eq(data), any(Pageable.class)))
                .thenReturn(Page.empty());

        turmaService.findAll(null, null, data, data, Pageable.unpaged());

        verify(turmaRepository)
                .buscarNoEscopo(isNull(), isNull(), eq(false), isNull(), eq(data), eq(data), any(Pageable.class));
    }

    @Test
    void rf04_a10_filtros_de_turno_e_periodo_sao_encaminhados_ao_repositorio() {
        Turno turno = Turno.PRIMEIRO_TURNO;
        LocalDate dataDe = LocalDate.parse("2026-02-01");
        LocalDate dataAte = LocalDate.parse("2026-12-15");
        when(turmaRepository.buscarNoEscopo(isNull(), isNull(), eq(false), eq(turno), eq(dataDe), eq(dataAte), any(Pageable.class)))
                .thenReturn(Page.empty());

        turmaService.findAll(null, turno, dataDe, dataAte, Pageable.unpaged());

        verify(turmaRepository)
                .buscarNoEscopo(isNull(), isNull(), eq(false), eq(turno), eq(dataDe), eq(dataAte), any(Pageable.class));
    }

    @Test
    void rf04_a10_escopo_do_coordenador_e_encaminhado_ao_repositorio() {
        Usuario coordenador = Usuario.builder().id(42L).nome("Coordenador").build();
        when(escopoService.acessoTotal(coordenador)).thenReturn(false);
        when(turmaRepository.buscarNoEscopo(eq(42L), eq(42L), eq(false), isNull(), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(Page.empty());

        turmaService.findAll(coordenador, null, null, null, Pageable.unpaged());

        verify(turmaRepository)
                .buscarNoEscopo(eq(42L), eq(42L), eq(false), isNull(), isNull(), isNull(), any(Pageable.class));
    }

    @Test
    @NaoConformidade("NC-12")
    void rf04_a13_turnos_devolvidos_com_valor_e_rotulo() {
        List<TurnoResponseDTO> turnos = turmaService.findTurnos();

        assertEquals(2, turnos.size());
        assertEquals(new TurnoResponseDTO("MANHA_TARDE", "Manhã/Tarde"), turnos.get(0));
        assertEquals(new TurnoResponseDTO("TARDE_NOITE", "Tarde/Noite"), turnos.get(1));
    }

    @Test
    void rf04_a10_turma_encontrada_vira_dto_com_turno() {
        Turma turma = Turma.builder()
                .id(1L)
                .codigo("T-2026-01")
                .ano(2026)
                .turno(Turno.SEGUNDO_TURNO)
                .build();
        when(turmaRepository.buscarNoEscopo(isNull(), isNull(), eq(false), isNull(), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(turma)));

        var pagina = turmaService.findAll(null, null, null, null, Pageable.unpaged());

        assertEquals(1, pagina.getTotalElements());
        assertEquals(Turno.SEGUNDO_TURNO, pagina.getContent().get(0).turno());
    }
}
