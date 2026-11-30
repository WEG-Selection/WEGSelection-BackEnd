package com.example.WEG_Selection.turma.service;

import com.example.WEG_Selection.aprendiz.dto.AprendizInTurmaDTO;
import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.compartilhado.exception.ConflitoException;
import com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RegraDeNegocioException;
import com.example.WEG_Selection.compartilhado.exception.RequisicaoInvalidaException;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.curso.repository.CursoRepository;
import com.example.WEG_Selection.turma.dto.TurmaRequestDTO;
import com.example.WEG_Selection.turma.dto.TurmaResumo;
import com.example.WEG_Selection.turma.dto.TurmaUpdateRequestDTO;
import com.example.WEG_Selection.turma.dto.TurnoResponseDTO;
import com.example.WEG_Selection.turma.mapper.TurmaMapper;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.model.enums.Status;
import com.example.WEG_Selection.turma.model.enums.Turno;
import com.example.WEG_Selection.turma.repository.TurmaRepository;
import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.unidade.repository.UnidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.compartilhado.dto.ResumoDTO;
import java.util.Comparator;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/**
 * Cadastro, consulta e manutenção de turmas. O cadastro manual define coordenador e gestor
 * (RF04-A6/A8); a troca de responsáveis no PATCH (RF04-A7) ainda não é implementada.
 * A listagem aceita os filtros turno, dataDe e dataAte combinados com E
 * (RF04-A10/RF04-A12), com validação de período (RF04-A13), e aplica o escopo
 * do usuário (constituição, regra 2).
 *
 * <p>Atende RF04-A5, RF04-A6, RF04-A8, RF04-A10, RF04-A12, RF04-A13 e RF04-A14
 * (specs/001-aprendizes-e-turmas).</p>
 */
@Service
@RequiredArgsConstructor
public class TurmaService {

    private final TurmaRepository turmaRepository;
    private final TurmaMapper turmaMapper;
    private final EscopoService escopoService;
    private final CursoRepository cursoRepository;
    private final UnidadeRepository unidadeRepository;
    private final UsuarioRepository usuarioRepository;

    /**
     * Lista turmas de forma paginada, aplicando os filtros opcionais combinados com E
     * e restringindo o resultado ao escopo do usuário autenticado.
     *
     * @param usuario  usuário autenticado; {@code null} resulta em página vazia
     * @param turno    turno da turma ou {@code null} para qualquer
     * @param dataDe   início do período (AAAA-MM-DD) ou {@code null}
     * @param dataAte  fim do período (AAAA-MM-DD) ou {@code null}
     * @param pageable paginação e ordenação
     * @return página de turmas que atendem aos filtros e ao escopo
     * @throws RequisicaoInvalidaException se {@code dataDe} for posterior a {@code dataAte} (RF04-A13)
     */
    @Transactional(readOnly = true)
    public Page<TurmaResumo> findAll(Usuario usuario, Turno turno, LocalDate dataDe, LocalDate dataAte,
                                     Pageable pageable) {
        if (dataDe != null && dataAte != null && dataDe.isAfter(dataAte)) {
            throw new RequisicaoInvalidaException("O parâmetro dataDe não pode ser posterior ao parâmetro dataAte.");
        }

        boolean acessoTotal = escopoService.acessoTotal(usuario);
        Long coordenadorId = usuario == null ? null : usuario.getId();

        return turmaRepository.buscarNoEscopo(coordenadorId, coordenadorId, acessoTotal, turno, dataDe, dataAte, pageable)
                .map(turmaMapper::toResumo);
    }

    /**
     * Devolve o catálogo de turnos com valor e rótulo de exibição
     * (RF04-A13: "Manhã/Tarde" e "Tarde/Noite").
     *
     * @return lista com os dois turnos previstos e seus rótulos
     */
    public List<TurnoResponseDTO> findTurnos() {
        return Arrays.stream(Turno.values())
                .map(TurnoResponseDTO::de)
                .toList();
    }

    /**
     * Cadastra uma turma manualmente (formulário do front). Confere, nesta ordem: período
     * válido, escopo do coordenador, código único, curso e unidade existentes e perfis dos
     * responsáveis. Sem status, a turma nasce {@code PLANEJADA}.
     *
     * <p>Quem não tem acesso total (coordenador) só cadastra turma da qual ele mesmo é o
     * coordenador: sem {@code coordenadorId} ele assume a turma; com o id de outro usuário,
     * {@code 403}. A conferência do perfil dos responsáveis valida o dado exigido pela spec
     * (RF04-A6), não o acesso de quem chama.</p>
     *
     * <p>Atende RF04-A5, RF04-A6 e RF04-A8 (specs/001-aprendizes-e-turmas) e a constituição,
     * regra 2.</p>
     *
     * @param usuario usuário autenticado que faz o cadastro
     * @param request dados da turma
     * @return turma criada, com curso, unidade e responsáveis como id e nome
     * @throws RequisicaoInvalidaException se a data de fim for anterior à de início ou se o
     *                                     curso, a unidade ou um responsável não existir
     * @throws ForaDoEscopoException se um coordenador tentar cadastrar turma de outro coordenador
     * @throws ConflitoException se o código já estiver em uso
     * @throws RegraDeNegocioException se um responsável estiver inativo ou com perfil errado
     */
    @Transactional
    public TurmaResumo create(Usuario usuario, TurmaRequestDTO request) {
        if (request.dataInicio() != null && request.dataFim() != null
                && request.dataFim().isBefore(request.dataInicio())) {
            throw new RequisicaoInvalidaException("A data de fim não pode ser anterior à data de início.");
        }

        Long coordenadorId = coordenadorDaNovaTurma(usuario, request.coordenadorId());

        String codigo = request.codigo().strip();
        if (turmaRepository.existsByCodigoIgnoreCase(codigo)) {
            throw new ConflitoException("Já existe turma cadastrada com o código " + codigo + ".");
        }

        Curso curso = cursoRepository.findById(request.cursoId())
                .orElseThrow(() -> new RequisicaoInvalidaException("Curso não encontrado com o id: " + request.cursoId()));
        Unidade unidade = unidadeRepository.findById(request.unidadeId())
                .orElseThrow(() -> new RequisicaoInvalidaException("Unidade não encontrada com o id: " + request.unidadeId()));

        Turma turma = Turma.builder()
                .codigo(codigo)
                .ano(request.ano())
                .curso(curso)
                .unidade(unidade)
                .coordenador(carregarResponsavel(coordenadorId, Role.COORDENADOR, "coordenador"))
                .gestor(carregarResponsavel(request.gestorId(), Role.GESTAO_CTW, "gestor"))
                .dataInicio(request.dataInicio())
                .dataFim(request.dataFim())
                .turno(request.turno())
                .status(request.status() != null ? request.status() : Status.PLANEJADA)
                .urlPlanilha(request.urlPlanilha())
                .build();

        return turmaMapper.toResumo(turmaRepository.save(turma));
    }

    private Long coordenadorDaNovaTurma(Usuario usuario, Long coordenadorId) {
        if (escopoService.acessoTotal(usuario)) {
            return coordenadorId;
        }
        if (coordenadorId != null && !coordenadorId.equals(usuario.getId())) {
            throw new ForaDoEscopoException();
        }
        return usuario.getId();
    }

    private Usuario carregarResponsavel(Long id, Role perfilEsperado, String papel) {
        if (id == null) {
            return null;
        }
        Usuario responsavel = usuarioRepository.findById(id)
                .orElseThrow(() -> new RequisicaoInvalidaException(
                        "Usuário informado como " + papel + " não encontrado com o id: " + id));
        if (responsavel.getRole() != perfilEsperado || !Boolean.TRUE.equals(responsavel.getAtivo())) {
            throw new RegraDeNegocioException("O " + papel + " da turma precisa ser um usuário ativo com perfil "
                    + perfilEsperado + ".");
        }
        return responsavel;
    }

    /**
     * Busca uma turma pelo identificador, exigindo que ela esteja no escopo do usuário.
     *
     * @param usuario usuário autenticado
     * @param id      identificador da turma
     * @return turma encontrada
     * @throws RecursoNaoEncontradoException se a turma não existir
     * @throws ForaDoEscopoException se a turma estiver fora do escopo do usuário
     */
    @Transactional(readOnly = true)
    public TurmaResumo findById(Usuario usuario, Long id) {
        Turma turma = turmaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Turma não encontrada com id: " + id));

        escopoService.exigirTurmaNoEscopo(usuario, turma);

        return turmaMapper.toResumo(turma);
    }
    /**
     * Lista os aprendizes vinculados a uma turma, em ordem alfabética, exigindo que a turma
     * esteja no escopo do usuário.
     *
     * @param usuario usuário autenticado
     * @param id      identificador da turma
     * @return aprendizes da turma como id e nome
     * @throws RecursoNaoEncontradoException se a turma não existir
     * @throws ForaDoEscopoException se a turma estiver fora do escopo do usuário
     */
    @Transactional(readOnly = true)
    public List<AprendizInTurmaDTO> findAprendizesByTurmaId(Usuario usuario, Long id) {
        Turma turma = turmaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Turma não encontrada com id: " + id));

        escopoService.exigirTurmaNoEscopo(usuario, turma);

        return turma.getAprendizes().stream()
                .sorted(Comparator.comparing(Aprendiz::getNomeCompleto, String.CASE_INSENSITIVE_ORDER))
                .map(a -> new AprendizInTurmaDTO(a.getId(), a.getMatricula(), a.getNomeCompleto()))
                .toList();
    }

    /**
     * Atualiza parcialmente uma turma: só os campos informados mudam. Aceita trocar datas,
     * status, coordenador e gestor; código, curso, unidade e aprendizes não são editados
     * por aqui.
     *
     * <p>Atende RF04-A5 e RF04-A7 (specs/001-aprendizes-e-turmas). Corrige o N-03: antes os
     * campos ausentes eram gravados como {@code null} e a lista de aprendizes era trocada
     * pelas entidades vindas do JSON.</p>
     *
     * @param usuario usuário autenticado
     * @param id      identificador da turma
     * @param request campos a atualizar
     * @return turma atualizada
     * @throws RecursoNaoEncontradoException se a turma não existir
     * @throws ForaDoEscopoException se a turma estiver fora do escopo do usuário, ou se um
     *                               coordenador sem acesso total passar a turma para outro coordenador
     * @throws RequisicaoInvalidaException se a data de fim ficar antes da de início, ou se o
     *                                     responsável informado não existir
     * @throws RegraDeNegocioException se o responsável estiver inativo ou com perfil errado (RF04-A7)
     */
    @Transactional
    public TurmaResumo partialUpdate(Usuario usuario, Long id, TurmaUpdateRequestDTO request) {
        Turma turma = turmaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Turma não encontrada com o id " + id));

        escopoService.exigirTurmaNoEscopo(usuario, turma);

        LocalDate inicio = request.dataInicio() != null ? request.dataInicio() : turma.getDataInicio();
        LocalDate fim = request.dataFim() != null ? request.dataFim() : turma.getDataFim();
        if (inicio != null && fim != null && fim.isBefore(inicio)) {
            throw new RequisicaoInvalidaException("A data de fim não pode ser anterior à data de início.");
        }

        if (request.coordenadorId() != null) {
            Long coordenadorId = coordenadorDaNovaTurma(usuario, request.coordenadorId());
            turma.setCoordenador(carregarResponsavel(coordenadorId, Role.COORDENADOR, "coordenador"));
        }
        if (request.gestorId() != null) {
            turma.setGestor(carregarResponsavel(request.gestorId(), Role.GESTAO_CTW, "gestor"));
        }
        if (request.dataInicio() != null) turma.setDataInicio(request.dataInicio());
        if (request.dataFim() != null) turma.setDataFim(request.dataFim());
        if (request.status() != null) turma.setStatus(request.status());

        return turmaMapper.toResumo(turmaRepository.save(turma));
    }

}
