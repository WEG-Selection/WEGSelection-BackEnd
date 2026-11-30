package com.example.WEG_Selection.oportunidade.service;

import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RegraDeNegocioException;
import com.example.WEG_Selection.compartilhado.historico.service.HistoricoService;
import com.example.WEG_Selection.oportunidade.dto.OportunidadeResponseDTO;
import com.example.WEG_Selection.oportunidade.mapper.OportunidadeMapper;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.model.enums.StatusOportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * Mudança de situação da oportunidade (RF11, specs/003-oportunidades-e-requisitos).
 *
 * <p>Só aceita as transições de {@link StatusOportunidade}: a partir de {@code ABERTA}, para
 * {@code FINALIZADA} ou {@code CANCELADA}. Estado final ou transição para o mesmo estado vira
 * {@code 422} (RF11-A1). Toda transição grava auditoria (RF11-A2).</p>
 */
@Service
@RequiredArgsConstructor
public class OportunidadeStatusService {

    private final OportunidadeRepository oportunidadeRepository;
    private final OportunidadeMapper oportunidadeMapper;
    private final HistoricoService historicoService;

    /**
     * Altera o status da oportunidade.
     *
     * @param id      identificador da oportunidade
     * @param novo    status pedido
     * @param usuario usuário autenticado, registrado na auditoria
     * @return oportunidade atualizada
     * @throws RecursoNaoEncontradoException se a oportunidade não existir (404)
     * @throws RegraDeNegocioException se a transição não for válida (422)
     */
    @Transactional
    public OportunidadeResponseDTO alterarStatus(Long id, StatusOportunidade novo, Usuario usuario) {
        Oportunidade oportunidade = oportunidadeRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Oportunidade não encontrada com id: " + id));

        StatusOportunidade atual = oportunidade.getStatusOportunidade();
        if (atual != null && atual.isFinal()) {
            throw new RegraDeNegocioException("A oportunidade está " + atual + " e não pode mudar de status.");
        }
        if (novo == atual || novo == StatusOportunidade.ABERTA) {
            throw new RegraDeNegocioException("Transição inválida: " + atual + " para " + novo + ".");
        }

        oportunidade.setStatusOportunidade(novo);
        oportunidade = oportunidadeRepository.save(oportunidade);
        historicoService.registrar("OPORTUNIDADE", oportunidade.getId(), "STATUS_ALTERADO", usuario,
                atual == null ? null : atual.name(), novo.name(), Map.of());
        return oportunidadeMapper.toResponse(oportunidade);
    }
}
