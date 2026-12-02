package com.example.WEG_Selection.entrevista.service;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.curso.repository.CursoRepository;
import com.example.WEG_Selection.entrevista.dto.ResultadoEntrevistaRequestDTO;
import com.example.WEG_Selection.entrevista.model.Entrevista;
import com.example.WEG_Selection.entrevista.model.enums.StatusEntrevista;
import com.example.WEG_Selection.entrevista.repository.EntrevistaRepository;
import com.example.WEG_Selection.entrevista.repository.ResultadoEntrevistaRepository;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.repository.TurmaRepository;
import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.unidade.repository.UnidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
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
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.List;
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
import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.turma;
import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.unidade;
import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.usuario;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Concorrência no registro do resultado de uma entrevista (RF16-A4). Uma barreira segura
 * as duas threads logo após a leitura da entrevista, para que ambas leiam o estado antes
 * de qualquer gravação.
 */
@SpringBootTest
@ActiveProfiles("test")
@DisplayName("EntrevistaService · concorrência")
class EntrevistaConcorrenciaIntegrationTest {

    private static final AtomicReference<CyclicBarrier> BARREIRA = new AtomicReference<>();

    @TestConfiguration
    static class SincronizadorDeLeituras {

        @Bean
        static BeanPostProcessor segurarThreadsAposLeitura() {
            return new BeanPostProcessor() {
                @Override
                public Object postProcessAfterInitialization(Object bean, String nome) {
                    if (!(bean instanceof EntrevistaRepository)) {
                        return bean;
                    }
                    ProxyFactory fabrica = new ProxyFactory(bean);
                    fabrica.addAdvice((MethodInterceptor) invocacao -> {
                        Object resultado = invocacao.proceed();
                        CyclicBarrier barreira = BARREIRA.get();
                        if (barreira != null && "findById".equals(invocacao.getMethod().getName())) {
                            barreira.await(10, TimeUnit.SECONDS);
                        }
                        return resultado;
                    });
                    return fabrica.getProxy();
                }
            };
        }
    }

    @Autowired private EntrevistaService entrevistaService;
    @Autowired private EntrevistaRepository entrevistaRepository;
    @Autowired private ResultadoEntrevistaRepository resultadoEntrevistaRepository;
    @Autowired private IndicacaoRepository indicacaoRepository;
    @Autowired private AprendizRepository aprendizRepository;
    @Autowired private TurmaRepository turmaRepository;
    @Autowired private CursoRepository cursoRepository;
    @Autowired private UnidadeRepository unidadeRepository;
    @Autowired private UsuarioRepository usuarioRepository;

    private Long entrevistaId;

    @BeforeEach
    void prepararMassaFicticia() {
        Unidade unidadeSalva = unidadeRepository.save(unidade());
        Curso cursoSalvo = cursoRepository.save(curso());
        Usuario coordenador = usuarioRepository.save(usuario("coord-cnc", Role.COORDENADOR, unidadeSalva));
        Turma turmaSalva = turmaRepository.save(turma("CNC-2026", cursoSalvo, unidadeSalva, coordenador));
        Aprendiz aprendiz = aprendizRepository.save(aprendizElegivel("FIC-CNC-01", turmaSalva));
        Indicacao indicacaoSalva = indicacaoRepository.save(
                indicacao(40L, aprendiz, coordenador, StatusIndicacao.EM_ENTREVISTA));

        Entrevista entrevista = Entrevista.builder()
                .indicacao(indicacaoSalva)
                .localEntrevista("Sala Fictícia")
                .status(StatusEntrevista.AGENDADA)
                .build();
        entrevistaId = entrevistaRepository.save(entrevista).getId();
    }

    @AfterEach
    void limparBanco() {
        BARREIRA.set(null);
        resultadoEntrevistaRepository.deleteAllInBatch();
        entrevistaRepository.deleteAllInBatch();
        indicacaoRepository.deleteAllInBatch();
        aprendizRepository.deleteAllInBatch();
        turmaRepository.deleteAllInBatch();
        usuarioRepository.deleteAllInBatch();
        cursoRepository.deleteAllInBatch();
        unidadeRepository.deleteAllInBatch();
    }

    private List<Throwable> registrarResultadosSimultaneos() throws Exception {
        BARREIRA.set(new CyclicBarrier(2));
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            List<Future<?>> execucoes = List.of(
                    executor.submit(() -> entrevistaService.registrarResultado(
                            entrevistaId, new ResultadoEntrevistaRequestDTO("APROVADO", "Primeiro registro", null))),
                    executor.submit(() -> entrevistaService.registrarResultado(
                            entrevistaId, new ResultadoEntrevistaRequestDTO("REPROVADO", "Segundo registro", null))));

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
            executor.shutdownNow();
            BARREIRA.set(null);
        }
    }

    @Test
    @DisplayName("CT-CNC-01 · 2 resultados SIMULTÂNEOS na mesma entrevista → só 1 gravado, o outro rejeitado")
    void deveGravarApenasUmResultadoQuandoRequisicoesForemSimultaneas() throws Exception {
        // Quando
        List<Throwable> falhas = registrarResultadosSimultaneos();

        // Então
        assertThat(resultadoEntrevistaRepository.count())
                .as("resultados gravados para a mesma entrevista")
                .isEqualTo(1);
        assertThat(falhas).as("requisições rejeitadas").hasSize(1);
    }
}
