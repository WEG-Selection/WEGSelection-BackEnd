package com.example.WEG_Selection.aprendiz.service;

import com.example.WEG_Selection.aprendiz.dto.AreaInteresseDTO;
import com.example.WEG_Selection.aprendiz.dto.ContadorVagasAprendizDTO;
import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.model.AreaInteresse;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.aprendiz.repository.AreaInteresseRepository;
import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RequisicaoInvalidaException;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Áreas de interesse de um aprendiz (RF05-A7, specs/002-conversas-e-interesses) e o
 * contador de vagas dele.
 *
 * <p>Todas as operações exigem o aprendiz no escopo do usuário: fora do escopo → 403;
 * inexistente → 404.</p>
 */
@Service
@RequiredArgsConstructor
public class AprendizInteressesService {

    private final AprendizRepository aprendizRepository;
    private final AreaInteresseRepository areaInteresseRepository;
    private final IndicacaoRepository indicacaoRepository;
    private final EscopoService escopoService;

    /**
     * Lista as áreas de interesse do aprendiz, em ordem de nome.
     *
     * @param aprendizId id do aprendiz
     * @param usuario    usuário autenticado
     * @return áreas de interesse do aprendiz
     * @throws RecursoNaoEncontradoException se o aprendiz não existir (404)
     * @throws ForaDoEscopoException se o aprendiz estiver fora do escopo (403)
     */
    @Transactional(readOnly = true)
    public List<AreaInteresseDTO> listar(Long aprendizId, Usuario usuario) {
        return paraResposta(escopoService.exigirAprendizNoEscopo(usuario, aprendizId));
    }

    /**
     * Adiciona áreas de interesse ao aprendiz, mantendo as que ele já tem. Área repetida é
     * ignorada.
     *
     * @param aprendizId id do aprendiz
     * @param ids        áreas a adicionar
     * @param usuario    usuário autenticado
     * @return todas as áreas de interesse do aprendiz depois da inclusão
     * @throws RequisicaoInvalidaException se alguma área não existir ou estiver inativa (400)
     */
    @Transactional
    public List<AreaInteresseDTO> adicionar(Long aprendizId, Set<Long> ids, Usuario usuario) {
        Aprendiz aprendiz = escopoService.exigirAprendizNoEscopo(usuario, aprendizId);
        aprendiz.getAreasInteresse().addAll(carregarAtivas(ids));
        return paraResposta(aprendizRepository.save(aprendiz));
    }

    /**
     * Substitui o conjunto de áreas de interesse do aprendiz (RF05-A7). Lista vazia remove
     * todas.
     *
     * @param aprendizId id do aprendiz
     * @param ids        conjunto completo de áreas
     * @param usuario    usuário autenticado
     * @return as áreas de interesse do aprendiz depois da troca
     * @throws RequisicaoInvalidaException se alguma área não existir ou estiver inativa (400)
     */
    @Transactional
    public List<AreaInteresseDTO> substituir(Long aprendizId, Set<Long> ids, Usuario usuario) {
        Aprendiz aprendiz = escopoService.exigirAprendizNoEscopo(usuario, aprendizId);
        Set<AreaInteresse> novas = carregarAtivas(ids);
        aprendiz.getAreasInteresse().clear();
        aprendiz.getAreasInteresse().addAll(novas);
        return paraResposta(aprendizRepository.save(aprendiz));
    }

    /**
     * Conta as vagas do aprendiz pelas indicações dele: {@code vagas} são todas as
     * indicações menos as {@code RETIRADA}.
     *
     * @param aprendizId id do aprendiz
     * @param usuario    usuário autenticado
     * @return contador de vagas
     */
    @Transactional(readOnly = true)
    public ContadorVagasAprendizDTO contarVagas(Long aprendizId, Usuario usuario) {
        escopoService.exigirAprendizNoEscopo(usuario, aprendizId);

        Map<StatusIndicacao, Long> porStatus = new EnumMap<>(StatusIndicacao.class);
        for (StatusIndicacao status : StatusIndicacao.values()) {
            porStatus.put(status, 0L);
        }
        for (Indicacao indicacao : indicacaoRepository.findByAprendizId(aprendizId)) {
            if (indicacao.getStatus() != null) {
                porStatus.merge(indicacao.getStatus(), 1L, Long::sum);
            }
        }

        long total = porStatus.values().stream().mapToLong(Long::longValue).sum();
        long vagas = total - porStatus.get(StatusIndicacao.RETIRADA);
        long emAndamento = porStatus.get(StatusIndicacao.INDICADA) + porStatus.get(StatusIndicacao.EM_ENTREVISTA);
        return new ContadorVagasAprendizDTO(aprendizId, vagas, emAndamento,
                porStatus.get(StatusIndicacao.APROVADA), porStatus);
    }

    private Set<AreaInteresse> carregarAtivas(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new HashSet<>();
        }
        List<AreaInteresse> encontradas = areaInteresseRepository.findAllById(ids);
        boolean faltando = encontradas.size() != ids.size();
        boolean inativa = encontradas.stream().anyMatch(area -> !Boolean.TRUE.equals(area.getAtivo()));
        if (faltando || inativa) {
            throw new RequisicaoInvalidaException("Uma ou mais áreas de interesse não existem ou estão inativas.");
        }
        return new HashSet<>(encontradas);
    }

    private static List<AreaInteresseDTO> paraResposta(Aprendiz aprendiz) {
        return aprendiz.getAreasInteresse().stream()
                .map(area -> new AreaInteresseDTO(area.getId(), area.getNome()))
                .sorted(Comparator.comparing(AreaInteresseDTO::nome, Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();
    }
}
