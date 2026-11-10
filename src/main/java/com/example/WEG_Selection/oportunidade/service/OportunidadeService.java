package com.example.WEG_Selection.oportunidade.service;

import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.disciplina.model.Disciplina;
import com.example.WEG_Selection.disciplina.repository.DisciplinaRepository;
import com.example.WEG_Selection.oportunidade.dto.OportunidadeRequestDTO;
import com.example.WEG_Selection.oportunidade.dto.OportunidadeResponseDTO;
import com.example.WEG_Selection.oportunidade.mapper.OportunidadeMapper;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.model.OportunidadeRequisito;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeSpecification;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;

/**
 * Regras de cadastro, consulta e edição de oportunidades e seus requisitos.
 *
 * <p>Atende RF08, RF09 e RF10 (specs/003-oportunidades-e-requisitos).</p>
 */
@Service
@RequiredArgsConstructor
public class OportunidadeService {

    private final OportunidadeRepository oportunidadeRepository;
    private final UsuarioRepository usuarioRepository;
    private final DisciplinaRepository disciplinaRepository;
    private final OportunidadeMapper oportunidadeMapper;

    /**
     * Busca oportunidades aplicando filtros opcionais de texto, local, status e área.
     *
     * @param termo         filtro por título ou descrição
     * @param localTrabalho filtro por local de trabalho
     * @param status        filtro por status
     * @param area          filtro por área
     * @param pageable      paginação e ordenação
     * @return página de oportunidades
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
     * Busca uma oportunidade pelo identificador.
     *
     * @param id identificador da oportunidade
     * @return oportunidade encontrada
     * @throws RecursoNaoEncontradoException se a oportunidade não existir
     */
    @Transactional(readOnly = true)
    public OportunidadeResponseDTO findById(Long id) {
        return oportunidadeRepository.findById(id)
                .map(oportunidadeMapper::toResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Oportunidade não encontrada com id: " + id));
    }

    /**
     * Cadastra uma oportunidade com seus requisitos e coordenadores.
     *
     * @param request dados da oportunidade
     * @return oportunidade criada
     * @throws RecursoNaoEncontradoException se o usuário criador ou alguma disciplina não existirem
     */
    @Transactional
    public OportunidadeResponseDTO create(OportunidadeRequestDTO request) {
        Oportunidade oportunidade = new Oportunidade();
        preencherDados(oportunidade, request);

        oportunidade = oportunidadeRepository.save(oportunidade);
        return oportunidadeMapper.toResponse(oportunidade);
    }

    /**
     * Atualiza uma oportunidade, substituindo a lista de requisitos.
     *
     * @param id      identificador da oportunidade
     * @param request dados da oportunidade
     * @return oportunidade atualizada
     * @throws RecursoNaoEncontradoException se a oportunidade, o usuário ou alguma disciplina não existirem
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
     * Copia os dados do DTO para a entidade, resolvendo criador, coordenadores e disciplinas
     * dos requisitos.
     *
     * @param oportunidade entidade a preencher
     * @param request      dados de origem
     * @throws RecursoNaoEncontradoException se o usuário criador não existir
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
