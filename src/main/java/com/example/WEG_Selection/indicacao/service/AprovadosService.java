package com.example.WEG_Selection.indicacao.service;

import com.example.WEG_Selection.alocacao.model.Alocacao;
import com.example.WEG_Selection.alocacao.repository.AlocacaoRepository;
import com.example.WEG_Selection.aprendiz.mapper.AprendizMapper;
import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.indicacao.dto.AprovadoDetalheDTO;
import com.example.WEG_Selection.indicacao.dto.AprovadoResumoDTO;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.matching.model.TextoNormalizado;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.model.enums.Turno;
import com.example.WEG_Selection.usuario.model.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Aprendizes aprovados (RF15-A4, specs/005-indicacoes-entrevistas-alocacao): lista com
 * filtros e detalhe com aprendiz, vaga, contratação e "por que foi indicado".
 *
 * <p>Um aprovado é uma indicação {@code APROVADA}. Só entram aprendizes no escopo do usuário
 * (Gestão CTW e administrador veem todos). Os filtros são aplicados em memória sobre as
 * indicações aprovadas, que são poucas por natureza; se o volume crescer, levar para a
 * consulta.</p>
 */
@Service
@RequiredArgsConstructor
public class AprovadosService {

    private final IndicacaoRepository indicacaoRepository;
    private final OportunidadeRepository oportunidadeRepository;
    private final AlocacaoRepository alocacaoRepository;
    private final AprendizMapper aprendizMapper;
    private final EscopoService escopoService;

    /**
     * Lista os aprovados, mais recentes primeiro.
     *
     * @param busca    trecho do nome do aprendiz ou do título da vaga (sem diferenciar acento)
     * @param turmaId  filtro opcional por turma
     * @param cursoId  filtro opcional por curso
     * @param turno    filtro opcional pelo turno da turma
     * @param pageable paginação
     * @param usuario  usuário autenticado
     * @return página de aprovados
     */
    @Transactional(readOnly = true)
    public Page<AprovadoResumoDTO> listar(String busca, Long turmaId, Long cursoId, Turno turno,
                                          Pageable pageable, Usuario usuario) {
        boolean todos = escopoService.leTodosOsAprendizes(usuario);
        Set<Long> cursoIds = todos ? Set.of() : escopoService.cursoIdsNoEscopo(usuario);

        List<Indicacao> aprovadas = indicacaoRepository.findComAprendizPorStatus(StatusIndicacao.APROVADA).stream()
                .filter(i -> todos || cursoIds.contains(cursoId(i.getAprendiz())))
                .filter(i -> turmaId == null || turmaId.equals(turmaId(i.getAprendiz())))
                .filter(i -> cursoId == null || cursoId.equals(cursoId(i.getAprendiz())))
                .filter(i -> turno == null || turno == turno(i.getAprendiz()))
                .toList();

        Map<Long, Oportunidade> vagas = oportunidadeRepository.findAllById(
                        aprovadas.stream().map(Indicacao::getOportunidadeId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Oportunidade::getId, Function.identity()));

        List<Indicacao> filtradas = aprovadas.stream()
                .filter(i -> busca == null || busca.isBlank()
                        || contemTrecho(i.getAprendiz().getNomeCompleto(), busca)
                        || contemTrecho(titulo(vagas.get(i.getOportunidadeId())), busca))
                .sorted(Comparator.comparing(Indicacao::getAtualizadoEm,
                        Comparator.nullsLast(Comparator.<OffsetDateTime>reverseOrder())))
                .toList();

        int inicio = (int) Math.min(pageable.getOffset(), filtradas.size());
        int fim = Math.min(inicio + pageable.getPageSize(), filtradas.size());
        List<Indicacao> pagina = filtradas.subList(inicio, fim);

        Set<Long> alocadas = pagina.isEmpty() ? Set.of()
                : alocacaoRepository.findIndicacaoIdsAlocadas(pagina.stream().map(Indicacao::getId).toList());

        List<AprovadoResumoDTO> itens = pagina.stream()
                .map(i -> resumo(i, vagas.get(i.getOportunidadeId()), alocadas.contains(i.getId())))
                .toList();
        return new PageImpl<>(itens, pageable, filtradas.size());
    }

    /**
     * Detalha um aprovado.
     *
     * @param indicacaoId id da indicação aprovada
     * @param usuario     usuário autenticado
     * @return detalhe do aprovado
     * @throws RecursoNaoEncontradoException se a indicação não existir ou não estiver aprovada (404)
     * @throws ForaDoEscopoException se o aprendiz estiver fora do escopo do usuário (403)
     */
    @Transactional(readOnly = true)
    public AprovadoDetalheDTO detalhar(Long indicacaoId, Usuario usuario) {
        Indicacao indicacao = indicacaoRepository.findById(indicacaoId)
                .filter(i -> i.getStatus() == StatusIndicacao.APROVADA)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aprovado não encontrado: " + indicacaoId));
        if (!escopoService.podeAcesser(usuario, indicacao.getAprendiz())) {
            throw new ForaDoEscopoException();
        }

        AprovadoDetalheDTO.Vaga vaga = oportunidadeRepository.findById(indicacao.getOportunidadeId())
                .map(o -> new AprovadoDetalheDTO.Vaga(o.getId(), o.getTitulo(), o.getArea(), o.getLocalTrabalho(),
                        o.getTurno(), o.getResponsavelNome(), o.getResponsavelEmail()))
                .orElse(null);
        AprovadoDetalheDTO.Contratacao contratacao = alocacaoRepository.findByIndicacaoId(indicacao.getId())
                .map(AprovadosService::contratacao)
                .orElse(null);
        AprovadoDetalheDTO.PorQueIndicado porQue = new AprovadoDetalheDTO.PorQueIndicado(
                indicacao.getRankingScore(),
                indicacao.getPerfilPesos(),
                indicacao.getComposicaoScore() == null ? Map.of() : indicacao.getComposicaoScore(),
                indicacao.getCoordenador() == null ? null : indicacao.getCoordenador().getNome(),
                indicacao.getCriadaEm());

        return new AprovadoDetalheDTO(indicacao.getId(), aprendizMapper.toResponse(indicacao.getAprendiz()),
                vaga, contratacao, porQue);
    }

    private static AprovadoDetalheDTO.Contratacao contratacao(Alocacao alocacao) {
        return new AprovadoDetalheDTO.Contratacao(alocacao.getId(), alocacao.getAreaDestino(),
                alocacao.getDataAlocacao(), alocacao.getStatus(),
                alocacao.getResponsavel() == null ? null : alocacao.getResponsavel().getNome());
    }

    private static AprovadoResumoDTO resumo(Indicacao indicacao, Oportunidade vaga, boolean alocado) {
        Aprendiz aprendiz = indicacao.getAprendiz();
        Turma turma = aprendiz.getTurma();
        return new AprovadoResumoDTO(
                indicacao.getId(),
                aprendiz.getId(),
                aprendiz.getNomeCompleto(),
                aprendiz.getMatricula(),
                turma == null ? null : turma.getId(),
                turma == null ? null : turma.getCodigo(),
                turma == null || turma.getCurso() == null ? null : turma.getCurso().getNome(),
                turma == null ? null : turma.getTurno(),
                indicacao.getOportunidadeId(),
                titulo(vaga),
                indicacao.getAtualizadoEm(),
                alocado);
    }

    /** Busca por trecho, sem diferenciar maiúsculas nem acentos. */
    private static boolean contemTrecho(String texto, String trecho) {
        return TextoNormalizado.de(texto).contains(TextoNormalizado.de(trecho));
    }

    private static String titulo(Oportunidade vaga) {
        return vaga == null ? null : vaga.getTitulo();
    }

    private static Long turmaId(Aprendiz aprendiz) {
        return aprendiz.getTurma() == null ? null : aprendiz.getTurma().getId();
    }

    private static Long cursoId(Aprendiz aprendiz) {
        return aprendiz.getTurma() == null || aprendiz.getTurma().getCurso() == null
                ? null : aprendiz.getTurma().getCurso().getId();
    }

    private static Turno turno(Aprendiz aprendiz) {
        return aprendiz.getTurma() == null ? null : aprendiz.getTurma().getTurno();
    }
}
