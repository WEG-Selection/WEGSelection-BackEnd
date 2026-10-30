package com.example.WEG_Selection.oportunidade.service;

import com.example.WEG_Selection.aprendiz.dto.AprendizResponseDTO;
import com.example.WEG_Selection.aprendiz.mapper.AprendizMapper;
import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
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
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OportunidadeService {

    private final OportunidadeRepository oportunidadeRepository;
    private final UsuarioRepository usuarioRepository;
    private final DisciplinaRepository disciplinaRepository;
    private final AprendizRepository aprendizRepository;
    private final OportunidadeMapper oportunidadeMapper;
    private final AprendizMapper aprendizMapper;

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

    @Transactional(readOnly = true)
    public OportunidadeResponseDTO findById(Long id) {
        return oportunidadeRepository.findById(id)
                .map(oportunidadeMapper::toResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Oportunidade não encontrada com id: " + id));
    }

    /**
     * Retorna os aprendizes do coordenador logado que faltam 120 dias ou menos para concluir o curso.
     */
    @Transactional(readOnly = true)
    public List<AprendizResponseDTO> buscarAprendizesElegiveisParaOportunidade(Long oportunidadeId) {
        if (!oportunidadeRepository.existsById(oportunidadeId)) {
            throw new RecursoNaoEncontradoException("Oportunidade não encontrada com id: " + oportunidadeId);
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName();
        Usuario coordenador = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Coordenador não encontrado com e-mail: " + email));

        LocalDate dataLimite = LocalDate.now().plusDays(120);
        List<Aprendiz> elegiveis = aprendizRepository.findElegiveisParaIndicacao(coordenador.getId(), dataLimite);

        return elegiveis.stream()
                .map(aprendizMapper::toResponse)
                .toList();
    }

    @Transactional
    public OportunidadeResponseDTO create(OportunidadeRequestDTO request) {
        Oportunidade oportunidade = new Oportunidade();
        preencherDados(oportunidade, request);

        oportunidade = oportunidadeRepository.save(oportunidade);
        return oportunidadeMapper.toResponse(oportunidade);
    }

    @Transactional
    public OportunidadeResponseDTO update(Long id, OportunidadeRequestDTO request) {
        Oportunidade oportunidade = oportunidadeRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Oportunidade não encontrada com id: " + id));

        oportunidade.getRequisitos().clear();
        preencherDados(oportunidade, request);

        oportunidade = oportunidadeRepository.save(oportunidade);
        return oportunidadeMapper.toResponse(oportunidade);
    }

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