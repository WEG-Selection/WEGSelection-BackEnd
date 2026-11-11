package com.example.WEG_Selection.entrevista.service;

import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.entrevista.dto.EntrevistaRequestDTO;
import com.example.WEG_Selection.entrevista.dto.EntrevistaResponseDTO;
import com.example.WEG_Selection.entrevista.dto.ResultadoEntrevistaRequestDTO;
import com.example.WEG_Selection.entrevista.event.EntrevistaAgendadaEvent;
import com.example.WEG_Selection.entrevista.mapper.EntrevistaMapper;
import com.example.WEG_Selection.entrevista.model.Entrevista;
import com.example.WEG_Selection.entrevista.model.ResultadoEntrevista;
import com.example.WEG_Selection.entrevista.repository.EntrevistaRepository;
import com.example.WEG_Selection.entrevista.repository.ResultadoEntrevistaRepository;
import com.example.WEG_Selection.indicacao.event.AprendizAprovadoEvent;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

/**
 * Serviço de consulta, agendamento, atualização e registro de resultado das entrevistas.
 * O agendamento notifica os envolvidos; o resultado marca a entrevista como concluída.
 *
 * <p>Atende RF16-A1, RF16-A2 e RF16-A3
 * (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Service
@RequiredArgsConstructor
public class EntrevistaService {

    private static final String RESULTADO_APROVADO = "APROVADO";

    private final EntrevistaRepository entrevistaRepository;
    private final ResultadoEntrevistaRepository resultadoEntrevistaRepository;
    private final IndicacaoRepository indicacaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final EntrevistaMapper entrevistaMapper;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * Lista entrevistas de forma paginada, convertendo cada entidade no DTO de saída.
     *
     * @param pageable paginação e ordenação
     * @return página de entrevistas
     */
    @Transactional(readOnly = true)
    public Page<EntrevistaResponseDTO> findAll(Pageable pageable) {
        return entrevistaRepository.findAll(pageable)
                .map(entrevistaMapper::toResponse);
    }

    /**
     * Detalha uma entrevista pelo identificador.
     *
     * @param id identificador da entrevista
     * @return entrevista convertida em DTO
     * @throws RecursoNaoEncontradoException se a entrevista não existir
     */
    @Transactional(readOnly = true)
    public EntrevistaResponseDTO findById(Long id) {
        return entrevistaRepository.findById(id)
                .map(entrevistaMapper::toResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Entrevista não encontrada com id: " + id));
    }

    /**
     * Agenda uma entrevista para a indicação informada e, quando o status é
     * {@code AGENDADA}, publica um {@link EntrevistaAgendadaEvent}; o e-mail ao aprendiz é
     * enviado depois do commit, fora desta transação, e uma falha no envio não desfaz o
     * agendamento.
     *
     * @param request dados da entrevista, incluindo o id da indicação
     * @return entrevista criada convertida em DTO
     * @throws RecursoNaoEncontradoException se a indicação ou o usuário agendador não existir
     */
    @Transactional
    public EntrevistaResponseDTO create(EntrevistaRequestDTO request) {
        Indicacao indicacao = indicacaoRepository.findById(request.indicacaoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Indicação não encontrada com id: " + request.indicacaoId()));

        Usuario agendadoPor = null;
        if (request.agendadoPorId() != null) {
            agendadoPor = usuarioRepository.findById(request.agendadoPorId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com id: " + request.agendadoPorId()));
        }

        Entrevista entrevista = Entrevista.builder()
                .indicacao(indicacao)
                .agendadoPor(agendadoPor)
                .dataHora(request.dataHora())
                .localEntrevista(request.localEntrevista())
                .observacao(request.observacao())
                .gestor(request.gestor())
                .status(request.status() != null ? request.status() : "AGENDADA")
                .build();

        entrevista = entrevistaRepository.save(entrevista);

        if ("AGENDADA".equalsIgnoreCase(entrevista.getStatus())) {
            eventPublisher.publishEvent(new EntrevistaAgendadaEvent(entrevista.getId()));
        }

        return entrevistaMapper.toResponse(entrevista);
    }

    /**
     * Atualiza uma entrevista existente, permitindo reagendar, cancelar ou marcar não
     * comparecimento.
     *
     * @param id      identificador da entrevista
     * @param request dados da entrevista
     * @return entrevista atualizada convertida em DTO
     * @throws RecursoNaoEncontradoException se a entrevista, a indicação ou o usuário não existir
     */
    @Transactional
    public EntrevistaResponseDTO update(Long id, EntrevistaRequestDTO request) {
        Entrevista entrevista = entrevistaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Entrevista não encontrada com id: " + id));

        Indicacao indicacao = indicacaoRepository.findById(request.indicacaoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Indicação não encontrada com id: " + request.indicacaoId()));

        Usuario agendadoPor = null;
        if (request.agendadoPorId() != null) {
            agendadoPor = usuarioRepository.findById(request.agendadoPorId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com id: " + request.agendadoPorId()));
        }

        entrevista.setIndicacao(indicacao);
        entrevista.setAgendadoPor(agendadoPor);
        entrevista.setDataHora(request.dataHora());
        entrevista.setLocalEntrevista(request.localEntrevista());
        entrevista.setObservacao(request.observacao());
        if (request.gestor() != null) {
            entrevista.setGestor(request.gestor());
        }
        if (request.status() != null) {
            entrevista.setStatus(request.status());
        }

        entrevista = entrevistaRepository.save(entrevista);
        return entrevistaMapper.toResponse(entrevista);
    }

    /**
     * Registra o resultado da entrevista, preenchendo a data de registro e mudando o
     * status da entrevista para {@code CONCLUIDA}.
     *
     * <p>Quando o resultado passa a {@code APROVADO}, publica um {@link AprendizAprovadoEvent};
     * o e-mail de aprovação ao aprendiz sai depois do commit. Registrar {@code APROVADO}
     * de novo numa entrevista já aprovada não dispara um segundo e-mail.</p>
     *
     * @param entrevistaId identificador da entrevista
     * @param request      resultado e observação
     * @return entrevista atualizada convertida em DTO
     * @throws RecursoNaoEncontradoException se a entrevista ou o usuário registrador não existir
     */
    @Transactional
    public EntrevistaResponseDTO registrarResultado(Long entrevistaId, ResultadoEntrevistaRequestDTO request) {
        Entrevista entrevista = entrevistaRepository.findById(entrevistaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Entrevista não encontrada com id: " + entrevistaId));

        Usuario registradoPor = null;
        if (request.registradoPorId() != null) {
            registradoPor = usuarioRepository.findById(request.registradoPorId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com id: " + request.registradoPorId()));
        }

        ResultadoEntrevista resultado = entrevista.getResultado();
        boolean jaAprovada = resultado != null
                && RESULTADO_APROVADO.equalsIgnoreCase(resultado.getResultado());
        if (resultado == null) {
            resultado = ResultadoEntrevista.builder()
                    .entrevista(entrevista)
                    .build();
        }

        resultado.setResultado(request.resultado());
        resultado.setObservacao(request.observacao());
        resultado.setRegistradoPor(registradoPor);
        resultado.setRegistradoEm(OffsetDateTime.now());

        entrevista.setResultado(resultado);
        entrevista.setStatus("CONCLUIDA");

        entrevista = entrevistaRepository.save(entrevista);

        if (RESULTADO_APROVADO.equalsIgnoreCase(request.resultado()) && !jaAprovada) {
            eventPublisher.publishEvent(new AprendizAprovadoEvent(entrevista.getIndicacao().getId()));
        }

        return entrevistaMapper.toResponse(entrevista);
    }
}