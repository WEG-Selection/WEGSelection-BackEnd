package com.example.WEG_Selection.oportunidade.service;

import com.example.WEG_Selection.aprendiz.mapper.AprendizMapper;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.disciplina.repository.DisciplinaRepository;
import com.example.WEG_Selection.notificacao.service.NotificacaoService;
import com.example.WEG_Selection.oportunidade.dto.OportunidadeRequestDTO;
import com.example.WEG_Selection.oportunidade.dto.OportunidadeResponseDTO;
import com.example.WEG_Selection.oportunidade.mapper.OportunidadeMapper;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.model.enums.StatusOportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeSpecification;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import com.example.WEG_Selection.compartilhado.exception.RequisicaoInvalidaException;
import com.example.WEG_Selection.conversa.repository.CompetenciaTagRepository;
import com.example.WEG_Selection.disciplina.model.Disciplina;
import com.example.WEG_Selection.matching.model.enums.PerfilPesos;
import com.example.WEG_Selection.oportunidade.dto.OportunidadeRequisitoRequestDTO;
import com.example.WEG_Selection.oportunidade.model.OportunidadeRequisito;
import com.example.WEG_Selection.oportunidade.model.enums.TipoRequisito;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Serviço de cadastro, consulta e edição de oportunidades. A listagem é somente leitura e
 * combina os filtros informados; a edição substitui os requisitos atuais pelos do corpo
 * da requisição.
 *
 * <p>Atende RF08-A1, RF10-A1 e RF10-A2 (specs/003-oportunidades-e-requisitos).</p>
 */
@Service
@RequiredArgsConstructor
public class OportunidadeService {

    /** Nota mínima de requisito técnico quando não informada (spec 004, seção 4) [CONFIRMAR]. */
    private static final BigDecimal NOTA_MINIMA_PADRAO = new BigDecimal("7.00");

    private final OportunidadeRepository oportunidadeRepository;
    private final UsuarioRepository usuarioRepository;
    private final DisciplinaRepository disciplinaRepository;
    private final AprendizRepository aprendizRepository;
    private final OportunidadeMapper oportunidadeMapper;
    private final AprendizMapper aprendizMapper;
    private final CompetenciaTagRepository competenciaTagRepository;
    private final NotificacaoService notificacaoService;

    /**
     * Lista oportunidades de forma paginada, aplicando os filtros informados.
     *
     * @param termo         trecho do título ou da descrição, ou vazio
     * @param localTrabalho trecho do local de trabalho, ou vazio
     * @param status        status exato, ou vazio
     * @param area          trecho da área, ou vazio
     * @param pageable      paginação e ordenação
     * @return página de oportunidades convertidas em DTO
     */
    @Transactional(readOnly = true)
    public Page<OportunidadeResponseDTO> buscar(
            String termo,
            String localTrabalho,
            String status,
            String area,
            Pageable pageable
    ) {
        return oportunidadeRepository.findAll(
                OportunidadeSpecification.comFiltros(
                        termo,
                        localTrabalho,
                        status,
                        area
                ),
                pageable
        ).map(oportunidadeMapper::toResponse);
    }

    /**
     * Detalha uma oportunidade pelo identificador.
     *
     * @param id identificador da oportunidade
     * @return oportunidade convertida em DTO
     * @throws RecursoNaoEncontradoException se a oportunidade não existir
     */
    @Transactional(readOnly = true)
    public OportunidadeResponseDTO findById(Long id) {
        return oportunidadeRepository.findById(id)
                .map(oportunidadeMapper::toResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Oportunidade não encontrada com id: " + id));
    }



    /**
     * Cadastra uma oportunidade com os dados, requisitos, criador e coordenadores
     * informados e, após a confirmação da transação, avisa os coordenadores por e-mail.
     *
     * @param request dados da oportunidade
     * @return oportunidade criada convertida em DTO
     */
    @Transactional
    public OportunidadeResponseDTO create(OportunidadeRequestDTO request) {
        Oportunidade oportunidade = new Oportunidade();

        preencherDados(oportunidade, request);

        oportunidade.setCriadoPor(obterUsuarioAutenticado());
        oportunidade.setStatusOportunidade(StatusOportunidade.ABERTA);
        oportunidade = oportunidadeRepository.save(oportunidade);

        notificacaoService.notificarNovaOportunidade(oportunidade.getId());

        return oportunidadeMapper.toResponse(oportunidade);
    }

    /**
     * Atualiza uma oportunidade existente. Os requisitos atuais são removidos e recriados
     * a partir do corpo da requisição.
     *
     * @param id      identificador da oportunidade
     * @param request dados da oportunidade
     * @return oportunidade atualizada convertida em DTO
     * @throws RecursoNaoEncontradoException se a oportunidade não existir
     */
    @Transactional
    public OportunidadeResponseDTO update(Long id, OportunidadeRequestDTO request) {
        Oportunidade oportunidade = oportunidadeRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Oportunidade não encontrada com id: " + id));

        oportunidade.getRequisitos().clear();
        preencherDados(oportunidade, request);

        oportunidade = oportunidadeRepository.save(oportunidade);
        return oportunidadeMapper.toResponse(oportunidade);
    }

    /**
     * Copia os campos do DTO para a entidade, resolvendo criador, coordenadores,
     * disciplinas e requisitos.
     *
     * @param oportunidade entidade a preencher
     * @param request      dados de entrada
     * @throws RecursoNaoEncontradoException se o criador informado não existir
     */
    private void preencherDados(Oportunidade oportunidade, OportunidadeRequestDTO request) {
        oportunidade.setTitulo(request.titulo());
        oportunidade.setDescricao(request.descricao());
        oportunidade.setQuantidadeVagas(request.quantidadeVagas());
        oportunidade.setArea(request.area());
        oportunidade.setLocalTrabalho(request.localTrabalho());
        oportunidade.setTurno(request.turno());
        oportunidade.setDataRecebimento(request.dataRecebimento());
        oportunidade.setPrazoIndicacao(request.prazoIndicacao());
        oportunidade.setPerfilPesos((request.perfilPesos() != null ? request.perfilPesos() : PerfilPesos.PADRAO).name());
        oportunidade.setResponsavelNome(textoOuNulo(request.responsavelNome()));
        oportunidade.setResponsavelEmail(textoOuNulo(request.responsavelEmail()));

        if (request.requisitos() != null) {
            for (OportunidadeRequisitoRequestDTO dto : request.requisitos()) {
                oportunidade.getRequisitos().add(montarRequisito(oportunidade, dto));
            }
        }
    }

    /**
     * Monta um requisito validando o vínculo exigido pelo tipo (RF08-A2, RF09-A2):
     * {@code TECNICO} precisa de disciplinas existentes e recebe nota mínima 7,0 quando
     * não informada; {@code COMPORTAMENTAL} precisa de uma competência ativa da lista fixa.
     *
     * @throws RequisicaoInvalidaException se o vínculo exigido faltar ou não existir (400)
     */
    private OportunidadeRequisito montarRequisito(Oportunidade oportunidade, OportunidadeRequisitoRequestDTO dto) {
        OportunidadeRequisito requisito = new OportunidadeRequisito();
        requisito.setOportunidade(oportunidade);
        requisito.setDescricao(dto.descricao());
        requisito.setTipo(dto.tipo().name());
        requisito.setObrigatorio(Boolean.TRUE.equals(dto.obrigatorio()));

        if (dto.tipo() == TipoRequisito.TECNICO) {
            if (dto.disciplinasIds() == null || dto.disciplinasIds().isEmpty()) {
                throw new RequisicaoInvalidaException(
                        "O requisito técnico \"" + dto.descricao() + "\" precisa de ao menos uma disciplina.");
            }
            List<Disciplina> disciplinas = disciplinaRepository.findAllById(dto.disciplinasIds());
            if (disciplinas.size() != dto.disciplinasIds().size()) {
                throw new RequisicaoInvalidaException("Uma ou mais disciplinas informadas não existem.");
            }
            requisito.setDisciplinas(new HashSet<>(disciplinas));
            requisito.setNotaMinima(dto.notaMinima() != null ? dto.notaMinima() : NOTA_MINIMA_PADRAO);
        } else {
            if (dto.competenciaId() == null
                    || competenciaTagRepository.findAllByIdInAndAtivoTrueOrderByNomeAsc(List.of(dto.competenciaId())).isEmpty()) {
                throw new RequisicaoInvalidaException(
                        "O requisito comportamental \"" + dto.descricao() + "\" precisa de uma competência da lista.");
            }
            requisito.setCompetenciaId(dto.competenciaId());
        }
        return requisito;
    }

    private Usuario obterUsuarioAutenticado() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof Usuario usuario)) {

            throw new IllegalStateException(
                    "Não foi possível identificar o usuário autenticado."
            );
        }
        return usuario;
    }

    /**
     * Remove espaços nas pontas; texto vazio vira {@code null}.
     *
     * @param valor texto informado
     * @return texto aparado ou {@code null}
     */
    private static String textoOuNulo(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.strip();
    }
}
