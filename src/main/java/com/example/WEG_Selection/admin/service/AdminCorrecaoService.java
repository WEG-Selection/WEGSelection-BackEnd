package com.example.WEG_Selection.admin.service;

import com.example.WEG_Selection.admin.dto.CorrecaoResponseDTO;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RegraDeNegocioException;
import com.example.WEG_Selection.compartilhado.historico.model.Historico;
import com.example.WEG_Selection.compartilhado.historico.repository.HistoricoRepository;
import com.example.WEG_Selection.compartilhado.historico.service.HistoricoService;
import com.example.WEG_Selection.entrevista.model.Entrevista;
import com.example.WEG_Selection.entrevista.model.ResultadoEntrevista;
import com.example.WEG_Selection.entrevista.model.enums.StatusEntrevista;
import com.example.WEG_Selection.entrevista.repository.EntrevistaRepository;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.indicacao.service.AnulacaoProcessosService;
import com.example.WEG_Selection.notificacao.service.NotificacaoService;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.model.enums.StatusOportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Correções feitas pelo administrador quando outro perfil registrou algo por engano.
 *
 * <p>O administrador não faz o trabalho dos outros perfis: ele só desfaz ou corrige o que já
 * foi registrado. Toda correção exige um motivo e grava histórico (constituição, regra 5).</p>
 *
 * <ul>
 *   <li><strong>Corrigir o resultado da entrevista</strong> (RF23-A1 a RF23-A5): troca entre
 *   {@code APROVADO}, {@code REPROVADO} e {@code PENDENTE} (volta a entrevista para
 *   {@code AGENDADA}). Ao tirar uma seleção, devolve as indicações que tinham sido anuladas
 *   por ela (RF16-A7) e reabre a oportunidade se ela tinha sido finalizada por vagas
 *   preenchidas. Ao virar seleção, aplica as mesmas regras do registro normal.</li>
 *   <li><strong>Desfazer a indicação</strong> (RF23-A6): indicação {@code INDICADA} ou
 *   {@code EM_ENTREVISTA} vai para {@code RETIRADA} e as entrevistas agendadas dela são
 *   canceladas.</li>
 * </ul>
 *
 * <p>Atende RF23 (specs/009-correcoes-do-administrador).</p>
 */
@Service
@RequiredArgsConstructor
public class AdminCorrecaoService {

    /** Motivo gravado no histórico das correções. */
    public static final String MOTIVO_CORRECAO = "CORRECAO_ADMINISTRADOR";

    /** Tamanho máximo da observação da indicação (coluna varchar(255)). */
    private static final int MAX_OBSERVACAO = 255;

    private final EntrevistaRepository entrevistaRepository;
    private final IndicacaoRepository indicacaoRepository;
    private final OportunidadeRepository oportunidadeRepository;
    private final HistoricoRepository historicoRepository;
    private final HistoricoService historicoService;
    private final AnulacaoProcessosService anulacaoProcessosService;
    private final NotificacaoService notificacaoService;

    /**
     * Corrige o resultado de uma entrevista que já foi decidida.
     *
     * @param entrevistaId      entrevista com resultado registrado
     * @param resultado         novo resultado: {@code APROVADO}, {@code REPROVADO} ou {@code PENDENTE}
     * @param motivo            por que o resultado está sendo corrigido (obrigatório)
     * @param notificarAprendiz se {@code true}, envia ao aprendiz o e-mail do novo resultado
     * @param usuario           administrador autenticado
     * @return o que mudou
     * @throws RecursoNaoEncontradoException se a entrevista não existir (404)
     * @throws RegraDeNegocioException       se a correção não for permitida (422)
     */
    @Transactional
    public CorrecaoResponseDTO corrigirResultadoEntrevista(Long entrevistaId, String resultado, String motivo,
                                                           boolean notificarAprendiz, Usuario usuario) {
        Entrevista entrevista = entrevistaRepository.findById(entrevistaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Entrevista não encontrada com id: " + entrevistaId));

        StatusEntrevista atual = entrevista.getStatus();
        if (atual != StatusEntrevista.APROVADO && atual != StatusEntrevista.REPROVADO) {
            throw new RegraDeNegocioException("Só é possível corrigir entrevista que já tem resultado "
                    + "(APROVADO ou REPROVADO). Esta está " + atual + ".");
        }

        String novo = normalizarResultado(resultado);
        if (novo.equals(atual.name())) {
            throw new RegraDeNegocioException("O resultado desta entrevista já é " + novo + ".");
        }

        Indicacao indicacao = entrevista.getIndicacao();
        if (indicacao == null || indicacao.getId() == null) {
            throw new RegraDeNegocioException("Entrevista sem indicação vinculada: não é possível corrigir.");
        }
        String motivoLimpo = limparMotivo(motivo);

        if ("APROVADO".equals(novo)) {
            exigirQuePodeSerSelecionado(indicacao);
        }

        StatusIndicacao indicacaoAnterior = indicacao.getStatus();
        List<Long> restauradas = atual == StatusEntrevista.APROVADO
                ? restaurarProcessosAnulados(indicacao, usuario)
                : List.of();

        aplicarResultado(entrevista, indicacao, novo, motivoLimpo, usuario);
        indicacaoRepository.save(indicacao);
        entrevistaRepository.save(entrevista);

        Long oportunidadeReaberta = null;
        List<Long> anuladas = List.of();
        if (atual == StatusEntrevista.APROVADO) {
            oportunidadeReaberta = reabrirOportunidadeSeLiberouVaga(indicacao);
        }
        if ("APROVADO".equals(novo)) {
            finalizarOportunidadeSeVagasPreenchidas(indicacao);
            anuladas = anulacaoProcessosService.anularOutrosProcessos(indicacao, usuario);
        }

        Map<String, Object> dados = new HashMap<>();
        dados.put("motivo", MOTIVO_CORRECAO);
        dados.put("justificativa", motivoLimpo);
        dados.put("indicacaoId", indicacao.getId());
        dados.put("indicacoesRestauradas", restauradas);
        dados.put("indicacoesAnuladas", anuladas);
        if (oportunidadeReaberta != null) {
            dados.put("oportunidadeReaberta", oportunidadeReaberta);
        }
        historicoService.registrar("ENTREVISTA", entrevista.getId(), "RESULTADO_CORRIGIDO", usuario,
                atual.name(), entrevista.getStatus().name(), dados);
        registrarMudancaIndicacao(indicacao, indicacaoAnterior, usuario, motivoLimpo);

        boolean notificado = false;
        if (notificarAprendiz && !"PENDENTE".equals(novo)) {
            if ("APROVADO".equals(novo)) {
                notificacaoService.notificarAprendizAprovado(indicacao.getId());
            } else {
                notificacaoService.notificarAprendizReprovado(indicacao.getId());
            }
            notificado = true;
        }

        return new CorrecaoResponseDTO("ENTREVISTA", entrevista.getId(), atual.name(),
                entrevista.getStatus().name(), indicacao.getId(), indicacao.getStatus().name(),
                restauradas, anuladas, List.of(), oportunidadeReaberta, notificado);
    }

    /**
     * Desfaz uma indicação feita por engano: ela vai para {@code RETIRADA} e as entrevistas
     * agendadas dela são canceladas. Indicação com resultado precisa ter o resultado corrigido
     * antes.
     *
     * @param indicacaoId indicação a desfazer
     * @param motivo      por que está sendo desfeita (obrigatório)
     * @param usuario     administrador autenticado
     * @return o que mudou
     * @throws RecursoNaoEncontradoException se a indicação não existir (404)
     * @throws RegraDeNegocioException       se a indicação não estiver em aberto (422)
     */
    @Transactional
    public CorrecaoResponseDTO desfazerIndicacao(Long indicacaoId, String motivo, Usuario usuario) {
        Indicacao indicacao = indicacaoRepository.findById(indicacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Indicação não encontrada com id: " + indicacaoId));

        StatusIndicacao anterior = indicacao.getStatus();
        if (anterior == StatusIndicacao.APROVADA || anterior == StatusIndicacao.REPROVADA) {
            throw new RegraDeNegocioException("A indicação já tem resultado (" + anterior + "). "
                    + "Corrija o resultado da entrevista para PENDENTE antes de desfazer a indicação.");
        }
        if (anterior == StatusIndicacao.RETIRADA) {
            throw new RegraDeNegocioException("A indicação já está RETIRADA.");
        }
        String motivoLimpo = limparMotivo(motivo);

        List<Long> canceladas = new ArrayList<>();
        for (Entrevista entrevista : entrevistaRepository.findByIndicacaoId(indicacao.getId())) {
            if (entrevista.getStatus() == StatusEntrevista.AGENDADA) {
                entrevista.setStatus(StatusEntrevista.CANCELADA);
                entrevistaRepository.save(entrevista);
                canceladas.add(entrevista.getId());
            }
        }

        indicacao.setStatus(StatusIndicacao.RETIRADA);
        indicacao.setObservacao(limitar("Desfeita pelo administrador: " + motivoLimpo));
        indicacaoRepository.save(indicacao);

        Map<String, Object> dados = new HashMap<>();
        dados.put("motivo", MOTIVO_CORRECAO);
        dados.put("justificativa", motivoLimpo);
        dados.put("entrevistasCanceladas", canceladas);
        historicoService.registrar("INDICACAO", indicacao.getId(), "STATUS_ALTERADO", usuario,
                anterior == null ? null : anterior.name(), StatusIndicacao.RETIRADA.name(), dados);
        if (indicacao.getAprendiz() != null && indicacao.getAprendiz().getId() != null) {
            historicoService.registrar("APRENDIZ", indicacao.getAprendiz().getId(), "INDICACAO_STATUS_ALTERADO",
                    usuario, anterior == null ? null : anterior.name(), StatusIndicacao.RETIRADA.name(),
                    Map.of("indicacaoId", indicacao.getId(), "motivo", MOTIVO_CORRECAO));
        }

        return new CorrecaoResponseDTO("INDICACAO", indicacao.getId(),
                anterior == null ? null : anterior.name(), StatusIndicacao.RETIRADA.name(),
                indicacao.getId(), StatusIndicacao.RETIRADA.name(),
                List.of(), List.of(), canceladas, null, false);
    }

    private void aplicarResultado(Entrevista entrevista, Indicacao indicacao, String novo, String motivo,
                                  Usuario usuario) {
        switch (novo) {
            case "APROVADO" -> {
                entrevista.setStatus(StatusEntrevista.APROVADO);
                indicacao.setStatus(StatusIndicacao.APROVADA);
            }
            case "REPROVADO" -> {
                entrevista.setStatus(StatusEntrevista.REPROVADO);
                indicacao.setStatus(StatusIndicacao.REPROVADA);
            }
            default -> {
                entrevista.setStatus(StatusEntrevista.AGENDADA);
                indicacao.setStatus(StatusIndicacao.EM_ENTREVISTA);
                entrevista.setResultado(null);
                return;
            }
        }

        ResultadoEntrevista registro = entrevista.getResultado();
        if (registro == null) {
            registro = ResultadoEntrevista.builder().entrevista(entrevista).build();
            entrevista.setResultado(registro);
        }
        registro.setResultado(novo);
        registro.setObservacao("Corrigido pelo administrador: " + motivo);
        registro.setRegistradoPor(usuario);
        registro.setRegistradoEm(OffsetDateTime.now());
    }

    /**
     * Mesmas travas do registro normal: o aprendiz não pode estar selecionado em outra vaga,
     * e a oportunidade precisa estar aberta ou ter vaga sobrando.
     */
    private void exigirQuePodeSerSelecionado(Indicacao indicacao) {
        Long aprendizId = indicacao.getAprendiz() == null ? null : indicacao.getAprendiz().getId();
        if (aprendizId != null && indicacaoRepository.existsByAprendizIdAndStatusAndIdNot(
                aprendizId, StatusIndicacao.APROVADA, indicacao.getId())) {
            throw new RegraDeNegocioException("O aprendiz já está selecionado em outra vaga. "
                    + "Corrija aquele resultado primeiro.");
        }
        if (indicacao.getOportunidadeId() == null) {
            return;
        }
        oportunidadeRepository.findById(indicacao.getOportunidadeId()).ifPresent(oportunidade -> {
            if (oportunidade.getStatusOportunidade() == StatusOportunidade.CANCELADA) {
                throw new RegraDeNegocioException("A oportunidade foi cancelada: não é possível selecionar o aprendiz.");
            }
            Integer vagas = oportunidade.getQuantidadeVagas();
            if (vagas != null && vagas > 0 && indicacaoRepository.countByOportunidadeIdAndStatus(
                    oportunidade.getId(), StatusIndicacao.APROVADA) >= vagas) {
                throw new RegraDeNegocioException("Todas as vagas desta oportunidade já estão preenchidas.");
            }
        });
    }

    /**
     * Devolve as indicações que foram anuladas automaticamente quando esta indicação virou
     * seleção (RF16-A7). Só restaura as que não mudaram depois da anulação e cuja oportunidade
     * continua aberta; as entrevistas canceladas naquele momento voltam para {@code AGENDADA}.
     *
     * @param selecionada indicação que deixa de ser seleção
     * @param usuario     administrador
     * @return ids das indicações restauradas
     */
    private List<Long> restaurarProcessosAnulados(Indicacao selecionada, Usuario usuario) {
        if (selecionada.getAprendiz() == null || selecionada.getAprendiz().getId() == null) {
            return List.of();
        }
        List<Long> restauradas = new ArrayList<>();
        for (Indicacao outra : indicacaoRepository.findByAprendizId(selecionada.getAprendiz().getId())) {
            if (Objects.equals(outra.getId(), selecionada.getId()) || outra.getStatus() != StatusIndicacao.RETIRADA) {
                continue;
            }
            Optional<Historico> anulacao = ultimaMudancaDeStatus(outra.getId())
                    .filter(h -> foiAnuladaPor(h, selecionada.getId()));
            if (anulacao.isEmpty() || !oportunidadeAberta(outra.getOportunidadeId())) {
                continue;
            }

            StatusIndicacao statusAnterior = statusIndicacao(anulacao.get().getStatusAnterior());
            if (statusAnterior == null) {
                continue;
            }
            List<Long> reagendadas = reagendarEntrevistas(anulacao.get().getDados());

            outra.setStatus(statusAnterior);
            outra.setObservacao(limitar("Restaurada: o administrador corrigiu a seleção da indicação "
                    + selecionada.getId() + "."));
            indicacaoRepository.save(outra);

            Map<String, Object> dados = new HashMap<>();
            dados.put("motivo", MOTIVO_CORRECAO);
            dados.put("indicacaoCorrigidaId", selecionada.getId());
            dados.put("entrevistasReagendadas", reagendadas);
            historicoService.registrar("INDICACAO", outra.getId(), "STATUS_ALTERADO", usuario,
                    StatusIndicacao.RETIRADA.name(), statusAnterior.name(), dados);
            historicoService.registrar("APRENDIZ", selecionada.getAprendiz().getId(), "INDICACAO_STATUS_ALTERADO",
                    usuario, StatusIndicacao.RETIRADA.name(), statusAnterior.name(),
                    Map.of("indicacaoId", outra.getId(), "motivo", MOTIVO_CORRECAO));
            restauradas.add(outra.getId());
        }
        return restauradas;
    }

    private Optional<Historico> ultimaMudancaDeStatus(Long indicacaoId) {
        return historicoRepository.findByEntidadeTipoAndEntidadeIdOrderByCriadoEmDescIdDesc("INDICACAO", indicacaoId)
                .stream()
                .filter(h -> "STATUS_ALTERADO".equals(h.getEvento()))
                .findFirst();
    }

    private static boolean foiAnuladaPor(Historico historico, Long selecionadaId) {
        Map<String, Object> dados = historico.getDados();
        return dados != null
                && AnulacaoProcessosService.MOTIVO.equals(dados.get("motivo"))
                && Objects.equals(selecionadaId, comoLong(dados.get("indicacaoSelecionadaId")));
    }

    private boolean oportunidadeAberta(Long oportunidadeId) {
        if (oportunidadeId == null) {
            return false;
        }
        return oportunidadeRepository.findById(oportunidadeId)
                .map(o -> o.getStatusOportunidade() == StatusOportunidade.ABERTA)
                .orElse(false);
    }

    private List<Long> reagendarEntrevistas(Map<String, Object> dados) {
        List<Long> reagendadas = new ArrayList<>();
        Object ids = dados == null ? null : dados.get("entrevistasCanceladas");
        if (!(ids instanceof List<?> lista)) {
            return reagendadas;
        }
        for (Object valor : lista) {
            Long id = comoLong(valor);
            if (id == null) {
                continue;
            }
            entrevistaRepository.findById(id).ifPresent(entrevista -> {
                if (entrevista.getStatus() == StatusEntrevista.CANCELADA) {
                    entrevista.setStatus(StatusEntrevista.AGENDADA);
                    entrevistaRepository.save(entrevista);
                    reagendadas.add(entrevista.getId());
                }
            });
        }
        return reagendadas;
    }

    /**
     * Volta a oportunidade para {@code ABERTA} quando ela estava {@code FINALIZADA} e, sem esta
     * seleção, deixou de ter todas as vagas preenchidas.
     *
     * @return id da oportunidade reaberta, ou {@code null}
     */
    private Long reabrirOportunidadeSeLiberouVaga(Indicacao indicacao) {
        if (indicacao.getOportunidadeId() == null) {
            return null;
        }
        Optional<Oportunidade> encontrada = oportunidadeRepository.findById(indicacao.getOportunidadeId());
        if (encontrada.isEmpty()) {
            return null;
        }
        Oportunidade oportunidade = encontrada.get();
        Integer vagas = oportunidade.getQuantidadeVagas();
        if (oportunidade.getStatusOportunidade() != StatusOportunidade.FINALIZADA || vagas == null || vagas < 1) {
            return null;
        }
        long aprovados = indicacaoRepository.countByOportunidadeIdAndStatus(oportunidade.getId(), StatusIndicacao.APROVADA);
        if (aprovados >= vagas) {
            return null;
        }
        oportunidade.setStatusOportunidade(StatusOportunidade.ABERTA);
        oportunidadeRepository.save(oportunidade);
        return oportunidade.getId();
    }

    private void finalizarOportunidadeSeVagasPreenchidas(Indicacao indicacao) {
        if (indicacao.getOportunidadeId() == null) {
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

    private void registrarMudancaIndicacao(Indicacao indicacao, StatusIndicacao anterior, Usuario usuario,
                                           String motivo) {
        if (anterior == indicacao.getStatus()) {
            return;
        }
        String de = anterior == null ? null : anterior.name();
        String para = indicacao.getStatus().name();
        historicoService.registrar("INDICACAO", indicacao.getId(), "STATUS_ALTERADO", usuario, de, para,
                Map.of("motivo", MOTIVO_CORRECAO, "justificativa", motivo));
        if (indicacao.getAprendiz() != null && indicacao.getAprendiz().getId() != null) {
            historicoService.registrar("APRENDIZ", indicacao.getAprendiz().getId(), "INDICACAO_STATUS_ALTERADO",
                    usuario, de, para, Map.of("indicacaoId", indicacao.getId(), "motivo", MOTIVO_CORRECAO));
        }
    }

    private static String normalizarResultado(String resultado) {
        String normalizado = resultado == null ? "" : resultado.strip().toUpperCase(Locale.ROOT);
        if (!normalizado.equals("APROVADO") && !normalizado.equals("REPROVADO") && !normalizado.equals("PENDENTE")) {
            throw new RegraDeNegocioException("Resultado inválido: use APROVADO, REPROVADO ou PENDENTE.");
        }
        return normalizado;
    }

    private static String limparMotivo(String motivo) {
        String limpo = motivo == null ? "" : motivo.strip();
        if (limpo.isEmpty()) {
            throw new RegraDeNegocioException("Informe o motivo da correção.");
        }
        return limpo;
    }

    private static String limitar(String texto) {
        return texto.length() <= MAX_OBSERVACAO ? texto : texto.substring(0, MAX_OBSERVACAO);
    }

    private static StatusIndicacao statusIndicacao(String nome) {
        if (nome == null) {
            return null;
        }
        try {
            return StatusIndicacao.valueOf(nome);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static Long comoLong(Object valor) {
        if (valor instanceof Number numero) {
            return numero.longValue();
        }
        if (valor instanceof String texto) {
            try {
                return Long.valueOf(texto.strip());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }
}
