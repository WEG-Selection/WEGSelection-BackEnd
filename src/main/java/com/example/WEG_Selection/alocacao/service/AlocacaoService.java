package com.example.WEG_Selection.alocacao.service;

import com.example.WEG_Selection.alocacao.dto.AlocacaoRequestDTO;
import com.example.WEG_Selection.alocacao.dto.AlocacaoResponseDTO;
import com.example.WEG_Selection.alocacao.mapper.AlocacaoMapper;
import com.example.WEG_Selection.alocacao.model.Alocacao;
import com.example.WEG_Selection.alocacao.repository.AlocacaoRepository;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.disciplina.model.Disciplina;
import com.example.WEG_Selection.disciplina.repository.DisciplinaRepository;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.repository.TurmaRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AlocacaoService {

    private final AlocacaoRepository alocacaoRepository;
    private final TurmaRepository turmaRepository;
    private final DisciplinaRepository disciplinaRepository;
    private final UsuarioRepository usuarioRepository;
    private final AlocacaoMapper alocacaoMapper;

    @Transactional(readOnly = true)
    public Page<AlocacaoResponseDTO> findAll(Pageable pageable) {
        return alocacaoRepository.findAll(pageable)
                .map(alocacaoMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public AlocacaoResponseDTO findById(Long id) {
        return alocacaoRepository.findById(id)
                .map(alocacaoMapper::toResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Alocação não encontrada com id: " + id));
    }

    @Transactional
    public AlocacaoResponseDTO create(AlocacaoRequestDTO request) {
        Turma turma = turmaRepository.findById(request.turmaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Turma não encontrada com id: " + request.turmaId()));

        Disciplina disciplina = disciplinaRepository.findById(request.disciplinaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Disciplina não encontrada com id: " + request.disciplinaId()));

        Usuario instrutor = null;
        if (request.instrutorId() != null) {
            instrutor = usuarioRepository.findById(request.instrutorId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário instrutor não encontrado com id: " + request.instrutorId()));
        }

        Alocacao alocacao = Alocacao.builder()
                .turma(turma)
                .disciplina(disciplina)
                .instrutor(instrutor)
                .cargaHorariaAlocada(request.cargaHorariaAlocada())
                .build();

        alocacao = alocacaoRepository.save(alocacao);
        return alocacaoMapper.toResponse(alocacao);
    }

    @Transactional
    public AlocacaoResponseDTO update(Long id, AlocacaoRequestDTO request) {
        Alocacao alocacao = alocacaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Alocação não encontrada com id: " + id));

        Turma turma = turmaRepository.findById(request.turmaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Turma não encontrada com id: " + request.turmaId()));

        Disciplina disciplina = disciplinaRepository.findById(request.disciplinaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Disciplina não encontrada com id: " + request.disciplinaId()));

        Usuario instrutor = null;
        if (request.instrutorId() != null) {
            instrutor = usuarioRepository.findById(request.instrutorId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário instrutor não encontrado com id: " + request.instrutorId()));
        }

        alocacao.setTurma(turma);
        alocacao.setDisciplina(disciplina);
        alocacao.setInstrutor(instrutor);
        alocacao.setCargaHorariaAlocada(request.cargaHorariaAlocada());

        alocacao = alocacaoRepository.save(alocacao);
        return alocacaoMapper.toResponse(alocacao);
    }
}