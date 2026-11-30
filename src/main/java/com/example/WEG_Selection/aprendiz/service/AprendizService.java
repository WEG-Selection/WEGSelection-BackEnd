package com.example.WEG_Selection.aprendiz.service;

import com.example.WEG_Selection.aprendiz.dto.AprendizRequestDTO;
import com.example.WEG_Selection.aprendiz.dto.AprendizResponseDTO;
import com.example.WEG_Selection.aprendiz.mapper.AprendizMapper;
import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.model.AreaInteresse;
import com.example.WEG_Selection.aprendiz.model.NotaMateria;
import com.example.WEG_Selection.aprendiz.model.enums.StatusAprendiz;
import com.example.WEG_Selection.aprendiz.model.enums.Materia;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.aprendiz.repository.AreaInteresseRepository;
import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.compartilhado.exception.ConflitoException;
import com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RequisicaoInvalidaException;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.model.enums.Status;
import com.example.WEG_Selection.turma.repository.TurmaRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Regras de cadastro, consulta, atualização, importação e ranking de aprendizes.
 * Mantém o vínculo com a turma, as áreas de interesse e as notas, calculando a média
 * global a partir das notas importadas.
 *
 * <p>Atende RF03, RF04, RF07 e RF19 (specs/001-aprendizes-e-turmas) e, nos rankings,
 * RF12/RF13 (specs/004-matching).</p>
 */
@Service
@RequiredArgsConstructor
public class AprendizService {

    private final AprendizRepository aprendizRepository;
    private final AreaInteresseRepository areaInteresseRepository;
    private final TurmaRepository turmaRepository;
    private final AprendizMapper aprendizMapper;
    private final ExcelImportService excelImportService;
    private final EscopoService escopoService;
    private final LeitorPlanilhaRemota leitorPlanilhaRemota;

    /**
     * Lista aprendizes de forma paginada, respeitando o escopo do usuário: o coordenador
     * vê só os aprendizes dos cursos das suas turmas e, sem turmas, recebe página vazia;
     * quem lê todos os aprendizes (ver {@link EscopoService#leTodosOsAprendizes}) recebe a
     * lista completa. Fora do escopo, os itens são omitidos (RF04-A3).
     *
     * @param pageable paginação e ordenação
     * @param usuario  usuário autenticado
     * @return página de aprendizes convertidos para DTO
     */
    @Transactional(readOnly = true)
    public Page<AprendizResponseDTO> findAll(Pageable pageable, Usuario usuario) {
        if (escopoService.leTodosOsAprendizes(usuario)) {
            return aprendizRepository.findAll(pageable).map(aprendizMapper::toResponse);
        }
        Set<Long> cursoIds = escopoService.cursoIdsNoEscopo(usuario);
        if (cursoIds.isEmpty()) {
            return Page.empty(pageable);
        }
        return aprendizRepository.findByTurmaCursoIdIn(cursoIds, pageable)
                .map(aprendizMapper::toResponse);
    }

    /**
     * Busca um aprendiz pelo identificador, exigindo que ele esteja no escopo do usuário.
     *
     * @param id      identificador do aprendiz
     * @param usuario usuário autenticado
     * @return aprendiz convertido para DTO
     * @throws RecursoNaoEncontradoException se o aprendiz não existir
     * @throws ForaDoEscopoException se o aprendiz estiver fora do escopo do usuário (RF04-A3)
     */
    @Transactional(readOnly = true)
    public AprendizResponseDTO findById(Long id, Usuario usuario) {
        return aprendizMapper.toResponse(escopoService.exigirAprendizNoEscopo(usuario, id));
    }

    /**
     * Cadastra um aprendiz manualmente (formulário do front). Confere, nesta ordem: CPF bem
     * formado, turma existente, escopo do usuário sobre a turma, turma aberta e unicidade de
     * CPF e matrícula. Quando o status não é enviado, assume {@code ATIVO}.
     *
     * <p>Atende RF03-A1, RF03-A2, RF03-A3 e RF03-A4 (specs/001-aprendizes-e-turmas).</p>
     *
     * @param request dados do aprendiz
     * @param usuario usuário autenticado que faz o cadastro
     * @return aprendiz criado convertido para DTO (CPF mascarado)
     * @throws RequisicaoInvalidaException se o CPF for inválido ou se a turma ou alguma área
     *                                     de interesse não existir
     * @throws ForaDoEscopoException se a turma estiver fora do escopo do usuário
     * @throws ConflitoException se a turma estiver {@code CANCELADA}/{@code FINALIZADA} ou se o
     *                           CPF ou a matrícula já estiverem em uso
     */
    @Transactional
    public AprendizResponseDTO create(AprendizRequestDTO request, Usuario usuario) {
        String cpf = normalizarCpf(request.cpf());
        String matricula = request.matricula().strip();

        Turma turma = turmaRepository.findById(request.turmaId())
                .orElseThrow(() -> new RequisicaoInvalidaException("Turma não encontrada com o id: " + request.turmaId()));
        escopoService.exigirTurmaNoEscopo(usuario, turma);
        exigirTurmaAbertaParaCadastro(turma);

        exigirCpfDisponivel(cpf, null);
        exigirMatriculaDisponivel(matricula, null);

        Set<AreaInteresse> areasInteresse = carregarAreasInteresse(request.areasInteresseIds());

        Aprendiz aprendiz = Aprendiz.builder()
                .nomeCompleto(request.nomeCompleto().strip())
                .cpf(cpf)
                .dataNascimento(request.dataNascimento())
                .email(request.email())
                .telefone(request.telefone())
                .endereco(request.endereco())
                .matricula(matricula)
                .turma(turma)
                .moduloAtual(request.moduloAtual())
                .mediaGlobal(request.mediaGlobal())
                .frequenciaPercentual(request.frequenciaPercentual())
                .status(request.status() != null ? request.status() : StatusAprendiz.ATIVO)
                .indicado(false)
                .dataInicioCurso(request.dataInicioCurso())
                .dataFimCurso(request.dataFimCurso())
                .areasInteresse(areasInteresse)
                .build();

        aprendiz = aprendizRepository.save(aprendiz);
        return aprendizMapper.toResponse(aprendiz);
    }

    /**
     * Atualiza os dados de um aprendiz. O status só é alterado quando enviado e, como o CPF
     * volta sempre mascarado nas respostas, CPF não informado mantém o atual.
     *
     * @param id      identificador do aprendiz
     * @param request dados do aprendiz
     * @return aprendiz atualizado convertido para DTO
     * @throws RecursoNaoEncontradoException se o aprendiz ou a turma informada não existirem
     * @throws RequisicaoInvalidaException se o CPF for inválido ou alguma área de interesse não existir
     * @throws ConflitoException se o CPF ou a matrícula já forem de outro aprendiz
     */
    @Transactional
    public AprendizResponseDTO update(Long id, AprendizRequestDTO request) {
        Aprendiz aprendiz = aprendizRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aprendiz não encontrado com o id: " + id));

        Turma turma = null;
        if (request.turmaId() != null) {
            turma = turmaRepository.findById(request.turmaId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Turma não encontrada com o id: " + request.turmaId()));
        }

        String cpf = normalizarCpf(request.cpf());
        String matricula = request.matricula().strip();
        exigirCpfDisponivel(cpf, id);
        exigirMatriculaDisponivel(matricula, id);

        Set<AreaInteresse> areasInteresse = carregarAreasInteresse(request.areasInteresseIds());

        aprendiz.setNomeCompleto(request.nomeCompleto().strip());
        if (cpf != null) {
            aprendiz.setCpf(cpf);
        }
        aprendiz.setDataNascimento(request.dataNascimento());
        aprendiz.setEmail(request.email());
        aprendiz.setTelefone(request.telefone());
        aprendiz.setEndereco(request.endereco());
        aprendiz.setMatricula(matricula);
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

    /**
     * Importa os aprendizes de uma turma a partir da planilha indicada por
     * {@code turma.urlPlanilha}. Aprendizes já existentes (mesma matrícula) têm a turma
     * e as notas atualizadas; a média global é recalculada a partir das notas lidas.
     *
     * <p>Exige que a turma esteja no escopo do usuário (RF03-A4). O download passa pelo
     * {@link LeitorPlanilhaRemota}: só {@code https} para host público, sem seguir
     * redirecionamento, com timeout e limite de tamanho (N-05).</p>
     *
     * @param turmaId identificador da turma
     * @param usuario usuário autenticado
     * @return aprendizes importados convertidos para DTO
     * @throws Exception se não for possível ler a planilha
     * @throws RecursoNaoEncontradoException se a turma não existir
     * @throws ForaDoEscopoException se a turma estiver fora do escopo do usuário
     * @throws RequisicaoInvalidaException se a turma não tiver URL, a URL não for permitida ou o download falhar
     */
    @Transactional
    public List<AprendizResponseDTO> importarPlanilhaPorTurma(Long turmaId, Usuario usuario) throws Exception {
        Turma turma = turmaRepository.findById(turmaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Turma não encontrada com o id: " + turmaId));
        escopoService.exigirTurmaNoEscopo(usuario, turma);

        List<Aprendiz> aprendizesLidos;
        try (InputStream inputStream = leitorPlanilhaRemota.baixar(turma.getUrlPlanilha())) {
            aprendizesLidos = excelImportService.importarPlanilha(inputStream);
        }

        List<Aprendiz> aprendizesSalvos = new ArrayList<>();

        for (Aprendiz lido : aprendizesLidos) {
            Optional<Aprendiz> existente = aprendizRepository.findByMatricula(lido.getMatricula());
            Aprendiz aprendizParaSalvar;

            if (existente.isPresent()) {
                aprendizParaSalvar = existente.get();
                aprendizParaSalvar.setTurma(turma);
                aprendizParaSalvar.getNotas().clear();
                aprendizParaSalvar.getNotas().addAll(lido.getNotas());
            } else {
                aprendizParaSalvar = lido;
                aprendizParaSalvar.setTurma(turma);
                if (aprendizParaSalvar.getStatus() == null) {
                    aprendizParaSalvar.setStatus(StatusAprendiz.ATIVO);
                }
                if (aprendizParaSalvar.getIndicado() == null) {
                    aprendizParaSalvar.setIndicado(false);
                }
            }

            // Calcula a Média Global automaticamente com base nas notas importadas da planilha
            BigDecimal mediaCalculada = calcularMediaGlobal(aprendizParaSalvar.getNotas());
            aprendizParaSalvar.setMediaGlobal(mediaCalculada);

            aprendizesSalvos.add(aprendizRepository.save(aprendizParaSalvar));
        }

        return aprendizesSalvos.stream()
                .map(aprendizMapper::toResponse)
                .toList();
    }

    /**
     * Monta o ranking de aprendizes pela média global decrescente, só com os aprendizes
     * no escopo do usuário.
     *
     * @param usuario usuário autenticado
     * @return aprendizes ordenados pela média global, com o score igual à média
     */
    @Transactional(readOnly = true)
    public List<AprendizResponseDTO> buscarRankingPorMediaGlobal(Usuario usuario) {
        return noEscopo(aprendizRepository.findAllOrdenadosPorMediaGlobal(), usuario).stream()
                .map(aprendiz -> aprendizMapper.toResponseComScore(aprendiz, aprendiz.getMediaGlobal()))
                .toList();
    }

    /**
     * Calcula o ranking de aprendizes por pesos de matérias. O score é a média
     * ponderada das notas pelas matérias informadas, ordenada de forma decrescente. Só
     * entram os aprendizes no escopo do usuário.
     *
     * @param pesosVaga pesos por matéria usados no cálculo
     * @param usuario   usuário autenticado
     * @return aprendizes ordenados pelo score decrescente
     */
    @Transactional(readOnly = true)
    public List<AprendizResponseDTO> buscarRankingComPesos(Map<Materia, BigDecimal> pesosVaga, Usuario usuario) {
        List<Aprendiz> todos = noEscopo(aprendizRepository.findAll(), usuario);

        return todos.stream()
                .map(aprendiz -> {
                    BigDecimal score = calcularScoreMatch(aprendiz, pesosVaga);
                    return aprendizMapper.toResponseComScore(aprendiz, score);
                })
                .sorted(Comparator.comparing(AprendizResponseDTO::scoreMatch, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    /**
     * Mantém só os aprendizes no escopo do usuário, preservando a ordem recebida. Os
     * cursos do escopo são consultados uma única vez.
     */
    private List<Aprendiz> noEscopo(List<Aprendiz> aprendizes, Usuario usuario) {
        if (escopoService.leTodosOsAprendizes(usuario)) {
            return aprendizes;
        }
        Set<Long> cursoIds = escopoService.cursoIdsNoEscopo(usuario);
        return aprendizes.stream()
                .filter(a -> a.getTurma() != null
                        && a.getTurma().getCurso() != null
                        && cursoIds.contains(a.getTurma().getCurso().getId()))
                .toList();
    }

    private BigDecimal calcularMediaGlobal(List<NotaMateria> notas) {
        if (notas == null || notas.isEmpty()) {
            return null;
        }
        BigDecimal soma = BigDecimal.ZERO;
        int quantidade = 0;

        for (NotaMateria nm : notas) {
            if (nm.getNota() != null) {
                soma = soma.add(nm.getNota());
                quantidade++;
            }
        }

        if (quantidade == 0) return null;

        return soma.divide(BigDecimal.valueOf(quantidade), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal calcularScoreMatch(Aprendiz aprendiz, Map<Materia, BigDecimal> pesosVaga) {
        if (pesosVaga == null || pesosVaga.isEmpty()) return BigDecimal.ZERO;

        Map<Materia, BigDecimal> mapaNotasAluno = new HashMap<>();
        for (NotaMateria nm : aprendiz.getNotas()) {
            mapaNotasAluno.put(nm.getMateria(), nm.getNota());
        }

        BigDecimal somaPonderada = BigDecimal.ZERO;
        BigDecimal somaPesos = BigDecimal.ZERO;

        for (Map.Entry<Materia, BigDecimal> entry : pesosVaga.entrySet()) {
            Materia materia = entry.getKey();
            BigDecimal peso = entry.getValue();
            BigDecimal nota = mapaNotasAluno.getOrDefault(materia, BigDecimal.ZERO);

            somaPonderada = somaPonderada.add(nota.multiply(peso));
            somaPesos = somaPesos.add(peso);
        }

        if (somaPesos.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
        return somaPonderada.divide(somaPesos, 2, RoundingMode.HALF_UP);
    }

    private Set<AreaInteresse> carregarAreasInteresse(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new HashSet<>();
        }
        List<AreaInteresse> encontradas = areaInteresseRepository.findAllById(ids);
        if (encontradas.size() != ids.size()) {
            throw new RequisicaoInvalidaException("Uma ou mais áreas de interesse informadas não existem.");
        }
        return new HashSet<>(encontradas);
    }

    private void exigirTurmaAbertaParaCadastro(Turma turma) {
        if (turma.getStatus() == Status.CANCELADA || turma.getStatus() == Status.FINALIZADA) {
            throw new ConflitoException("A turma " + turma.getCodigo() + " está "
                    + turma.getStatus() + " e não aceita novos aprendizes.");
        }
    }

    private void exigirCpfDisponivel(String cpf, Long aprendizId) {
        if (cpf == null) {
            return;
        }
        boolean emUso = aprendizId == null
                ? aprendizRepository.existsByCpf(cpf)
                : aprendizRepository.existsByCpfAndIdNot(cpf, aprendizId);
        if (emUso) {
            // A mensagem não repete o CPF (constituição, regra 4).
            throw new ConflitoException("Já existe aprendiz cadastrado com este CPF.");
        }
    }

    private void exigirMatriculaDisponivel(String matricula, Long aprendizId) {
        boolean emUso = aprendizId == null
                ? aprendizRepository.existsByMatricula(matricula)
                : aprendizRepository.existsByMatriculaAndIdNot(matricula, aprendizId);
        if (emUso) {
            throw new ConflitoException("Já existe aprendiz cadastrado com a matrícula " + matricula + ".");
        }
    }

    /**
     * Normaliza o CPF para só dígitos (aceita com ou sem pontuação) e confere os dígitos
     * verificadores.
     *
     * <p>Atende RF03-A2 (specs/001-aprendizes-e-turmas).</p>
     *
     * @param cpf CPF como digitado; pode ser {@code null} ou vazio
     * @return CPF com 11 dígitos, ou {@code null} se não foi informado
     * @throws RequisicaoInvalidaException se o CPF não tiver 11 dígitos válidos
     */
    static String normalizarCpf(String cpf) {
        if (cpf == null || cpf.isBlank()) {
            return null;
        }
        String digitos = cpf.replaceAll("\\D", "");
        if (!cpfValido(digitos)) {
            throw new RequisicaoInvalidaException("CPF inválido: informe os 11 dígitos de um CPF válido.");
        }
        return digitos;
    }

    private static boolean cpfValido(String digitos) {
        if (digitos.length() != 11 || digitos.chars().distinct().count() == 1) {
            return false;
        }
        return digitoVerificador(digitos, 9) == digitos.charAt(9) - '0'
                && digitoVerificador(digitos, 10) == digitos.charAt(10) - '0';
    }

    private static int digitoVerificador(String digitos, int quantidade) {
        int soma = 0;
        for (int i = 0; i < quantidade; i++) {
            soma += (digitos.charAt(i) - '0') * (quantidade + 1 - i);
        }
        int resto = (soma * 10) % 11;
        return resto == 10 ? 0 : resto;
    }
}