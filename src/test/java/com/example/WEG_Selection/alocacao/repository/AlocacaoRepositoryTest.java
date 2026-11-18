package com.example.WEG_Selection.alocacao.repository;

import com.example.WEG_Selection.alocacao.model.Alocacao;
import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.compartilhado.NaoConformidade;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.curso.repository.CursoRepository;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.alocacao;
import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.aprendizElegivel;
import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.curso;
import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.indicacao;
import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.turma;
import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.unidade;
import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.usuario;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Persistência da alocação ({@code @DataJpaTest}): consulta usada na regra "uma alocação por
 * indicação" (RF17-A1) e a garantia dessa regra no banco.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@DisplayName("AlocacaoRepository · @DataJpaTest")
class AlocacaoRepositoryTest {

    @Autowired private AlocacaoRepository alocacaoRepository;
    @Autowired private IndicacaoRepository indicacaoRepository;
    @Autowired private AprendizRepository aprendizRepository;
    @Autowired private TurmaRepository turmaRepository;
    @Autowired private CursoRepository cursoRepository;
    @Autowired private UnidadeRepository unidadeRepository;
    @Autowired private UsuarioRepository usuarioRepository;

    private Indicacao indicacaoAlocada;
    private Indicacao indicacaoSemAlocacao;

    @BeforeEach
    void prepararMassaFicticia() {
        Unidade unidade = unidadeRepository.save(unidade());
        Curso curso = cursoRepository.save(curso());
        Usuario coordenador = usuarioRepository.save(usuario("coord-alo", Role.COORDENADOR, unidade));
        Turma turma = turmaRepository.save(turma("ALO-2026", curso, unidade, coordenador));
        Aprendiz primeiro = aprendizRepository.save(aprendizElegivel("FIC-ALO-01", turma));
        Aprendiz segundo = aprendizRepository.save(aprendizElegivel("FIC-ALO-02", turma));

        indicacaoAlocada = indicacaoRepository.save(indicacao(30L, primeiro, coordenador, StatusIndicacao.APROVADA));
        indicacaoSemAlocacao = indicacaoRepository.save(indicacao(30L, segundo, coordenador, StatusIndicacao.APROVADA));
        alocacaoRepository.save(alocacao(indicacaoAlocada));
    }

    @Test
    @DisplayName("CT-REP-05 · existsByIndicacaoId identifica a indicação já alocada")
    void deveIdentificarIndicacaoJaAlocada() {
        assertThat(alocacaoRepository.existsByIndicacaoId(indicacaoAlocada.getId())).isTrue();
        assertThat(alocacaoRepository.existsByIndicacaoId(indicacaoSemAlocacao.getId())).isFalse();
    }

    @Test
    @DisplayName("CT-REP-06 · alocação persiste com data de criação gerada (@CreationTimestamp)")
    void deveGerarDataDeCriacaoAoPersistir() {
        Alocacao salva = alocacaoRepository.saveAndFlush(alocacao(indicacaoSemAlocacao));

        assertThat(salva.getId()).isNotNull();
        assertThat(salva.getCriadoEm()).isNotNull();
    }

    @Test
    @NaoConformidade("NC-05")
    @DisplayName("CT-REP-07 · [NC-05] banco rejeita 2ª alocação para a mesma indicação (RF17-A1)")
    void deveRejeitarSegundaAlocacaoDaMesmaIndicacao() {
        Alocacao segunda = alocacao(indicacaoAlocada);

        assertThatThrownBy(() -> alocacaoRepository.saveAndFlush(segunda))
                .as("Alocacao.indicacao é @ManyToOne sem unique: nada no banco impede a 2ª alocação")
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
