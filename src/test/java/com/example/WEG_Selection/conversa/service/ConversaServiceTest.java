
package com.example.WEG_Selection.conversa.service;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RequisicaoInvalidaException;
import com.example.WEG_Selection.conversa.dto.ConversaRequestDTO;
import com.example.WEG_Selection.conversa.dto.ConversaResponseDTO;
import com.example.WEG_Selection.conversa.mapper.CompetenciaMapper;
import com.example.WEG_Selection.conversa.mapper.ConversaMapper;
import com.example.WEG_Selection.conversa.model.CompetenciaTag;
import com.example.WEG_Selection.conversa.model.Conversa;
import com.example.WEG_Selection.conversa.repository.CompetenciaTagRepository;
import com.example.WEG_Selection.conversa.repository.ConversaRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ConversaServiceTest {

    private static final Long APRENDIZ_ID = 7L;
    private static final Long COMPETENCIA_ID = 1L;

    private ConversaRepository conversaRepository;
    private CompetenciaTagRepository competenciaTagRepository;
    private EscopoService escopoService;
    private ConversaService conversaService;

    private Usuario autor;

    @BeforeEach
    void setUp() {
        conversaRepository = mock(ConversaRepository.class);
        competenciaTagRepository = mock(CompetenciaTagRepository.class);
        escopoService = mock(EscopoService.class);

        conversaService = new ConversaService(
                conversaRepository,
                competenciaTagRepository,
                escopoService,
                new ConversaMapper(new CompetenciaMapper())
        );

        autor = new Usuario();
        autor.setId(3L);
        autor.setNome("Maria Souza");

        when(escopoService.exigirAprendizNoEscopo(
                any(Usuario.class), eq(APRENDIZ_ID)
        )).thenReturn(aprendiz(APRENDIZ_ID));
    }

    private Aprendiz aprendiz(Long id) {
        return Aprendiz.builder()
                .id(id)
                .nomeCompleto("Fulano de Teste")
                .build();
    }

    private CompetenciaTag competencia(Long id, String nome) {
        return CompetenciaTag.builder()
                .id(id)
                .nome(nome)
                .sinonimos(new String[0])
                .ativo(true)
                .build();
    }

    private ConversaRequestDTO request(
            String conteudo,
            List<Long> competencias
    ) {
        return new ConversaRequestDTO("Assunto", conteudo, competencias);
    }

    @Test
    void rf05_a1_autor_e_o_usuario_logado() {
        when(conversaRepository.save(any(Conversa.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        ConversaResponseDTO resposta = conversaService.registrar(
                APRENDIZ_ID,
                request("Conteúdo da conversa", List.of()),
                autor
        );

        ArgumentCaptor<Conversa> captor =
                ArgumentCaptor.forClass(Conversa.class);

        verify(conversaRepository).save(captor.capture());

        assertEquals(3L, captor.getValue().getUsuario().getId());
        assertEquals(3L, resposta.autor().id());
        assertEquals("Maria Souza", resposta.autor().nome());
        assertEquals(APRENDIZ_ID, resposta.aprendizId());
    }

    @Test
    void rf05_a1_conversa_registrada_tem_data_conversa_e_criado_em_preenchidos() {
        when(conversaRepository.save(any(Conversa.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        OffsetDateTime antes = OffsetDateTime.now().minusSeconds(1);

        ConversaResponseDTO resposta = conversaService.registrar(
                APRENDIZ_ID,
                request("Conteúdo da conversa", List.of()),
                autor
        );

        OffsetDateTime depois = OffsetDateTime.now().plusSeconds(1);

        assertNotNull(resposta.dataConversa());
        assertNotNull(resposta.criadoEm());

        assertTrue(
                !resposta.dataConversa().isBefore(antes)
                        && !resposta.dataConversa().isAfter(depois)
        );

        assertTrue(
                !resposta.criadoEm().isBefore(antes)
                        && !resposta.criadoEm().isAfter(depois)
        );
    }

    @Test
    void rf05_a2_competencia_fora_do_catalogo_retorna_400() {
        when(competenciaTagRepository
                .findAllByIdInAndAtivoTrueOrderByNomeAsc(any()))
                .thenReturn(List.of(competencia(1L, "Comunicativo")));

        assertThrows(
                RequisicaoInvalidaException.class,
                () -> conversaService.registrar(
                        APRENDIZ_ID,
                        request("Conteúdo", List.of(1L, 99L)),
                        autor
                )
        );

        verify(conversaRepository, never()).save(any(Conversa.class));
    }

    @Test
    void rf05_a8_competencia_inativa_retorna_400() {
        when(competenciaTagRepository
                .findAllByIdInAndAtivoTrueOrderByNomeAsc(any()))
                .thenReturn(List.of());

        assertThrows(
                RequisicaoInvalidaException.class,
                () -> conversaService.registrar(
                        APRENDIZ_ID,
                        request("Conteúdo", List.of(COMPETENCIA_ID)),
                        autor
                )
        );

        verify(conversaRepository, never()).save(any(Conversa.class));
    }

    @Test
    void rf05_a4_fora_do_escopo_retorna_403() {
        when(escopoService.exigirAprendizNoEscopo(
                any(Usuario.class), eq(APRENDIZ_ID)
        )).thenThrow(new ForaDoEscopoException());

        assertThrows(
                ForaDoEscopoException.class,
                () -> conversaService.registrar(
                        APRENDIZ_ID,
                        request("Conteúdo", List.of()),
                        autor
                )
        );

        verify(conversaRepository, never()).save(any(Conversa.class));
    }

    @Test
    void rf06_a1_listagem_usa_filtros_e_ordena_mais_recentes_primeiro() {
        when(conversaRepository.findAll(
                any(Specification.class),
                any(Pageable.class)
        )).thenReturn(Page.empty());

        conversaService.listar(
                APRENDIZ_ID,
                "2026-02-01",
                "2026-02-28",
                COMPETENCIA_ID,
                0,
                10,
                autor
        );

        ArgumentCaptor<Pageable> captor =
                ArgumentCaptor.forClass(Pageable.class);

        verify(conversaRepository).findAll(
                any(Specification.class),
                captor.capture()
        );

        Sort ordenacao = captor.getValue().getSort();

        assertEquals(
                Sort.Direction.DESC,
                ordenacao.getOrderFor("dataConversa").getDirection()
        );
    }

    @Test
    void rf06_a1_filtros_de_periodo_e_competencia_sao_opcionais() {
        when(conversaRepository.findAll(
                any(Specification.class),
                any(Pageable.class)
        )).thenReturn(Page.empty());

        conversaService.listar(
                APRENDIZ_ID,
                null,
                null,
                null,
                0,
                10,
                autor
        );

        verify(conversaRepository).findAll(
                any(Specification.class),
                any(Pageable.class)
        );
    }

    @Test
    void rf06_a2_sem_historico_retorna_lista_vazia() {
        when(conversaRepository.findAll(
                any(Specification.class),
                any(Pageable.class)
        )).thenReturn(Page.empty());

        Page<ConversaResponseDTO> pagina = conversaService.listar(
                APRENDIZ_ID,
                null,
                null,
                null,
                0,
                10,
                autor
        );

        assertTrue(pagina.getContent().isEmpty());
        assertEquals(0, pagina.getTotalElements());
    }

    @Test
    void rf06_a3_fora_do_escopo_retorna_403_na_listagem() {
        when(escopoService.exigirAprendizNoEscopo(
                any(Usuario.class), eq(APRENDIZ_ID)
        )).thenThrow(new ForaDoEscopoException());

        assertThrows(
                ForaDoEscopoException.class,
                () -> conversaService.listar(
                        APRENDIZ_ID, null, null, null, 0, 10, autor
                )
        );

        verify(conversaRepository, never()).findAll(
                any(Specification.class),
                any(Pageable.class)
        );
    }

    @Test
    void rf05_a5_periodo_invalido_retorna_400() {
        assertThrows(
                RequisicaoInvalidaException.class,
                () -> conversaService.listar(
                        APRENDIZ_ID,
                        "01/02/2026",
                        null,
                        null,
                        0,
                        10,
                        autor
                )
        );
    }

    @Test
    void rf05_a1_pagina_negativa_e_tamanho_invalido_retornam_400() {
        assertThrows(
                RequisicaoInvalidaException.class,
                () -> conversaService.listar(
                        APRENDIZ_ID, null, null, null, -1, 10, autor
                )
        );

        assertThrows(
                RequisicaoInvalidaException.class,
                () -> conversaService.listar(
                        APRENDIZ_ID, null, null, null, 0, 0, autor
                )
        );

        assertThrows(
                RequisicaoInvalidaException.class,
                () -> conversaService.listar(
                        APRENDIZ_ID,
                        null,
                        null,
                        null,
                        0,
                        ConversaService.TAMANHO_PAGINA_MAXIMO + 1,
                        autor
                )
        );
    }

    @Test
    void rf06_a1_paginacao_usa_o_tamanho_maximo_definido_no_servico() {
        when(conversaRepository.findAll(
                any(Specification.class),
                any(Pageable.class)
        )).thenReturn(Page.empty());

        conversaService.listar(
                APRENDIZ_ID,
                null,
                null,
                null,
                0,
                ConversaService.TAMANHO_PAGINA_MAXIMO,
                autor
        );

        ArgumentCaptor<Pageable> captor =
                ArgumentCaptor.forClass(Pageable.class);

        verify(conversaRepository).findAll(
                any(Specification.class),
                captor.capture()
        );

        assertEquals(
                PageRequest.of(0, ConversaService.TAMANHO_PAGINA_MAXIMO)
                        .getPageSize(),
                captor.getValue().getPageSize()
        );
    }

    @Test
    void rf05_a1_competencias_marcadas_sao_devolvidas_na_resposta() {
        when(competenciaTagRepository
                .findAllByIdInAndAtivoTrueOrderByNomeAsc(any()))
                .thenReturn(List.of(
                        competencia(COMPETENCIA_ID, "Comunicativo")
                ));

        when(conversaRepository.save(any(Conversa.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        ConversaResponseDTO resposta = conversaService.registrar(
                APRENDIZ_ID,
                request("Conteúdo", List.of(COMPETENCIA_ID)),
                autor
        );

        assertEquals(1, resposta.competencias().size());
        assertEquals("Comunicativo", resposta.competencias().get(0).nome());
    }

    @Test
    void rf05_a1_sem_competencias_marcadas_a_conversa_e_registrada_sem_tags() {
        when(conversaRepository.save(any(Conversa.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        ConversaResponseDTO resposta = conversaService.registrar(
                APRENDIZ_ID,
                request("Conteúdo", null),
                autor
        );

        assertTrue(resposta.competencias().isEmpty());

        verify(competenciaTagRepository, never())
                .findAllByIdInAndAtivoTrueOrderByNomeAsc(any());
    }

    @Test
    void rf05_a4_aprendiz_inexistente_retorna_404() {
        when(escopoService.exigirAprendizNoEscopo(
                any(Usuario.class), eq(APRENDIZ_ID)
        )).thenThrow(
                new RecursoNaoEncontradoException(
                        "Aprendiz não encontrado com o id: " + APRENDIZ_ID
                )
        );

        assertThrows(
                RecursoNaoEncontradoException.class,
                () -> conversaService.listar(
                        APRENDIZ_ID, null, null, null, 0, 10, autor
                )
        );
    }
}
