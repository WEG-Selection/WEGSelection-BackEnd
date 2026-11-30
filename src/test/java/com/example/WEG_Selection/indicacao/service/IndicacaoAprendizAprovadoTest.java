package com.example.WEG_Selection.indicacao.service;

import com.example.WEG_Selection.alocacao.mapper.AlocacaoMapper;
import com.example.WEG_Selection.alocacao.repository.AlocacaoRepository;
import com.example.WEG_Selection.aprendiz.mapper.AprendizMapper;
import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.model.enums.StatusAprendiz;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.compartilhado.exception.ConflitoException;
import com.example.WEG_Selection.compartilhado.historico.service.HistoricoService;
import com.example.WEG_Selection.indicacao.dto.IndicacaoBatchRequestDTO;
import com.example.WEG_Selection.indicacao.dto.IndicacaoRequestDTO;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.model.enums.StatusOportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Regra "um aprendiz só pode ter uma vaga": aprendiz aprovado em qualquer oportunidade
 * não pode ser indicado para outra, nem individualmente nem em lote. Teste de regra
 * puro, com dublês.
 */
class IndicacaoAprendizAprovadoTest {

    private static final Long COORDENADOR_ID = 55L;
    private static final Long OPORTUNIDADE_ID = 20L;
    private static final Long APRENDIZ_ID = 9L;

    private IndicacaoRepository indicacaoRepository;
    private IndicacaoService indicacaoService;

    @BeforeEach
    void setUp() {
        indicacaoRepository = mock(IndicacaoRepository.class);
        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
        AprendizRepository aprendizRepository = mock(AprendizRepository.class);
        OportunidadeRepository oportunidadeRepository = mock(OportunidadeRepository.class);

        // Dado: coordenador logado, oportunidade aberta e aprendiz elegível da turma dele
        Usuario coordenador = new Usuario();
        coordenador.setId(COORDENADOR_ID);
        when(usuarioRepository.findById(COORDENADOR_ID)).thenReturn(Optional.of(coordenador));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(coordenador, "token", List.of()));

        when(oportunidadeRepository.findById(OPORTUNIDADE_ID)).thenReturn(Optional.of(
                Oportunidade.builder().id(OPORTUNIDADE_ID).statusOportunidade(StatusOportunidade.ABERTA).build()));

        Aprendiz aprendiz = Aprendiz.builder()
                .id(APRENDIZ_ID)
                .nomeCompleto("Aprendiz Fictício")
                .status(StatusAprendiz.ATIVO)
                .dataFimCurso(LocalDate.now().plusDays(30))
                .turma(Turma.builder().coordenador(coordenador).build())
                .build();
        when(aprendizRepository.findById(APRENDIZ_ID)).thenReturn(Optional.of(aprendiz));
        // O banco gera o id da indicação ao salvar.
        when(indicacaoRepository.save(any(Indicacao.class))).thenAnswer(inv -> {
            Indicacao salva = inv.getArgument(0);
            salva.setId(100L);
            return salva;
        });

        indicacaoService = new IndicacaoService(
                indicacaoRepository,
                mock(AlocacaoRepository.class),
                usuarioRepository,
                aprendizRepository,
                oportunidadeRepository,
                new AlocacaoMapper(),
                mock(AprendizMapper.class),
                mock(HistoricoService.class)
        );
    }

    @AfterEach
    void limparContextoSeguranca() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("RN-UMA-VAGA: aprendiz aprovado em outra vaga não pode ser indicado")
    void indicar_recusa_aprendiz_ja_aprovado() {
        // Dado
        when(indicacaoRepository.existsByAprendizIdAndStatus(APRENDIZ_ID, StatusIndicacao.APROVADA))
                .thenReturn(true);

        // Quando / Então
        assertThrows(ConflitoException.class, () ->
                indicacaoService.criarIndicacao(new IndicacaoRequestDTO(OPORTUNIDADE_ID, APRENDIZ_ID)));
        verify(indicacaoRepository, never()).save(any(Indicacao.class));
    }

    @Test
    @DisplayName("RN-UMA-VAGA: indicação em lote também recusa aprendiz já aprovado")
    void indicar_em_lote_recusa_aprendiz_ja_aprovado() {
        // Dado
        when(indicacaoRepository.existsByAprendizIdAndStatus(APRENDIZ_ID, StatusIndicacao.APROVADA))
                .thenReturn(true);

        // Quando / Então
        assertThrows(ConflitoException.class, () ->
                indicacaoService.criarIndicacoesEmLote(
                        new IndicacaoBatchRequestDTO(OPORTUNIDADE_ID, List.of(APRENDIZ_ID))));
        verify(indicacaoRepository, never()).save(any(Indicacao.class));
    }

    @Test
    @DisplayName("RN-UMA-VAGA: aprendiz sem aprovação continua podendo ser indicado")
    void indicar_permite_aprendiz_sem_aprovacao() {
        assertDoesNotThrow(() ->
                indicacaoService.criarIndicacao(new IndicacaoRequestDTO(OPORTUNIDADE_ID, APRENDIZ_ID)));
    }
}
