package com.example.WEG_Selection.conversa.service;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RequisicaoInvalidaException;
import com.example.WEG_Selection.conversa.dto.ConversaRequestDTO;
import com.example.WEG_Selection.conversa.dto.ConversaResponseDTO;
import com.example.WEG_Selection.conversa.mapper.ConversaMapper;
import com.example.WEG_Selection.conversa.model.CompetenciaTag;
import com.example.WEG_Selection.conversa.model.Conversa;
import com.example.WEG_Selection.conversa.repository.CompetenciaTagRepository;
import com.example.WEG_Selection.conversa.repository.ConversaRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.WEG_Selection.conversa.repository.ConversaSpecification;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Regras de registro e consulta das conversas com o aprendiz (spec 002).
 *
 * <p>O autor é sempre o usuário logado — nunca vem do corpo da requisição
 * (RF05-A1). As competências marcadas precisam existir e estar ativas no
 * catálogo; caso contrário a conversa é recusada com {@code 400} (RF05-A2 e
 * RF05-A8). A conversa é imutável: só existe registro e consulta, sem edição
 * nem exclusão (RF05-A3).</p>
 *
 * <p>A leitura é sempre restrita ao escopo do usuário: aprendiz de outra turma
 * devolve {@code 403} (RF05-A4 e RF06-A3). O texto da conversa é dado sensível
 * e só é devolvido a quem tem {@code CONVERSA_VISUALIZAR} (constituição, regra 4).</p>
 *
 * <p>Atende RF05-A1, RF05-A2, RF05-A3, RF05-A4, RF05-A5, RF05-A8, RF06-A1,
 * RF06-A2 e RF06-A3 (specs/002-conversas-e-interesses).</p>
 */
@Service
@RequiredArgsConstructor
public class ConversaService {

    /** Tamanho padrão da página quando o chamador não informa. */
    public static final int TAMANHO_PAGINA_PADRAO = 20;

    /** Tamanho máximo de página aceito. */
    public static final int TAMANHO_PAGINA_MAXIMO = 100;

    private final ConversaRepository conversaRepository;
    private final CompetenciaTagRepository competenciaTagRepository;
    private final EscopoService escopoService;
    private final ConversaMapper conversaMapper;

    /**
     * Registra uma conversa com o aprendiz.
     *
     * <p>A conversa nasce com {@code dataConversa} e {@code criadoEm} no instante
     * atual (as duas colunas são {@code NOT NULL} sem default no banco) e com o
     * autor siendo o usuário logado.</p>
     *
     * @param aprendizId id do aprendiz
     * @param request    assunto (opcional), conteúdo (obrigatório) e competências marcadas
     * @param autor      usuário logado que registra a conversa
     * @return a conversa registrada
     * @throws com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException se o aprendiz não existir
     * @throws com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException se o aprendiz estiver fora do escopo
     * @throws RequisicaoInvalidaException se alguma competência não existir ou estiver inativa
     */
    @Transactional
    public ConversaResponseDTO registrar(Long aprendizId, ConversaRequestDTO request, Usuario autor) {
        Aprendiz aprendiz = escopoService.exigirAprendizNoEscopo(autor, aprendizId);

        Set<CompetenciaTag> competencias = carregarCompetenciasAtivas(request.competencias());

        OffsetDateTime agora = OffsetDateTime.now();

        Conversa conversa = Conversa.builder()
                .aprendiz(aprendiz)
                .usuario(autor)
                .dataConversa(agora)
                .assunto(request.assunto())
                .conteudo(request.conteudo())
                .criadoEm(agora)
                .competencias(competencias)
                .build();

        Conversa salva = conversaRepository.save(conversa);
        return conversaMapper.toResponse(salva);
    }

    /**
     * Lista o histórico de conversas do aprendiz, mais recentes primeiro.
     *
     * <p>Filtros opcionais: período ({@code de}, {@code ate}) e competência
     * ({@code competenciaId}). Aprendiz sem histórico devolve página vazia, e
     * não erro (RF06-A2).</p>
     *
     * @param aprendizId    id do aprendiz
     * @param de            início do período ({@code AAAA-MM-DD} ou data e hora ISO-8601) ou {@code null}
     * @param ate           fim do período ({@code AAAA-MM-DD} ou data e hora ISO-8601) ou {@code null}
     * @param competenciaId competência que a conversa precisa ter marcada ou {@code null}
     * @param page          número da página (zero-based)
     * @param size          tamanho da página
     * @param usuario       usuário logado que faz a consulta
     * @return página de conversas do aprendiz
     * @throws com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException se o aprendiz não existir
     * @throws com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException se o aprendiz estiver fora do escopo
     * @throws RequisicaoInvalidaException se os filtros ou a paginação forem inválidos
     */
    @Transactional(readOnly = true)
    public Page<ConversaResponseDTO> listar(Long aprendizId,
                                            String de,
                                            String ate,
                                            Long competenciaId,
                                            int page,
                                            int size,
                                            Usuario usuario) {
        escopoService.exigirAprendizNoEscopo(usuario, aprendizId);

        OffsetDateTime inicio = parsePeriodo(de, "de", false);
        OffsetDateTime fim = parsePeriodo(ate, "ate", true);

        Pageable pageable = PageRequest.of(
                paginaValida(page),
                tamanhoValido(size),
                Sort.by(Sort.Direction.DESC, "dataConversa"));

        Page<Conversa> conversas = conversaRepository.findAll(
                ConversaSpecification.buscar(
                        aprendizId,
                        inicio,
                        fim,
                        competenciaId
                ),
                pageable
        );

        return conversas.map(conversaMapper::toResponse);
    }

    /**
     * Busca as competências marcadas e exige que todas existam e estejam ativas.
     *
     * @param ids ids informados na requisição, ou {@code null}
     * @return as competências ativas correspondentes aos ids
     * @throws RequisicaoInvalidaException se algum id não existir ou estiver inativo
     */
    private Set<CompetenciaTag> carregarCompetenciasAtivas(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new LinkedHashSet<>();
        }

        Set<Long> idsUnicos = new LinkedHashSet<>(ids);
        List<CompetenciaTag> encontradas = competenciaTagRepository
                .findAllByIdInAndAtivoTrueOrderByNomeAsc(idsUnicos);

        if (encontradas.size() != idsUnicos.size()) {
            throw new RequisicaoInvalidaException(
                    "Uma ou mais competências informadas não existem ou estão inativas no catálogo.");
        }

        return new LinkedHashSet<>(encontradas);
    }

    /**
     * Converte o filtro de período em instante, aceitando data ({@code AAAA-MM-DD})
     * ou data e hora ISO-8601. Data isolada vale o início do dia em {@code de} e o
     * fim do dia em {@code ate}; datas e horas sem fuso são lidas em UTC.
     *
     * @param valor    valor recebido na requisição, ou {@code null}
     * @param parametro nome do parâmetro, usado na mensagem de erro
     * @param fimDoDia {@code true} para interpretar a data como fim do dia
     * @return o instante correspondente, ou {@code null} quando o filtro não foi informado
     * @throws RequisicaoInvalidaException se o valor não for uma data válida
     */
    private OffsetDateTime parsePeriodo(String valor, String parametro, boolean fimDoDia) {
        if (valor == null || valor.isBlank()) {
            return null;
        }

        String texto = valor.trim();
        try {
            if (texto.length() == 10) {
                LocalDate data = LocalDate.parse(texto, DateTimeFormatter.ISO_LOCAL_DATE);
                return fimDoDia
                        ? data.atTime(LocalTime.MAX).atOffset(ZoneOffset.UTC)
                        : data.atStartOfDay().atOffset(ZoneOffset.UTC);
            }

            try {
                return OffsetDateTime.parse(texto, DateTimeFormatter.ISO_OFFSET_DATE_TIME);
            } catch (DateTimeParseException semFuso) {
                return LocalDateTime.parse(texto, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                        .atOffset(ZoneOffset.UTC);
            }
        } catch (DateTimeParseException e) {
            throw new RequisicaoInvalidaException(
                    "Parâmetro inválido: " + parametro + ". Use o formato AAAA-MM-DD ou data e hora ISO-8601.");
        }
    }

    /**
     * Valida o número da página.
     *
     * @param page número da página informado
     * @return a página válida
     * @throws RequisicaoInvalidaException se a página for negativa
     */
    private int paginaValida(int page) {
        if (page < 0) {
            throw new RequisicaoInvalidaException("Parâmetro inválido: page. O valor deve ser maior ou igual a zero.");
        }
        return page;
    }

    /**
     * Valida o tamanho da página.
     *
     * @param size tamanho da página informado
     * @return o tamanho válido
     * @throws RequisicaoInvalidaException se o tamanho estiver fora da faixa aceita
     */
    private int tamanhoValido(int size) {
        if (size <= 0) {
            throw new RequisicaoInvalidaException("Parâmetro inválido: size. O valor deve ser maior que zero.");
        }
        if (size > TAMANHO_PAGINA_MAXIMO) {
            throw new RequisicaoInvalidaException(
                    "Parâmetro inválido: size. O valor máximo é " + TAMANHO_PAGINA_MAXIMO + ".");
        }
        return size;
    }

    /**
     * Busca uma conversa específica de um aprendiz, validando o escopo do usuário.
     *
     * <p>A conversa precisa pertencer ao aprendiz informado e a turma do aprendiz
     * precisa estar no escopo do usuário; caso contrário, não é revelada
     * (constituição, regra 2). O texto só é devolvido a quem pode consultar
     * conversas (constituição, regra 4).</p>
     *
     * @param usuario    usuário logado que faz a consulta
     * @param aprendizId id do aprendiz
     * @param conversaId id da conversa
     * @return a conversa encontrada
     * @throws RecursoNaoEncontradoException se a conversa não existir ou não pertencer ao aprendiz
     * @throws com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException se o aprendiz estiver fora do escopo
     */
    @Transactional(readOnly = true)
    public ConversaResponseDTO findById(Usuario usuario, Long aprendizId, Long conversaId) {
        Conversa conversa = conversaRepository.findById(conversaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Conversa não encontrada com id: " + conversaId));

        if (!conversa.getAprendiz().getId().equals(aprendizId)) {
            throw new RecursoNaoEncontradoException("Conversa não encontrada para o aprendiz " + aprendizId);
        }

        if (!escopoService.podeAcesser(usuario, conversa.getAprendiz())) {
            throw new ForaDoEscopoException();
        }

        return conversaMapper.toResponse(conversa);
    }
}
