package com.example.WEG_Selection.compartilhado.historico.service;

import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException;
import com.example.WEG_Selection.compartilhado.historico.model.Historico;
import com.example.WEG_Selection.compartilhado.historico.repository.HistoricoRepository;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.entrevista.repository.EntrevistaRepository;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Testa que o gestor consulta apenas eventos de oportunidade ligados às suas turmas.
 * Atende RF21-A4 (specs/007-historico-e-carga-de-dados).
 */
class HistoricoServiceTest {
    private HistoricoRepository historicoRepository;
    private AprendizRepository aprendizRepository;
    private IndicacaoRepository indicacaoRepository;
    private OportunidadeRepository oportunidadeRepository;
    private EntrevistaRepository entrevistaRepository;
    private EscopoService escopoService;
    private HistoricoService service;

    @BeforeEach
    void preparar() {
        historicoRepository = mock(HistoricoRepository.class);
        aprendizRepository = mock(AprendizRepository.class);
        indicacaoRepository = mock(IndicacaoRepository.class);
        oportunidadeRepository = mock(OportunidadeRepository.class);
        entrevistaRepository = mock(EntrevistaRepository.class);
        escopoService = mock(EscopoService.class);
        service = new HistoricoService(historicoRepository, aprendizRepository, indicacaoRepository,
                oportunidadeRepository, escopoService, mock(ObjectMapper.class), entrevistaRepository);
    }

    @Test
    void rf21_a4_gestor_visualiza_apenas_historico_das_indicacoes_no_escopo() {
        Usuario gestor = new Usuario();
        gestor.setId(4L);
        gestor.setRole(Role.GESTAO_CTW);
        when(escopoService.acessoTotal(gestor)).thenReturn(false);
        when(oportunidadeRepository.findById(12L)).thenReturn(Optional.of(Oportunidade.builder().id(12L).build()));
        when(indicacaoRepository.findByOportunidadeIdAndGestorDaTurma(12L, 4L))
                .thenReturn(List.of(Indicacao.builder().id(77L).build()));

        Historico noEscopo = Historico.builder().id(1L).entidadeTipo("OPORTUNIDADE").entidadeId(12L)
                .evento("INDICACAO_CRIADA").dados(Map.of("indicacaoId", 77L)).build();
        Historico foraDoEscopo = Historico.builder().id(2L).entidadeTipo("OPORTUNIDADE").entidadeId(12L)
                .evento("INDICACAO_CRIADA").dados(Map.of("indicacaoId", 88L)).build();
        when(historicoRepository.findByEntidadeTipoAndEntidadeIdOrderByCriadoEmDescIdDesc("OPORTUNIDADE", 12L))
                .thenReturn(List.of(noEscopo, foraDoEscopo));

        var eventos = service.daOportunidade(12L, gestor);

        assertEquals(1, eventos.size());
        assertEquals(1L, eventos.getFirst().id());
    }

    @Test
    void rf21_a11_historico_de_entrevistas_aplica_turmas_do_escopo() {
        Usuario coordenador = new Usuario();
        coordenador.setId(21L);
        when(escopoService.turmaIdsNoEscopo(coordenador)).thenReturn(List.of(10L, 11L));

        var itens = service.daCoordenacao("ENTREVISTAS", 10L, coordenador);

        assertEquals(List.of(), itens);
        verify(entrevistaRepository).buscarHistoricoCoordenacao(List.of(10L, 11L), 10L);
    }

    @Test
    void rf21_a11_recusa_turma_fora_do_escopo() {
        Usuario coordenador = new Usuario();
        coordenador.setId(21L);
        when(escopoService.turmaIdsNoEscopo(coordenador)).thenReturn(List.of(10L, 11L));

        assertThrows(ForaDoEscopoException.class,
                () -> service.daCoordenacao("APROVADOS", 99L, coordenador));
    }

    @Test
    void rf21_a4_gestor_sem_indicacoes_na_oportunidade_recebe_403() {
        Usuario gestor = new Usuario();
        gestor.setId(4L);
        when(escopoService.acessoTotal(gestor)).thenReturn(false);
        when(oportunidadeRepository.findById(12L)).thenReturn(Optional.of(Oportunidade.builder().id(12L).build()));
        when(indicacaoRepository.findByOportunidadeIdAndGestorDaTurma(12L, 4L)).thenReturn(List.of());

        assertThrows(ForaDoEscopoException.class, () -> service.daOportunidade(12L, gestor));
    }
}
