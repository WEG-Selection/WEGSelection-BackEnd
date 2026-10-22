package com.example.WEG_Selection.conversa.service;

import com.example.WEG_Selection.conversa.dto.CompetenciaResponseDTO;
import com.example.WEG_Selection.conversa.mapper.CompetenciaMapper;
import com.example.WEG_Selection.conversa.model.CompetenciaTag;
import com.example.WEG_Selection.conversa.repository.CompetenciaTagRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testa a consulta do catálogo fixo de competências (spec 002): só as competências
 * ativas são devolvidas e o catálogo vem do banco, sem endpoint de cadastro.
 *
 * <p>Teste de regra puro, sem Spring nem banco (constituição, regra 5).</p>
 */
class CompetenciaServiceTest {

    private CompetenciaTagRepository competenciaTagRepository;
    private CompetenciaService competenciaService;

    @BeforeEach
    void setUp() {
        competenciaTagRepository = mock(CompetenciaTagRepository.class);
        competenciaService = new CompetenciaService(competenciaTagRepository, new CompetenciaMapper());
    }

    private CompetenciaTag competencia(Long id, String nome, boolean ativo) {
        return CompetenciaTag.builder()
                .id(id)
                .nome(nome)
                .sinonimos(new String[]{"sinonimo-" + nome.toLowerCase()})
                .ativo(ativo)
                .build();
    }

    @Test
    void rf05_a6_catalogo_devolve_as_competencias_ativas() {
        when(competenciaTagRepository.findAllByAtivoTrueOrderByNomeAsc())
                .thenReturn(List.of(
                        competencia(1L, "Comunicativo", true),
                        competencia(2L, "Organização", true)));

        List<CompetenciaResponseDTO> respostas = competenciaService.listarAtivas();

        assertEquals(2, respostas.size());
        assertEquals("Comunicativo", respostas.get(0).nome());
        assertEquals("Organização", respostas.get(1).nome());
        assertEquals(1L, respostas.get(0).id());
    }

    @Test
    void rf05_a6_catalogo_devolve_os_sinonimos_usados_pela_busca_do_matching() {
        when(competenciaTagRepository.findAllByAtivoTrueOrderByNomeAsc())
                .thenReturn(List.of(competencia(1L, "Comunicativo", true)));

        List<CompetenciaResponseDTO> respostas = competenciaService.listarAtivas();

        assertEquals(List.of("sinonimo-comunicativo"), respostas.get(0).sinonimos());
    }

    @Test
    void rf05_a8_competencia_inativa_nao_e_devolvida_no_catalogo() {
        // A consulta do catálogo só busca competências ativas.
        when(competenciaTagRepository.findAllByAtivoTrueOrderByNomeAsc())
                .thenReturn(List.of(competencia(1L, "Comunicativo", true)));

        List<CompetenciaResponseDTO> respostas = competenciaService.listarAtivas();

        assertEquals(1, respostas.size());
        assertTrue(respostas.stream().noneMatch(resposta -> "Desativada".equals(resposta.nome())));
        verify(competenciaTagRepository).findAllByAtivoTrueOrderByNomeAsc();
    }

    @Test
    void rf05_a6_catalogo_vazio_devolve_lista_vazia() {
        when(competenciaTagRepository.findAllByAtivoTrueOrderByNomeAsc()).thenReturn(List.of());

        assertTrue(competenciaService.listarAtivas().isEmpty());
    }
}
