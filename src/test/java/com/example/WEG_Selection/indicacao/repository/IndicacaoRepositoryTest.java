package com.example.WEG_Selection.indicacao.repository;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.compartilhado.NaoConformidade;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.curso.repository.CursoRepository;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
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

import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.aprendizElegivel;
import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.curso;
import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.indicacao;
import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.turma;
import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.unidade;
import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.usuario;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Persistência da indicação ({@code @DataJpaTest}, H2 do perfil {@code test}): consultas
 * derivadas usadas pela regra RF14-A3 e a garantia de unicidade no banco.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@DisplayName("IndicacaoRepository · @DataJpaTest")
class IndicacaoRepositoryTest {

    private static final long OPORTUNIDADE = 20L;
    private static final long OUTRA_OPORTUNIDADE = 21L;

    @Autowired private IndicacaoRepository indicacaoRepository;
    @Autowired private AprendizRepository aprendizRepository;
    @Autowired private TurmaRepository turmaRepository;
    @Autowired private CursoRepository cursoRepository;
    @Autowired private UnidadeRepository unidadeRepository;
    @Autowired private UsuarioRepository usuarioRepository;

    private Usuario coordenador;
    private Aprendiz aprendizIndicado;
    private Aprendiz aprendizLivre;

    @BeforeEach
    void prepararMassaFicticia() {
        Unidade unidade = unidadeRepository.save(unidade());
        Curso curso = cursoRepository.save(curso());
        coordenador = usuarioRepository.save(usuario("coord-rep", Role.COORDENADOR, unidade));
        Turma turma = turmaRepository.save(turma("REP-2026", curso, unidade, coordenador));
        aprendizIndicado = aprendizRepository.save(aprendizElegivel("FIC-REP-01", turma));
        aprendizLivre = aprendizRepository.save(aprendizElegivel("FIC-REP-02", turma));

        indicacaoRepository.save(indicacao(OPORTUNIDADE, aprendizIndicado, coordenador, StatusIndicacao.INDICADA));
    }

    @Test
    @DisplayName("CT-REP-01 · existsByOportunidadeIdAndAprendizId distingue aprendiz e oportunidade")
    void deveIndicarExistenciaApenasParaOParOportunidadeAprendiz() {
        assertThat(indicacaoRepository.existsByOportunidadeIdAndAprendizId(OPORTUNIDADE, aprendizIndicado.getId())).isTrue();
        assertThat(indicacaoRepository.existsByOportunidadeIdAndAprendizId(OPORTUNIDADE, aprendizLivre.getId())).isFalse();
        assertThat(indicacaoRepository.existsByOportunidadeIdAndAprendizId(OUTRA_OPORTUNIDADE, aprendizIndicado.getId())).isFalse();
    }

    @Test
    @DisplayName("CT-REP-02 · findByOportunidadeId devolve só as indicações daquela oportunidade")
    void deveListarSomenteIndicacoesDaOportunidade() {
        indicacaoRepository.save(indicacao(OUTRA_OPORTUNIDADE, aprendizLivre, coordenador, StatusIndicacao.INDICADA));

        assertThat(indicacaoRepository.findByOportunidadeId(OPORTUNIDADE))
                .extracting(indicacao -> indicacao.getAprendiz().getMatricula())
                .containsExactly("FIC-REP-01");
    }

    @Test
    @DisplayName("CT-REP-03 · indicação nasce com auditoria e registro do momento preenchidos (RF14-A8)")
    void devePreencherCamposDeAuditoriaAoPersistir() {
        Indicacao salva = indicacaoRepository.saveAndFlush(
                indicacao(OUTRA_OPORTUNIDADE, aprendizLivre, coordenador, StatusIndicacao.INDICADA));

        assertThat(salva.getId()).isNotNull();
        assertThat(salva.getCriadaEm()).isNotNull();
        assertThat(salva.getAtualizadoEm()).isNotNull();
        assertThat(salva.getPerfilPesos()).isEqualTo("PADRAO");
        assertThat(salva.getRankingScore()).isEqualByComparingTo("8.50");
    }

    @Test
    @NaoConformidade("NC-04")
    @DisplayName("CT-REP-04 · [NC-04] banco rejeita 2ª indicação do mesmo aprendiz na mesma oportunidade (RF14-A3)")
    void deveRejeitarIndicacaoDuplicadaNoBanco() {
        Indicacao duplicada = indicacao(OPORTUNIDADE, aprendizIndicado, coordenador, StatusIndicacao.INDICADA);

        assertThatThrownBy(() -> indicacaoRepository.saveAndFlush(duplicada))
                .as("sem restrição única (oportunidade_id, aprendiz_id), a duplicidade só é barrada pelo exists() do serviço")
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
