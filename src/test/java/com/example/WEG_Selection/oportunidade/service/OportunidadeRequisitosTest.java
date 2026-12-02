package com.example.WEG_Selection.oportunidade.service;

import com.example.WEG_Selection.notificacao.service.NotificacaoService;
import com.example.WEG_Selection.aprendiz.mapper.AprendizMapper;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.compartilhado.exception.RequisicaoInvalidaException;
import com.example.WEG_Selection.conversa.model.CompetenciaTag;
import com.example.WEG_Selection.conversa.repository.CompetenciaTagRepository;
import com.example.WEG_Selection.notificacao.service.NotificacaoService;
import com.example.WEG_Selection.disciplina.model.Disciplina;
import com.example.WEG_Selection.disciplina.repository.DisciplinaRepository;
import com.example.WEG_Selection.matching.model.enums.PerfilPesos;
import com.example.WEG_Selection.oportunidade.dto.OportunidadeRequestDTO;
import com.example.WEG_Selection.oportunidade.dto.OportunidadeRequisitoRequestDTO;
import com.example.WEG_Selection.oportunidade.mapper.OportunidadeMapper;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.model.OportunidadeRequisito;
import com.example.WEG_Selection.oportunidade.model.enums.TipoRequisito;
import com.example.WEG_Selection.oportunidade.model.enums.TurnoOportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Cadastro dos requisitos e do perfil de pesos de uma oportunidade, que alimentam o
 * matching (specs/003-oportunidades-e-requisitos, RF08 e RF09). Teste de regra puro, com
 * repositórios dublês e massa fictícia.
 */
@DisplayName("OportunidadeService · requisitos e perfil de pesos (RF08/RF09)")
class OportunidadeRequisitosTest {

    private OportunidadeRepository oportunidadeRepository;
    private DisciplinaRepository disciplinaRepository;
    private CompetenciaTagRepository competenciaTagRepository;
    private OportunidadeService oportunidadeService;

    @BeforeEach
    void prepararServico() {
        oportunidadeRepository = mock(OportunidadeRepository.class);
        disciplinaRepository = mock(DisciplinaRepository.class);
        competenciaTagRepository = mock(CompetenciaTagRepository.class);
        oportunidadeService = new OportunidadeService(oportunidadeRepository, mock(UsuarioRepository.class),
                disciplinaRepository, mock(AprendizRepository.class), mock(OportunidadeMapper.class),
                mock(AprendizMapper.class), competenciaTagRepository, mock(NotificacaoService.class));
        when(oportunidadeRepository.save(any(Oportunidade.class))).thenAnswer(chamada -> chamada.getArgument(0));

        Usuario autor = new Usuario();
        autor.setId(3L);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(autor, null, List.of()));
    }

    @AfterEach
    void limparAutenticacao() {
        SecurityContextHolder.clearContext();
    }

    private static OportunidadeRequestDTO request(PerfilPesos perfil, OportunidadeRequisitoRequestDTO... requisitos) {
        return new OportunidadeRequestDTO("Vaga Fictícia", null, 1, "Desenvolvimento", "Parque Fictício",
                TurnoOportunidade.PRIMEIRO_TURNO, LocalDate.now(), LocalDate.now().plusDays(10), null, null,
                perfil, List.of(requisitos), null, null);
    }

    private Oportunidade salva() {
        ArgumentCaptor<Oportunidade> captor = ArgumentCaptor.forClass(Oportunidade.class);
        verify(oportunidadeRepository).save(captor.capture());
        return captor.getValue();
    }

    @Test
    @DisplayName("CT-OPO-16 · requisito técnico grava disciplinas, obrigatoriedade e nota mínima padrão 7,0 (RF08-A2/A3)")
    void rf08_a2_requisito_tecnico_e_gravado_com_disciplinas() {
        // Dado
        Disciplina backEnd = Disciplina.builder().id(186L).nome("Programação Back-End").build();
        when(disciplinaRepository.findAllById(Set.of(186L))).thenReturn(List.of(backEnd));

        // Quando
        oportunidadeService.create(request(null,
                new OportunidadeRequisitoRequestDTO("Programação Back-End", TipoRequisito.TECNICO, true, null, Set.of(186L), null)));

        // Então
        Oportunidade oportunidade = salva();
        OportunidadeRequisito requisito = oportunidade.getRequisitos().getFirst();
        assertThat(requisito.getTipo()).isEqualTo("TECNICO");
        assertThat(requisito.getObrigatorio()).isTrue();
        assertThat(requisito.getNotaMinima()).isEqualByComparingTo("7.00");
        assertThat(requisito.getDisciplinas()).containsExactly(backEnd);
        assertThat(requisito.getOportunidade()).isSameAs(oportunidade);
    }

    @Test
    @DisplayName("CT-OPO-17 · sem perfilPesos a vaga nasce EQUILIBRADO; informado, é gravado (RF08-A4)")
    void rf08_a4_perfil_de_pesos_padrao_e_equilibrado() {
        oportunidadeService.create(request(null));
        assertThat(salva().getPerfilPesos()).isEqualTo("EQUILIBRADO");
    }

    @Test
    @DisplayName("CT-OPO-18 · requisito técnico sem disciplina → 400, nada gravado (RF09-A2)")
    void rf09_a2_tecnico_sem_disciplina_retorna_400() {
        assertThatThrownBy(() -> oportunidadeService.create(request(null,
                new OportunidadeRequisitoRequestDTO("Back-End", TipoRequisito.TECNICO, true, null, Set.of(), null))))
                .isInstanceOf(RequisicaoInvalidaException.class);
        verify(oportunidadeRepository, never()).save(any(Oportunidade.class));
    }

    @Test
    @DisplayName("CT-OPO-19 · disciplina inexistente → 400 (RF09-A2)")
    void rf09_a2_disciplina_inexistente_retorna_400() {
        when(disciplinaRepository.findAllById(anyCollection())).thenReturn(List.of());

        assertThatThrownBy(() -> oportunidadeService.create(request(null,
                new OportunidadeRequisitoRequestDTO("Back-End", TipoRequisito.TECNICO, false, null, Set.of(999L), null))))
                .isInstanceOf(RequisicaoInvalidaException.class);
    }

    @Test
    @DisplayName("CT-OPO-20 · comportamental exige competência ativa da lista fixa (RF08-A2, RF09-A2)")
    void rf09_a2_comportamental_exige_competencia_da_lista() {
        CompetenciaTag equipe = new CompetenciaTag();
        equipe.setId(3L);
        when(competenciaTagRepository.findAllByIdInAndAtivoTrueOrderByNomeAsc(List.of(3L))).thenReturn(List.of(equipe));

        assertThatThrownBy(() -> oportunidadeService.create(request(null,
                new OportunidadeRequisitoRequestDTO("Equipe", TipoRequisito.COMPORTAMENTAL, false, null, null, 99L))))
                .isInstanceOf(RequisicaoInvalidaException.class);

        oportunidadeService.create(request(PerfilPesos.FOCO_DESEMPENHO,
                new OportunidadeRequisitoRequestDTO("Equipe", TipoRequisito.COMPORTAMENTAL, false, null, null, 3L)));
        Oportunidade oportunidade = salva();
        assertThat(oportunidade.getRequisitos().getFirst().getCompetenciaId()).isEqualTo(3L);
        assertThat(oportunidade.getPerfilPesos()).isEqualTo("FOCO_DESEMPENHO");
    }

    @Test
    @DisplayName("CT-OPO-21 · nota mínima fora de 0–10 é barrada pela Bean Validation (RF09-A3)")
    void rf09_a3_nota_minima_fora_de_0_a_10_e_invalida() {
        try (ValidatorFactory fabrica = Validation.buildDefaultValidatorFactory()) {
            Validator validador = fabrica.getValidator();

            var acimaDe10 = new OportunidadeRequisitoRequestDTO("Back-End", TipoRequisito.TECNICO, true,
                    new BigDecimal("10.5"), Set.of(1L), null);
            var negativa = new OportunidadeRequisitoRequestDTO("Back-End", TipoRequisito.TECNICO, true,
                    new BigDecimal("-0.5"), Set.of(1L), null);
            var limite = new OportunidadeRequisitoRequestDTO("Back-End", TipoRequisito.TECNICO, true,
                    new BigDecimal("10.0"), Set.of(1L), null);

            assertThat(validador.validate(acimaDe10)).extracting(v -> v.getPropertyPath().toString()).containsExactly("notaMinima");
            assertThat(validador.validate(negativa)).extracting(v -> v.getPropertyPath().toString()).containsExactly("notaMinima");
            assertThat(validador.validate(limite)).isEmpty();
        }
    }
}
