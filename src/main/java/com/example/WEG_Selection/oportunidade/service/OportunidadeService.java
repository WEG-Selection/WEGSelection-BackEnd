package com.example.WEG_Selection.oportunidade.service;

import com.example.WEG_Selection.aprendiz.mapper.AprendizMapper;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.disciplina.model.Disciplina;
import com.example.WEG_Selection.disciplina.repository.DisciplinaRepository;
import com.example.WEG_Selection.oportunidade.dto.OportunidadeRequestDTO;
import com.example.WEG_Selection.oportunidade.dto.OportunidadeResponseDTO;
import com.example.WEG_Selection.oportunidade.event.OportunidadeCadastradaEvent;
import com.example.WEG_Selection.oportunidade.mapper.OportunidadeMapper;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.model.OportunidadeRequisito;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeSpecification;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;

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

    private final OportunidadeRepository oportunidadeRepository;
    private final UsuarioRepository usuarioRepository;
    private final DisciplinaRepository disciplinaRepository;
    private final AprendizRepository aprendizRepository;
    private final OportunidadeMapper oportunidadeMapper;
    private final AprendizMapper aprendizMapper;
    private final ApplicationEventPublisher eventPublisher;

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
     * informados.
     *
     * <p>Após salvar, publica um {@link OportunidadeCadastradaEvent}; o e-mail aos coordenadores
     * atribuídos é enviado depois do commit, fora desta transação, e uma falha no envio não
     * desfaz o cadastro.</p>
     *
     * @param request dados da oportunidade
     * @return oportunidade criada convertida em DTO
     */
    @Transactional
    public OportunidadeResponseDTO create(OportunidadeRequestDTO request) {
        Oportunidade oportunidade = new Oportunidade();
        preencherDados(oportunidade, request);

        oportunidade = oportunidadeRepository.save(oportunidade);
        eventPublisher.publishEvent(new OportunidadeCadastradaEvent(
                oportunidade.getId(),
                oportunidade.getTitulo(),
                oportunidade.getTurno(),
                oportunidade.getLocalTrabalho(),
                destinatariosDosCoordenadores(oportunidade)
        ));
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
     * Extrai nome e e-mail dos coordenadores ativos atribuídos à oportunidade, ainda dentro
     * da transação, para que o envio do e-mail não dependa de carregamento lazy.
     *
     * @param oportunidade oportunidade já com os coordenadores resolvidos
     * @return destinatários do e-mail de nova oportunidade
     */
    private List<OportunidadeCadastradaEvent.Destinatario> destinatariosDosCoordenadores(Oportunidade oportunidade) {
        return oportunidade.getCoordenadores().stream()
                .filter(coordenador -> coordenador.getAtivo() == null || coordenador.getAtivo())
                .map(coordenador -> new OportunidadeCadastradaEvent.Destinatario(
                        coordenador.getNome(), coordenador.getEmail()))
                .toList();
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
        oportunidade.setPerfilPesos(request.perfilPesos());
        oportunidade.setStatus(request.status());

        if (request.criadoPorId() != null) {
            Usuario criadoPor = usuarioRepository.findById(request.criadoPorId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com id: " + request.criadoPorId()));
            oportunidade.setCriadoPor(criadoPor);
        }

        if (request.coordenadoresIds() != null && !request.coordenadoresIds().isEmpty()) {
            List<Usuario> coordenadores = usuarioRepository.findAllById(request.coordenadoresIds());
            oportunidade.setCoordenadores(new HashSet<>(coordenadores));
        }

        if (request.requisitos() != null) {
            for (var reqDTO : request.requisitos()) {
                OportunidadeRequisito req = OportunidadeRequisito.builder()
                        .oportunidade(oportunidade)
                        .descricao(reqDTO.descricao())
                        .tipo(reqDTO.tipo())
                        .obrigatorio(reqDTO.obrigatorio())
                        .notaMinima(reqDTO.notaMinima())
                        .build();

                if (reqDTO.disciplinasIds() != null && !reqDTO.disciplinasIds().isEmpty()) {
                    List<Disciplina> disciplinas = disciplinaRepository.findAllById(reqDTO.disciplinasIds());
                    req.setDisciplinas(new HashSet<>(disciplinas));
                }

                oportunidade.getRequisitos().add(req);
            }
        }
    }
}