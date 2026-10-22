package com.example.WEG_Selection.entrevista.service;

import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.entrevista.dto.EntrevistaRequestDTO;
import com.example.WEG_Selection.entrevista.dto.EntrevistaResponseDTO;
import com.example.WEG_Selection.entrevista.dto.ResultadoEntrevistaRequestDTO;
import com.example.WEG_Selection.entrevista.mapper.EntrevistaMapper;
import com.example.WEG_Selection.entrevista.model.Entrevista;
import com.example.WEG_Selection.entrevista.model.ResultadoEntrevista;
import com.example.WEG_Selection.entrevista.repository.EntrevistaRepository;
import com.example.WEG_Selection.entrevista.repository.ResultadoEntrevistaRepository;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.notificacao.service.NotificacaoService;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Service
@RequiredArgsConstructor
public class EntrevistaService {

    private final EntrevistaRepository entrevistaRepository;
    private final ResultadoEntrevistaRepository resultadoEntrevistaRepository;
    private final IndicacaoRepository indicacaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final EntrevistaMapper entrevistaMapper;
    private final NotificacaoService notificacaoService;

    @Transactional(readOnly = true)
    public Page<EntrevistaResponseDTO> findAll(Pageable pageable) {
        return entrevistaRepository.findAll(pageable)
                .map(entrevistaMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public EntrevistaResponseDTO findById(Long id) {
        return entrevistaRepository.findById(id)
                .map(entrevistaMapper::toResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Entrevista não encontrada com id: " + id));
    }

    @Transactional
    public EntrevistaResponseDTO create(EntrevistaRequestDTO request) {
        Indicacao indicacao = indicacaoRepository.findById(request.indicacaoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Indicação não encontrada com id: " + request.indicacaoId()));

        Usuario agendadoPor = null;
        if (request.agendadoPorId() != null) {
            agendadoPor = usuarioRepository.findById(request.agendadoPorId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com id: " + request.agendadoPorId()));
        }

        Entrevista entrevista = Entrevista.builder()
                .indicacao(indicacao)
                .agendadoPor(agendadoPor)
                .dataHora(request.dataHora())
                .localEntrevista(request.localEntrevista())
                .observacao(request.observacao())
                .status(request.status() != null ? request.status() : "AGENDADA")
                .build();

        entrevista = entrevistaRepository.save(entrevista);

        if ("AGENDADA".equalsIgnoreCase(entrevista.getStatus())) {
            notificacaoService.notificarEntrevistaAgendada(entrevista.getId());
        }

        return entrevistaMapper.toResponse(entrevista);
    }

    @Transactional
    public EntrevistaResponseDTO update(Long id, EntrevistaRequestDTO request) {
        Entrevista entrevista = entrevistaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Entrevista não encontrada com id: " + id));

        Indicacao indicacao = indicacaoRepository.findById(request.indicacaoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Indicação não encontrada com id: " + request.indicacaoId()));

        Usuario agendadoPor = null;
        if (request.agendadoPorId() != null) {
            agendadoPor = usuarioRepository.findById(request.agendadoPorId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com id: " + request.agendadoPorId()));
        }

        entrevista.setIndicacao(indicacao);
        entrevista.setAgendadoPor(agendadoPor);
        entrevista.setDataHora(request.dataHora());
        entrevista.setLocalEntrevista(request.localEntrevista());
        entrevista.setObservacao(request.observacao());
        if (request.status() != null) {
            entrevista.setStatus(request.status());
        }

        entrevista = entrevistaRepository.save(entrevista);
        return entrevistaMapper.toResponse(entrevista);
    }

    @Transactional
    public EntrevistaResponseDTO registrarResultado(Long entrevistaId, ResultadoEntrevistaRequestDTO request) {
        Entrevista entrevista = entrevistaRepository.findById(entrevistaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Entrevista não encontrada com id: " + entrevistaId));

        Usuario registradoPor = null;
        if (request.registradoPorId() != null) {
            registradoPor = usuarioRepository.findById(request.registradoPorId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado com id: " + request.registradoPorId()));
        }

        ResultadoEntrevista resultado = entrevista.getResultado();
        if (resultado == null) {
            resultado = ResultadoEntrevista.builder()
                    .entrevista(entrevista)
                    .build();
        }

        resultado.setResultado(request.resultado());
        resultado.setObservacao(request.observacao());
        resultado.setRegistradoPor(registradoPor);
        resultado.setRegistradoEm(OffsetDateTime.now());

        entrevista.setResultado(resultado);
        entrevista.setStatus("CONCLUIDA");

        entrevista = entrevistaRepository.save(entrevista);
        return entrevistaMapper.toResponse(entrevista);
    }
}