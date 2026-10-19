package com.example.WEG_Selection.alocacao.service;

import com.example.WEG_Selection.alocacao.dto.AlocacaoResponseDTO;
import com.example.WEG_Selection.alocacao.dto.AtualizarAlocacaoRequestDTO;
import com.example.WEG_Selection.alocacao.mapper.AlocacaoMapper;
import com.example.WEG_Selection.alocacao.model.Alocacao;
import com.example.WEG_Selection.alocacao.model.enums.StatusAlocacao;
import com.example.WEG_Selection.alocacao.repository.AlocacaoRepository;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RegraDeNegocioException;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Atualização e encerramento de alocação (RF17-A2).
 *
 * <p>Só existem as transições previstas na máquina de estados: {@code ATIVA} →
 * {@code ENCERRADA} | {@code CANCELADA}; encerrar/cancelar devolve o aprendiz à situação
 * derivada {@code SEM_OPORTUNIDADE} (constituição, regra 5).</p>
 *
 * <p>Atende RF17-A2 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Service
@RequiredArgsConstructor
public class AlocacaoService {

    private final AlocacaoRepository alocacaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final AlocacaoMapper alocacaoMapper;

    /**
     * Atualiza área, data, responsável e/ou status de uma alocação (PATCH parcial).
     *
     * @param id id da alocação
     * @param request campos a alterar; os nulos são ignorados
     * @return a alocação atualizada
     * @throws RecursoNaoEncontradoException se a alocação ou o responsável informado não existir
     * @throws RegraDeNegocioException se o status informado não for uma transição válida (RF17-A2)
     */
    @Transactional
    public AlocacaoResponseDTO atualizar(Long id, AtualizarAlocacaoRequestDTO request) {
        Alocacao alocacao = alocacaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Alocação não encontrada com id: " + id));

        if (request.areaDestino() != null) {
            alocacao.setAreaDestino(request.areaDestino());
        }
        if (request.dataAlocacao() != null) {
            alocacao.setDataAlocacao(request.dataAlocacao());
        }
        if (request.responsavelId() != null) {
            alocacao.setResponsavel(usuarioRepository.findById(request.responsavelId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Responsável não encontrado com id: " + request.responsavelId())));
        }
        if (request.status() != null) {
            aplicarTransicao(alocacao, request.status());
        }

        alocacao = alocacaoRepository.save(alocacao);
        return alocacaoMapper.toResponse(alocacao);
    }

    private void aplicarTransicao(Alocacao alocacao, StatusAlocacao novoStatus) {
        boolean transicaoValida = alocacao.getStatus() == StatusAlocacao.ATIVA
                && (novoStatus == StatusAlocacao.ENCERRADA || novoStatus == StatusAlocacao.CANCELADA);

        if (!transicaoValida) {
            throw new RegraDeNegocioException("Transição de status inválida para a alocação.");
        }

        alocacao.setStatus(novoStatus);
    }
}
