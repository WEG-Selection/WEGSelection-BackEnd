package com.example.WEG_Selection.aprendiz.service;

import com.example.WEG_Selection.aprendiz.dto.AprendizRequestDTO;
import com.example.WEG_Selection.aprendiz.dto.AprendizResponseDTO;
import com.example.WEG_Selection.aprendiz.mapper.AprendizMapper;
import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.model.AreaInteresse;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.aprendiz.repository.AreaInteresseRepository;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.repository.TurmaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AprendizService {

    private final AprendizRepository aprendizRepository;
    private final AreaInteresseRepository areaInteresseRepository;
    private final TurmaRepository turmaRepository;
    private final AprendizMapper aprendizMapper;

    @Transactional(readOnly = true)
    public Page<AprendizResponseDTO> findAll(Pageable pageable) {
        return aprendizRepository.findAll(pageable)
                .map(aprendizMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public AprendizResponseDTO findById(Long id) {
        return aprendizRepository.findById(id)
                .map(aprendizMapper::toResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aprendiz não encontrado com o id: " + id));
    }

    @Transactional
    public AprendizResponseDTO create(AprendizRequestDTO request) {
        Turma turma = null;
        if (request.turmaId() != null) {
            turma = turmaRepository.findById(request.turmaId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Turma não encontrada com o id: " + request.turmaId()));
        }

        Set<AreaInteresse> areasInteresse = carregarAreasInteresse(request.areasInteresseIds());

        Aprendiz aprendiz = Aprendiz.builder()
                .nomeCompleto(request.nomeCompleto())
                .cpf(request.cpf())
                .dataNascimento(request.dataNascimento())
                .email(request.email())
                .telefone(request.telefone())
                .endereco(request.endereco())
                .matricula(request.matricula())
                .turma(turma)
                .moduloAtual(request.moduloAtual())
                .mediaGlobal(request.mediaGlobal())
                .frequenciaPercentual(request.frequenciaPercentual())
                .status(request.status() != null ? request.status() : "ATIVO")
                .dataInicioCurso(request.dataInicioCurso())
                .dataFimCurso(request.dataFimCurso())
                .areasInteresse(areasInteresse)
                .build();

        aprendiz = aprendizRepository.save(aprendiz);
        return aprendizMapper.toResponse(aprendiz);
    }

    @Transactional
    public AprendizResponseDTO update(Long id, AprendizRequestDTO request) {
        Aprendiz aprendiz = aprendizRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aprendiz não encontrado com o id: " + id));

        Turma turma = null;
        if (request.turmaId() != null) {
            turma = turmaRepository.findById(request.turmaId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Turma não encontrada com o id: " + request.turmaId()));
        }

        Set<AreaInteresse> areasInteresse = carregarAreasInteresse(request.areasInteresseIds());

        aprendiz.setNomeCompleto(request.nomeCompleto());
        aprendiz.setCpf(request.cpf());
        aprendiz.setDataNascimento(request.dataNascimento());
        aprendiz.setEmail(request.email());
        aprendiz.setTelefone(request.telefone());
        aprendiz.setEndereco(request.endereco());
        aprendiz.setMatricula(request.matricula());
        aprendiz.setTurma(turma);
        aprendiz.setModuloAtual(request.moduloAtual());
        aprendiz.setMediaGlobal(request.mediaGlobal());
        aprendiz.setFrequenciaPercentual(request.frequenciaPercentual());
        if (request.status() != null) {
            aprendiz.setStatus(request.status());
        }
        aprendiz.setDataInicioCurso(request.dataInicioCurso());
        aprendiz.setDataFimCurso(request.dataFimCurso());
        aprendiz.setAreasInteresse(areasInteresse);

        aprendiz = aprendizRepository.save(aprendiz);
        return aprendizMapper.toResponse(aprendiz);
    }

    private Set<AreaInteresse> carregarAreasInteresse(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new HashSet<>();
        }
        return new HashSet<>(areaInteresseRepository.findAllById(ids));
    }
}