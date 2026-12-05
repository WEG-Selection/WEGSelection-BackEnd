package com.example.WEG_Selection.entrevista.service;

import com.example.WEG_Selection.compartilhado.exception.ConflitoException;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RegraDeNegocioException;
import com.example.WEG_Selection.entrevista.dto.EntrevistaRequestDTO;
import com.example.WEG_Selection.entrevista.dto.EntrevistaResponseDTO;
import com.example.WEG_Selection.entrevista.dto.ResultadoEntrevistaRequestDTO;
import com.example.WEG_Selection.entrevista.mapper.EntrevistaMapper;
import com.example.WEG_Selection.entrevista.model.Entrevista;
import com.example.WEG_Selection.entrevista.model.ResultadoEntrevista;
import com.example.WEG_Selection.entrevista.model.enums.StatusEntrevista;
import com.example.WEG_Selection.entrevista.repository.EntrevistaRepository;
import com.example.WEG_Selection.entrevista.repository.ResultadoEntrevistaRepository;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.indicacao.service.AnulacaoProcessosService;
import com.example.WEG_Selection.notificacao.service.NotificacaoService;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.model.enums.StatusOportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

/**
 * Serviço de consulta, agendamento, atualização e registro de resultado das entrevistas.
 * O agendamento notifica os envolvidos; o resultado marca a entrevista como concluída e
 * avisa o aprendiz por e-mail quando ele é aprovado ou reprovado.
 *
 * <p>O aprendiz pode ter entrevistas simultâneas em vagas diferentes (RF16-A6); quando é
 * selecionado em uma, os outros processos em aberto dele são anulados (RF16-A7).</p>
 *
 * <p>Atende RF16-A1, RF16-A2, RF16-A3, RF16-A6 e RF16-A7
 * (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Service
@RequiredArgsConstructor
public class EntrevistaService {

    private final EntrevistaRepository entrevistaRepository;
    private final ResultadoEntrevistaRepository resultadoEntrevistaRepository;
    private final IndicacaoRepository indicacaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final EntrevistaMapper entrevistaMapper;
    private final NotificacaoService notificacaoService;
    private final OportunidadeRepository oportunidadeRepository;
    private final AnulacaoProcessosService anulacaoProcessosService;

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
     * Agenda uma entrevista para a indicação informada, move a indicação de
     * {@code INDICADA} para {@code EM_ENTREVISTA} e, quando o status é {@code AGENDADA},
     * dispara a notificação de entrevista agendada.
     *
     * @param request dados da entrevista, incluindo o id da indicação
     * @return entrevista criada convertida em DTO
     * @throws RecursoNaoEncontradoException se a indicação ou o usuário agendador não existir
     * @throws RegraDeNegocioException se a indicação não estiver {@code INDICADA} ou já possuir
     *                                 entrevista (RF16-A1)
     */
    @Transactional
    public EntrevistaResponseDTO create(EntrevistaRequestDTO request) {
        Indicacao indicacao = indicacaoRepository.findById(request.indicacaoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Indicação não encontrada com id: " + request.indicacaoId()));

        if (indicacao.getStatus() != StatusIndicacao.INDICADA) {
            throw new RegraDeNegocioException("Só é possível agendar entrevista de indicação INDICADA.");
        }

        if (!entrevistaRepository.findByIndicacaoId(indicacao.getId()).isEmpty()) {
            throw new RegraDeNegocioException("Esta indicação já possui uma entrevista.");
        }

        exigirAprendizLivreParaEntrevista(indicacao);

        Usuario agendadoPor = null;
        if (request.agendadoPorId() != null) {
            agendadoPor = usuarioRepository.findById(request.agendadoPorId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com id: " + request.agendadoPorId()));
        }

        Entrevista entrevista = Entrevista.builder()
                .indicacao(indicacao)
                .agendadoPor(agendadoPor)
                .gestor(gestorDaEntrevista(request.gestor(), indicacao))
                .dataHora(request.dataHora())
                .localEntrevista(request.localEntrevista())
                .observacao(request.observacao())
                .status(request.status() != null ? request.status() : StatusEntrevista.AGENDADA)
                .build();

        if (entrevista.getStatus() != StatusEntrevista.AGENDADA) {
            throw new RegraDeNegocioException("Uma nova entrevista deve iniciar com status AGENDADA.");
        }

        indicacao.setStatus(StatusIndicacao.EM_ENTREVISTA);
        indicacaoRepository.save(indicacao);

        entrevista = entrevistaRepository.save(entrevista);

        if (entrevista.getStatus() == StatusEntrevista.AGENDADA) {
            notificacaoService.notificarEntrevistaAgendada(entrevista.getId());
        }

        return entrevistaMapper.toResponse(entrevista);
    }

    /**
     * Regra entre oportunidades para agendar uma entrevista: um aprendiz só pode ter uma
     * vaga, então quem já foi aprovado em outra oportunidade não é entrevistado de novo.
     *
     * <p>Entrevistas simultâneas em vagas diferentes são permitidas (RF16-A6): outra
     * entrevista ainda sem resultado não impede o agendamento.</p>
     *
     * @param indicacao indicação que está recebendo a entrevista
     * @throws ConflitoException se o aprendiz já foi aprovado em outra vaga (409)
     */
    private void exigirAprendizLivreParaEntrevista(Indicacao indicacao) {
        if (indicacao.getAprendiz() == null || indicacao.getAprendiz().getId() == null) {
            return;
        }
        Long aprendizId = indicacao.getAprendiz().getId();
        String nome = indicacao.getAprendiz().getNomeCompleto();

        if (indicacaoRepository.existsByAprendizIdAndStatus(aprendizId, StatusIndicacao.APROVADA)) {
            throw new ConflitoException(
                    "O aprendiz " + nome + " já foi aprovado em outra vaga e não pode ter nova entrevista.");
        }
    }

    /**
     * Atualiza os dados de agendamento (reagendamento, RF16-A2). Os estados finais são
     * registrados somente pelo fluxo de gravação do resultado.
     *
     * <p>N-13: só entrevista {@code AGENDADA} pode ser reagendada, e a indicação da
     * entrevista não pode ser trocada; antes, o {@code PUT} movia a entrevista (e o
     * resultado já registrado) para outra indicação sem nenhuma conferência.</p>
     *
     * @param id      identificador da entrevista
     * @param request dados da entrevista
     * @return entrevista atualizada convertida em DTO
     * @throws RecursoNaoEncontradoException se a entrevista, a indicação ou o usuário não existir
     * @throws RegraDeNegocioException se a entrevista não estiver {@code AGENDADA} ou se o
     *                                 corpo trocar a indicação (422)
     */
    @Transactional
    public EntrevistaResponseDTO update(Long id, EntrevistaRequestDTO request) {
        Entrevista entrevista = entrevistaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Entrevista não encontrada com id: " + id));

        if (entrevista.getStatus() != StatusEntrevista.AGENDADA) {
            throw new RegraDeNegocioException("Só é possível reagendar entrevista AGENDADA.");
        }

        Indicacao indicacao = indicacaoRepository.findById(request.indicacaoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Indicação não encontrada com id: " + request.indicacaoId()));

        if (entrevista.getIndicacao() != null && !entrevista.getIndicacao().getId().equals(indicacao.getId())) {
            throw new RegraDeNegocioException("A indicação de uma entrevista não pode ser trocada.");
        }

        Usuario agendadoPor = null;
        if (request.agendadoPorId() != null) {
            agendadoPor = usuarioRepository.findById(request.agendadoPorId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com id: " + request.agendadoPorId()));
        }

        entrevista.setIndicacao(indicacao);
        entrevista.setAgendadoPor(agendadoPor);
        entrevista.setGestor(gestorDaEntrevista(request.gestor(), indicacao));
        entrevista.setDataHora(request.dataHora());
        entrevista.setLocalEntrevista(request.localEntrevista());
        entrevista.setObservacao(request.observacao());
        if (request.status() != null && request.status() != entrevista.getStatus()) {
            throw new RegraDeNegocioException(
                    "O status APROVADO ou REPROVADO só pode ser definido pelo registro do resultado.");
        }

        entrevista = entrevistaRepository.save(entrevista);
        return entrevistaMapper.toResponse(entrevista);
    }

    /**
     * Registra o resultado da entrevista, preenchendo a data de registro, mudando seu status
     * para {@code APROVADO} ou {@code REPROVADO} e atualizando a indicação conforme RF16-A3:
     * {@code APROVADO} → {@code APROVADA}, {@code REPROVADO} → {@code REPROVADA} e
     * {@code PENDENTE} mantém a indicação como está. Com {@code APROVADO}, as outras
     * indicações em aberto do aprendiz são anuladas e as entrevistas agendadas delas
     * canceladas (RF16-A7).
     *
     * @param entrevistaId identificador da entrevista
     * @param request      resultado e observação
     * @return entrevista atualizada convertida em DTO
     * @throws RecursoNaoEncontradoException se a entrevista ou o usuário registrador não existir
     * @throws RegraDeNegocioException se o resultado não for {@code APROVADO}, {@code REPROVADO}
     *                                 ou {@code PENDENTE} (RF16-A3)
     */
    @Transactional
    public EntrevistaResponseDTO registrarResultado(Long entrevistaId, ResultadoEntrevistaRequestDTO request) {
        Entrevista entrevista = entrevistaRepository.findById(entrevistaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Entrevista não encontrada com id: " + entrevistaId));

        if (entrevista.getStatus() != StatusEntrevista.AGENDADA) {
            throw new RegraDeNegocioException("Só é possível registrar resultado em entrevista AGENDADA.");
        }

        String resultadoNormalizado = normalizarResultado(request.resultado());
        exigirIndicacaoEmEntrevista(entrevista.getIndicacao(), resultadoNormalizado);

        Usuario registradoPor = null;
        if (request.registradoPorId() != null) {
            registradoPor = usuarioRepository.findById(request.registradoPorId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com id: " + request.registradoPorId()));
        }

        ResultadoEntrevista resultado = entrevista.getResultado();
        if (resultado == null) {
            resultado = ResultadoEntrevista.builder()
                    .entrevista(entrevista)
                    .build();
        }

        resultado.setResultado(resultadoNormalizado);
        resultado.setObservacao(request.observacao());
        resultado.setRegistradoPor(registradoPor);
        resultado.setRegistradoEm(OffsetDateTime.now());

        entrevista.setResultado(resultado);
        if ("APROVADO".equals(resultadoNormalizado)) {
            entrevista.setStatus(StatusEntrevista.APROVADO);
        } else if ("REPROVADO".equals(resultadoNormalizado)) {
            entrevista.setStatus(StatusEntrevista.REPROVADO);
        }

        atualizarStatusIndicacao(entrevista.getIndicacao(), resultadoNormalizado);
        if ("APROVADO".equals(resultadoNormalizado)) {
            finalizarOportunidadeSeVagasPreenchidas(entrevista.getIndicacao());
            anulacaoProcessosService.anularOutrosProcessos(entrevista.getIndicacao(), registradoPor);
        }
        notificarResultado(entrevista.getIndicacao(), resultadoNormalizado);

        entrevista = entrevistaRepository.save(entrevista);
        return entrevistaMapper.toResponse(entrevista);
    }

    /**
     * Define quem conduz a entrevista: o nome informado no agendamento ou, sem ele, o
     * responsável cadastrado na oportunidade da indicação (gestor da fábrica).
     *
     * @param informado nome enviado na requisição, pode ser vazio
     * @param indicacao indicação da entrevista
     * @return nome do gestor, ou {@code null} se nenhum estiver disponível
     */
    private String gestorDaEntrevista(String informado, Indicacao indicacao) {
        if (informado != null && !informado.isBlank()) {
            return informado.strip();
        }
        if (indicacao == null || indicacao.getOportunidadeId() == null) {
            return null;
        }
        return oportunidadeRepository.findById(indicacao.getOportunidadeId())
                .map(Oportunidade::getResponsavelNome)
                .filter(nome -> !nome.isBlank())
                .orElse(null);
    }

    private String normalizarResultado(String resultado) {
        String normalizado = resultado == null ? "" : resultado.trim().toUpperCase();
        if (!normalizado.equals("APROVADO")
                && !normalizado.equals("REPROVADO")
                && !normalizado.equals("PENDENTE")) {
            throw new RegraDeNegocioException(
                    "Resultado inválido: use APROVADO, REPROVADO ou PENDENTE.");
        }
        return normalizado;
    }

    /**
     * Dispara o e-mail de aprovação ou de reprovação para o aprendiz. Resultado
     * {@code PENDENTE} não gera notificação.
     *
     * @param indicacao indicação avaliada
     * @param resultado resultado normalizado da entrevista
     */
    private void notificarResultado(Indicacao indicacao, String resultado) {
        if (indicacao == null || indicacao.getId() == null) {
            return;
        }

        switch (resultado) {
            case "APROVADO" -> notificacaoService.notificarAprendizAprovado(indicacao.getId());
            case "REPROVADO" -> notificacaoService.notificarAprendizReprovado(indicacao.getId());
            default -> {
            }
        }
    }

    /**
     * Finaliza a oportunidade quando o número de aprendizes aprovados alcança a quantidade
     * de vagas. Oportunidade finalizada sai da listagem padrão e só aparece ao filtrar pelo
     * status {@code FINALIZADA}.
     *
     * <p>Atende RF17-A3 (specs/005-indicacoes-entrevistas-alocacao).</p>
     *
     * @param indicacao indicação recém-aprovada
     */
    private void finalizarOportunidadeSeVagasPreenchidas(Indicacao indicacao) {
        if (indicacao == null || indicacao.getOportunidadeId() == null) {
            return;
        }

        oportunidadeRepository.findById(indicacao.getOportunidadeId()).ifPresent(oportunidade -> {
            Integer vagas = oportunidade.getQuantidadeVagas();
            if (vagas == null || vagas < 1 || oportunidade.getStatusOportunidade() == StatusOportunidade.FINALIZADA) {
                return;
            }

            long aprovados = indicacaoRepository.countByOportunidadeIdAndStatus(
                    oportunidade.getId(), StatusIndicacao.APROVADA);
            if (aprovados >= vagas) {
                oportunidade.setStatusOportunidade(StatusOportunidade.FINALIZADA);
                oportunidadeRepository.save(oportunidade);
            }
        });
    }

    /**
     * Resultado final só muda indicação que está {@code EM_ENTREVISTA} (N-13): indicação
     * retirada, cancelada ou já decidida não pode virar {@code APROVADA}/{@code REPROVADA}
     * pelo registro do resultado. {@code PENDENTE} não altera a indicação e passa direto.
     *
     * @throws RegraDeNegocioException se a indicação não estiver {@code EM_ENTREVISTA} (422)
     */
    private void exigirIndicacaoEmEntrevista(Indicacao indicacao, String resultado) {
        if ("PENDENTE".equals(resultado) || indicacao == null) {
            return;
        }
        if (indicacao.getStatus() != StatusIndicacao.EM_ENTREVISTA) {
            throw new RegraDeNegocioException(
                    "A indicação está " + indicacao.getStatus() + " e não pode receber o resultado da entrevista.");
        }
    }

    private void atualizarStatusIndicacao(Indicacao indicacao, String resultado) {
        if (indicacao == null) {
            return;
        }

        switch (resultado) {
            case "APROVADO" -> indicacao.setStatus(StatusIndicacao.APROVADA);
            case "REPROVADO" -> indicacao.setStatus(StatusIndicacao.REPROVADA);
            default -> {
            }
        }

        indicacaoRepository.save(indicacao);
    }
}
