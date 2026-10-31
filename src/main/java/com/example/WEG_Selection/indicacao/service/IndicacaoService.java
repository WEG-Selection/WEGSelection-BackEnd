package com.example.WEG_Selection.indicacao.service;

import com.example.WEG_Selection.alocacao.dto.AlocacaoResponseDTO;
import com.example.WEG_Selection.alocacao.mapper.AlocacaoMapper;
import com.example.WEG_Selection.alocacao.model.Alocacao;
import com.example.WEG_Selection.alocacao.model.enums.StatusAlocacao;
import com.example.WEG_Selection.alocacao.repository.AlocacaoRepository;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RegraDeNegocioException;
import com.example.WEG_Selection.indicacao.dto.CriarAlocacaoRequestDTO;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Regras da alocação a partir de uma indicação aprovada (RF17-A1).
 *
 * <p>O sistema recomenda, o Coordenador decide: a alocação só existe por ação humana
 * explícita e sobre uma indicação {@code APROVADA}, uma vez por indicação (constituição,
 * regra 1 e 5).</p>
 *
 * <p>Atende RF17-A1 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Service
@RequiredArgsConstructor
public class IndicacaoService {

    private final IndicacaoRepository indicacaoRepository;
    private final AlocacaoRepository alocacaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final AlocacaoMapper alocacaoMapper;

    /**
     * Aloca o aprendiz de uma indicação {@code APROVADA}, criando a alocação {@code ATIVA}.
     *
     * <p>Cria no máximo uma alocação por indicação e exige que a indicação esteja
     * {@code APROVADA}; caso contrário a regra é violada ({@code 422}).</p>
     *
     * @param indicacaoId id da indicação alvo
     * @param request área de destino, data e responsável (opcional)
     * @return a alocação criada
     * @throws RecursoNaoEncontradoException se a indicação ou o responsável informado não existir
     * @throws RegraDeNegocioException se a indicação não estiver {@code APROVADA} ou já tiver alocação
     *     (RF17-A1)
     */
    @Transactional
    public AlocacaoResponseDTO alocar(Long indicacaoId, CriarAlocacaoRequestDTO request) {
        Indicacao indicacao = indicacaoRepository.findById(indicacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Indicação não encontrada com id: " + indicacaoId));

        if (indicacao.getStatus() != StatusIndicacao.APROVADA) {
            throw new RegraDeNegocioException("Só é possível alocar aprendiz de indicação APROVADA.");
        }

        if (alocacaoRepository.existsByIndicacaoId(indicacaoId)) {
            throw new RegraDeNegocioException("Esta indicação já possui uma alocação.");
        }

        Alocacao alocacao = Alocacao.builder()
                .indicacao(indicacao)
                .areaDestino(request.areaDestino())
                .dataAlocacao(request.dataAlocacao())
                .responsavel(resolverResponsavel(request.responsavelId()))
                .status(StatusAlocacao.ATIVA)
                .build();

        alocacao = alocacaoRepository.save(alocacao);
        return alocacaoMapper.toResponse(alocacao);
    }

    private Usuario resolverResponsavel(Long responsavelId) {
        if (responsavelId == null) {
            return null;
        }

        return usuarioRepository.findById(responsavelId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Responsável não encontrado com id: " + responsavelId));
    }
}
