package com.example.WEG_Selection.indicacao.service;

import com.example.WEG_Selection.alocacao.repository.AlocacaoRepository;
import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.model.enums.StatusAprendiz;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.compartilhado.exception.ConflitoException;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RegraDeNegocioException;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.curso.repository.CursoRepository;
import com.example.WEG_Selection.entrevista.dto.EntrevistaRequestDTO;
import com.example.WEG_Selection.entrevista.dto.ResultadoEntrevistaRequestDTO;
import com.example.WEG_Selection.entrevista.repository.EntrevistaRepository;
import com.example.WEG_Selection.entrevista.repository.ResultadoEntrevistaRepository;
import com.example.WEG_Selection.entrevista.service.EntrevistaService;
import com.example.WEG_Selection.indicacao.dto.CriarAlocacaoRequestDTO;
import com.example.WEG_Selection.indicacao.dto.IndicacaoBatchRequestDTO;
import com.example.WEG_Selection.indicacao.dto.IndicacaoRequestDTO;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.dto.OportunidadeRequestDTO;
import com.example.WEG_Selection.oportunidade.model.enums.TurnoOportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.oportunidade.service.OportunidadeService;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.repository.TurmaRepository;
import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.unidade.repository.UnidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import com.example.WEG_Selection.notificacao.service.NotificacaoService;
import org.aopalliance.intercept.MethodInterceptor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.aprendizElegivel;
import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.curso;
import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.indicacao;
import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.oportunidadeAberta;
import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.turma;
import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.unidade;
import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.usuario;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Integração da regra de negócio principal (indicação → alocação, spec 005) com o banco
 * H2 do perfil {@code test}: integridade transacional ({@code @Transactional}) e
 * comportamento sob requisições simultâneas.
 *
 * <p><b>Como a concorrência é reproduzida de forma determinística:</b> uma configuração de
 * teste envolve os repositórios num proxy que, quando há uma barreira armada, segura cada
 * thread logo após a consulta {@code existsBy...()}. Assim as duas requisições fazem a
 * verificação ANTES de qualquer uma gravar — exatamente a janela "verifica e depois grava"
 * (check-then-act) que existe no {@code IndicacaoService}. O log de transações do
 * {@code JpaTransactionManager} fica em DEBUG para servir de evidência.</p>
 */
@SpringBootTest(properties = "logging.level.org.springframework.orm.jpa.JpaTransactionManager=DEBUG")
@ActiveProfiles("test")
@DisplayName("IndicacaoService · integração, @Transactional e concorrência")
class IndicacaoServiceIntegrationTest {

    /** Barreira compartilhada entre as threads; nula = proxy não interfere. */
    private static final AtomicReference<CyclicBarrier> BARREIRA = new AtomicReference<>();

    @TestConfiguration
    static class SincronizadorDeVerificacoes {

        @Bean
        static BeanPostProcessor segurarThreadsAposExists() {
            return new BeanPostProcessor() {
                @Override
                public Object postProcessAfterInitialization(Object bean, String nome) {
                    if (!(bean instanceof IndicacaoRepository) && !(bean instanceof AlocacaoRepository)) {
                        return bean;
                    }
                    ProxyFactory fabrica = new ProxyFactory(bean);
                    fabrica.addAdvice((MethodInterceptor) invocacao -> {
                        Object resultado = invocacao.proceed();
                        CyclicBarrier barreira = BARREIRA.get();
                        if (barreira != null && invocacao.getMethod().getName().startsWith("existsBy")) {
                            barreira.await(10, TimeUnit.SECONDS);
                        }
                        return resultado;
                    });
                    return fabrica.getProxy();
                }
            };
        }
    }

    @Autowired private IndicacaoService indicacaoService;
    @Autowired private OportunidadeService oportunidadeService;
    @Autowired private EntrevistaService entrevistaService;
    @Autowired private IndicacaoRepository indicacaoRepository;
    @Autowired private AlocacaoRepository alocacaoRepository;
    @Autowired private OportunidadeRepository oportunidadeRepository;
    @Autowired private AprendizRepository aprendizRepository;
    @Autowired private TurmaRepository turmaRepository;
    @Autowired private CursoRepository cursoRepository;
    @Autowired private UnidadeRepository unidadeRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private EntrevistaRepository entrevistaRepository;
    @Autowired private ResultadoEntrevistaRepository resultadoEntrevistaRepository;
    @Autowired private JdbcTemplate jdbcTemplate;
    @MockitoBean private NotificacaoService notificacaoService;

    private Usuario coordenador;
    private Aprendiz aprendiz;
    private Oportunidade oportunidade;

    @BeforeEach
    void prepararMassaFicticia() {
        Unidade unidade = unidadeRepository.save(unidade());
        Curso curso = cursoRepository.save(curso());
        coordenador = usuarioRepository.save(usuario("coord-trx", Role.COORDENADOR, unidade));
        Turma turma = turmaRepository.save(turma("TRX-2026", curso, unidade, coordenador));
        aprendiz = aprendizRepository.save(aprendizElegivel("FIC-TRX-01", turma));
        oportunidade = oportunidadeRepository.save(oportunidadeAberta());
    }

    @AfterEach
    void limparBanco() {
        BARREIRA.set(null);
        SecurityContextHolder.clearContext();
        resultadoEntrevistaRepository.deleteAllInBatch();
        entrevistaRepository.deleteAllInBatch();
        alocacaoRepository.deleteAllInBatch();
        indicacaoRepository.deleteAllInBatch();
        oportunidadeRepository.deleteAllInBatch();
        aprendizRepository.deleteAllInBatch();
        turmaRepository.deleteAllInBatch();
        usuarioRepository.deleteAllInBatch();
        cursoRepository.deleteAllInBatch();
        unidadeRepository.deleteAllInBatch();
    }

    /** Autentica o coordenador na thread atual, como o filtro JWT faz em produção. */
    private void autenticarCoordenador() {
        autenticarComo(coordenador, "INDICACAO_CRIAR");
    }

    private void autenticarComo(Usuario usuario, String permissao) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                usuario, null, List.of(new SimpleGrantedAuthority(permissao))));
    }

    /**
     * Dispara a mesma tarefa em {@code quantidade} threads, todas passando pela barreira
     * depois do {@code exists...()}, e devolve as exceções lançadas.
     */
    private List<Throwable> executarSimultaneamente(int quantidade, Callable<?> tarefa) throws Exception {
        BARREIRA.set(new CyclicBarrier(quantidade));
        ExecutorService executor = Executors.newFixedThreadPool(quantidade);
        try {
            List<Future<?>> execucoes = new ArrayList<>();
            for (int i = 0; i < quantidade; i++) {
                execucoes.add(executor.submit(tarefa));
            }
            List<Throwable> falhas = new ArrayList<>();
            for (Future<?> execucao : execucoes) {
                try {
                    execucao.get(30, TimeUnit.SECONDS);
                } catch (ExecutionException falha) {
                    falhas.add(falha.getCause());
                }
            }
            return falhas;
        } finally {
            BARREIRA.set(null);
            executor.shutdownNow();
        }
    }

    private List<Indicacao> indicacoesDaOportunidade() {
        return indicacaoRepository.findByOportunidadeId(oportunidade.getId());
    }

    @Test
    @DisplayName("RF08-A1 · RF14-A1 · RF16-A1/A3 · RF17-A1 · RF21-A1 · fluxo oportunidade até alocação")
    void rf08_rf14_rf16_rf17_rf21_fluxo_completo_da_oportunidade_a_alocacao() {
        Usuario autor = usuarioRepository.save(usuario("autor-fluxo", Role.AUTOR_PROCESSO,
                coordenador.getUnidade()));
        autenticarComo(autor, "OPORTUNIDADE_CRIAR");

        var criada = oportunidadeService.create(new OportunidadeRequestDTO(
                "Oportunidade fictícia do fluxo", "Vaga criada para teste integrado.", 1,
                "Tecnologia", "Unidade fictícia", TurnoOportunidade.PRIMEIRO_TURNO,
                LocalDate.now(), LocalDate.now().plusDays(30), null, null, null, List.of(), null, null));
        assertThat(criada.id()).isNotNull();

        autenticarCoordenador();
        var indicacaoCriada = indicacaoService.criarIndicacao(
                new IndicacaoRequestDTO(criada.id(), aprendiz.getId()));
        assertThat(indicacaoCriada.status()).isEqualTo(StatusIndicacao.INDICADA);

        var entrevistaAgendada = entrevistaService.create(new EntrevistaRequestDTO(
                indicacaoCriada.id(), coordenador.getId(), OffsetDateTime.now().plusDays(1),
                "Sala fictícia 1", null, "Entrevista de teste integrado", null));
        assertThat(entrevistaAgendada.id()).isNotNull();
        assertThat(entrevistaAgendada.status().name()).isEqualTo("AGENDADA");
        assertThat(indicacaoRepository.findById(indicacaoCriada.id()).orElseThrow().getStatus())
                .isEqualTo(StatusIndicacao.EM_ENTREVISTA);

        entrevistaService.registrarResultado(entrevistaAgendada.id(),
                new ResultadoEntrevistaRequestDTO("APROVADO", "Aprovado no cenário fictício.", coordenador.getId()));
        assertThat(indicacaoRepository.findById(indicacaoCriada.id()).orElseThrow().getStatus())
                .isEqualTo(StatusIndicacao.APROVADA);

        var alocacao = indicacaoService.alocar(indicacaoCriada.id(),
                new CriarAlocacaoRequestDTO("Setor fictício", LocalDate.now().plusDays(2), null, null));
        assertThat(alocacao.status()).isEqualTo(com.example.WEG_Selection.alocacao.model.enums.StatusAlocacao.ATIVA);
        assertThat(alocacaoRepository.existsByIndicacaoId(indicacaoCriada.id())).isTrue();
        List<String> eventosHistorico = jdbcTemplate.query(
                "SELECT evento FROM historico_processo WHERE entidade_tipo = ? AND entidade_id = ?",
                (rs, row) -> rs.getString("evento"), "INDICACAO", indicacaoCriada.id());
        assertThat(eventosHistorico).contains("INDICACAO_CRIADA", "ALOCACAO_CRIADA");
    }

    @Test
    @DisplayName("CT-TRX-01 · indicação válida persiste com status INDICADA e score do momento (RF14-A1/A8)")
    void devePersistirIndicacaoValida() {
        autenticarCoordenador();

        var resposta = indicacaoService.criarIndicacao(new IndicacaoRequestDTO(oportunidade.getId(), aprendiz.getId()));

        assertThat(resposta.status()).isEqualTo(StatusIndicacao.INDICADA);
        assertThat(indicacoesDaOportunidade()).singleElement()
                .satisfies(indicacao -> assertThat(indicacao.getRankingScore()).isEqualByComparingTo("8.50"));
    }

    @Test
    @DisplayName("CT-TRX-02 · indicação repetida em sequência é rejeitada e não duplica (RF14-A3)")
    void deveRejeitarIndicacaoRepetidaEmSequencia() {
        autenticarCoordenador();
        IndicacaoRequestDTO pedido = new IndicacaoRequestDTO(oportunidade.getId(), aprendiz.getId());
        indicacaoService.criarIndicacao(pedido);

        assertThatThrownBy(() -> indicacaoService.criarIndicacao(pedido)).isInstanceOf(RuntimeException.class);
        assertThat(indicacoesDaOportunidade()).hasSize(1);
    }

    @Test
    @DisplayName("CT-TRX-03 · lote com aprendiz inexistente faz rollback de TODO o lote (@Transactional)")
    void deveDesfazerLoteInteiroQuandoUmAprendizNaoExistir() {
        autenticarCoordenador();
        IndicacaoBatchRequestDTO lote = new IndicacaoBatchRequestDTO(oportunidade.getId(), List.of(aprendiz.getId(), 999_999L));

        assertThatThrownBy(() -> indicacaoService.criarIndicacoesEmLote(lote))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        assertThat(indicacoesDaOportunidade())
                .as("a 1ª indicação do lote foi gravada antes da falha e deve ter sido desfeita")
                .isEmpty();
    }

    @Test
    @DisplayName("CT-TRX-04 · alocação de indicação não aprovada é barrada e nada é gravado (RF17-A1)")
    void naoDeveAlocarIndicacaoNaoAprovada() {
        Indicacao indicada = indicacaoRepository.save(
                indicacao(oportunidade.getId(), aprendiz, coordenador, StatusIndicacao.INDICADA));

        assertThatThrownBy(() -> indicacaoService.alocar(indicada.getId(),
                new CriarAlocacaoRequestDTO("Manutenção", LocalDate.now(), null, null)))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThat(alocacaoRepository.existsByIndicacaoId(indicada.getId())).isFalse();
    }

    @Test
    @DisplayName("CT-TRX-05 · [NC-04] 2 indicações SIMULTÂNEAS do mesmo aprendiz → só 1 gravada, a outra rejeitada")
    void deveGravarApenasUmaIndicacaoQuandoRequisicoesForemSimultaneas() throws Exception {
        IndicacaoRequestDTO pedido = new IndicacaoRequestDTO(oportunidade.getId(), aprendiz.getId());

        List<Throwable> falhas = executarSimultaneamente(2, () -> {
            autenticarCoordenador();
            try {
                return indicacaoService.criarIndicacao(pedido);
            } finally {
                SecurityContextHolder.clearContext();
            }
        });

        assertThat(indicacoesDaOportunidade())
                .as("indicações gravadas para o mesmo aprendiz na mesma oportunidade")
                .extracting(Indicacao::getId)
                .hasSize(1);
        assertThat(falhas).as("requisições rejeitadas").hasSize(1);
    }

    @Test
    @DisplayName("CT-TRX-06 · [NC-05] 2 alocações SIMULTÂNEAS da mesma indicação aprovada → só 1 gravada")
    void deveGravarApenasUmaAlocacaoQuandoRequisicoesForemSimultaneas() throws Exception {
        Indicacao aprovada = indicacaoRepository.save(
                indicacao(oportunidade.getId(), aprendiz, coordenador, StatusIndicacao.APROVADA));
        CriarAlocacaoRequestDTO pedido = new CriarAlocacaoRequestDTO("Manutenção Elétrica", LocalDate.now().plusDays(10), null, null);

        List<Throwable> falhas = executarSimultaneamente(2, () -> {
            autenticarCoordenador();
            try {
                return indicacaoService.alocar(aprovada.getId(), pedido);
            } finally {
                SecurityContextHolder.clearContext();
            }
        });

        assertThat(alocacaoRepository.findAll())
                .as("alocações gravadas para a mesma indicação")
                .filteredOn(alocacao -> alocacao.getIndicacao().getId().equals(aprovada.getId()))
                .hasSize(1);
        assertThat(falhas).as("requisições rejeitadas").hasSize(1);
    }

    @Test
    @DisplayName("CT-TRX-07 · [NC-06] indicação repetida → ConflitoException (409), não regra de negócio (422) (RF14-A3)")
    void deveSinalizarConflitoQuandoIndicacaoForRepetida() {
        autenticarCoordenador();
        IndicacaoRequestDTO pedido = new IndicacaoRequestDTO(oportunidade.getId(), aprendiz.getId());
        indicacaoService.criarIndicacao(pedido);

        assertThatThrownBy(() -> indicacaoService.criarIndicacao(pedido)).isInstanceOf(ConflitoException.class);
    }

    @Test
    @DisplayName("CT-TRX-08 · [NC-06] indicação para oportunidade inexistente → RecursoNaoEncontrado (404) (RF14-A6)")
    void deveRejeitarIndicacaoParaOportunidadeInexistente() {
        autenticarCoordenador();

        assertThatThrownBy(() -> indicacaoService.criarIndicacao(new IndicacaoRequestDTO(987_654L, aprendiz.getId())))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    @DisplayName("CT-TRX-09 · aprendiz INATIVO não pode ser indicado → 422 e nada é gravado (RF14-A4, N-09)")
    void naoDeveIndicarAprendizInativo() {
        // Dado
        aprendiz.setStatus(StatusAprendiz.INATIVO);
        aprendizRepository.save(aprendiz);
        autenticarCoordenador();

        // Quando / Então
        assertThatThrownBy(() -> indicacaoService.criarIndicacao(new IndicacaoRequestDTO(oportunidade.getId(), aprendiz.getId())))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("não está ativo");
        assertThat(indicacoesDaOportunidade()).isEmpty();
    }
}
