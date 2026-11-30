package com.example.WEG_Selection.indicacao.service;

import com.example.WEG_Selection.alocacao.dto.AlocacaoResponseDTO;
import com.example.WEG_Selection.alocacao.mapper.AlocacaoMapper;
import com.example.WEG_Selection.alocacao.model.Alocacao;
import com.example.WEG_Selection.alocacao.model.enums.StatusAlocacao;
import com.example.WEG_Selection.alocacao.repository.AlocacaoRepository;
import com.example.WEG_Selection.aprendiz.mapper.AprendizMapper;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RegraDeNegocioException;
import com.example.WEG_Selection.compartilhado.historico.service.HistoricoService;
import com.example.WEG_Selection.indicacao.dto.CriarAlocacaoRequestDTO;
import com.example.WEG_Selection.indicacao.mapper.IndicacaoMapper;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Testa a regra de alocação (RF17-A1): só indicação {@code APROVADA}, uma alocação por
 * indicação e criação {@code ATIVA} (spec 005).
 *
 * <p>Teste de regra puro, sem Spring nem banco: usa dublês para os repositórios e o
 * {@link AlocacaoMapper} real (constituição, regra 5).</p>
 */
class IndicacaoServiceTest {

    private static final Long INDICACAO_ID = 5L;
    private static final LocalDate DATA = LocalDate.parse("2026-02-01");

    private IndicacaoRepository indicacaoRepository;
    private AlocacaoRepository alocacaoRepository;
    private UsuarioRepository usuarioRepository;
    private AprendizRepository aprendizRepository;
    private IndicacaoService indicacaoService;
    private OportunidadeRepository oportunidadeRepository;
    private AprendizMapper aprendizMapper;
    private HistoricoService historicoService;

    @BeforeEach
    void setUp() {
        indicacaoRepository = mock(IndicacaoRepository.class);
        alocacaoRepository = mock(AlocacaoRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        aprendizRepository = mock(AprendizRepository.class);
        oportunidadeRepository = mock(OportunidadeRepository.class);
        aprendizMapper = mock(AprendizMapper.class);
        historicoService = mock(HistoricoService.class);
        Usuario ator = new Usuario();
        ator.setId(55L);
        when(usuarioRepository.findById(55L)).thenReturn(Optional.of(ator));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(ator, "token", List.of()));


        indicacaoService = new IndicacaoService(
                indicacaoRepository,
                alocacaoRepository,
                usuarioRepository,
                aprendizRepository,
                oportunidadeRepository,
                new AlocacaoMapper(),
                aprendizMapper,
                historicoService
        );
    }

    @org.junit.jupiter.api.AfterEach
    void limparContextoSeguranca() {
        SecurityContextHolder.clearContext();
    }

    private Indicacao indicacao(StatusIndicacao status) {
        return Indicacao.builder().id(INDICACAO_ID).status(status).build();
    }

    private CriarAlocacaoRequestDTO request(Long responsavelId) {
        return new CriarAlocacaoRequestDTO("Célula de Montagem A", DATA,"BOM", responsavelId);
    }

    @Test
    void rf17_a1_indicacao_inexistente_retorna_404() {
        when(indicacaoRepository.findById(INDICACAO_ID)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class,
                () -> indicacaoService.alocar(INDICACAO_ID, request(null)));
    }

    @Test
    void rf17_a1_indicacao_nao_aprovada_retorna_422() {
        when(indicacaoRepository.findById(INDICACAO_ID)).thenReturn(Optional.of(indicacao(StatusIndicacao.INDICADA)));

        assertThrows(RegraDeNegocioException.class,
                () -> indicacaoService.alocar(INDICACAO_ID, request(null)));
    }

    @Test
    void rf17_a1_indicacao_ja_alocada_retorna_422() {
        when(indicacaoRepository.findById(INDICACAO_ID)).thenReturn(Optional.of(indicacao(StatusIndicacao.APROVADA)));
        when(alocacaoRepository.existsByIndicacaoId(INDICACAO_ID)).thenReturn(true);

        assertThrows(RegraDeNegocioException.class,
                () -> indicacaoService.alocar(INDICACAO_ID, request(null)));
    }

    @Test
    void rf17_a1_responsavel_inexistente_retorna_404() {
        when(indicacaoRepository.findById(INDICACAO_ID)).thenReturn(Optional.of(indicacao(StatusIndicacao.APROVADA)));
        when(alocacaoRepository.existsByIndicacaoId(INDICACAO_ID)).thenReturn(false);
        when(usuarioRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class,
                () -> indicacaoService.alocar(INDICACAO_ID, request(10L)));
    }

    @Test
    void rf17_a1_alocacao_criada_ativa_vinculada_a_indicacao() {
        when(indicacaoRepository.findById(INDICACAO_ID)).thenReturn(Optional.of(indicacao(StatusIndicacao.APROVADA)));
        when(alocacaoRepository.existsByIndicacaoId(INDICACAO_ID)).thenReturn(false);
        when(alocacaoRepository.save(any(Alocacao.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        AlocacaoResponseDTO resposta = indicacaoService.alocar(INDICACAO_ID, request(null));

        assertEquals(INDICACAO_ID, resposta.indicacaoId());
        assertEquals("Célula de Montagem A", resposta.areaDestino());
        assertEquals(DATA, resposta.dataAlocacao());
        assertEquals(StatusAlocacao.ATIVA, resposta.status());
        assertNull(resposta.responsavelId());
    }

    @Test
    void rf17_a1_alocacao_com_responsavel_registra_id_e_nome() {
        Usuario responsavel = new Usuario();
        responsavel.setId(10L);
        responsavel.setNome("Maria Souza");

        when(indicacaoRepository.findById(INDICACAO_ID)).thenReturn(Optional.of(indicacao(StatusIndicacao.APROVADA)));
        when(alocacaoRepository.existsByIndicacaoId(INDICACAO_ID)).thenReturn(false);
        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(responsavel));
        when(alocacaoRepository.save(any(Alocacao.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        AlocacaoResponseDTO resposta = indicacaoService.alocar(INDICACAO_ID, request(10L));

        assertEquals(10L, resposta.responsavelId());
        assertEquals("Maria Souza", resposta.responsavelNome());
        assertEquals(StatusAlocacao.ATIVA, resposta.status());
    }
}
