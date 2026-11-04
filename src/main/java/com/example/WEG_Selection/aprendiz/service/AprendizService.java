package com.example.WEG_Selection.aprendiz.service;

import com.example.WEG_Selection.aprendiz.dto.AprendizRequestDTO;
import com.example.WEG_Selection.aprendiz.dto.AprendizResponseDTO;
import com.example.WEG_Selection.aprendiz.mapper.AprendizMapper;
import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.model.AreaInteresse;
import com.example.WEG_Selection.aprendiz.model.NotaMateria;
import com.example.WEG_Selection.aprendiz.model.enums.Materia;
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

import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.URL;
import java.time.LocalDate;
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

    /**
     * Lista aprendizes de forma paginada.
     *
     * @param pageable paginação e ordenação
     * @return página de aprendizes convertidos para DTO
     */
    @Transactional(readOnly = true)
    public Page<AprendizResponseDTO> findAll(Pageable pageable) {
        return aprendizRepository.findAll(pageable)
                .map(aprendizMapper::toResponse);
    }

    /**
     * Busca um aprendiz pelo identificador.
     *
     * @param id identificador do aprendiz
     * @return aprendiz convertido para DTO
     * @throws RecursoNaoEncontradoException se o aprendiz não existir
     */
    @Transactional(readOnly = true)
    public AprendizResponseDTO findById(Long id) {
        return aprendizRepository.findById(id)
                .map(aprendizMapper::toResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aprendiz não encontrado com o id: " + id));
    }

    /**
     * Cadastra um aprendiz, resolvendo a turma e as áreas de interesse informadas.
     * Quando o status não é enviado, assume {@code ATIVO}.
     *
     * @param request dados do aprendiz
     * @return aprendiz criado convertido para DTO
     * @throws RecursoNaoEncontradoException se a turma informada não existir
     */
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

    /**
     * Atualiza os dados de um aprendiz. O status só é alterado quando enviado.
     *
     * @param id      identificador do aprendiz
     * @param request dados do aprendiz
     * @return aprendiz atualizado convertido para DTO
     * @throws RecursoNaoEncontradoException se o aprendiz ou a turma informada não existirem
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

    /**
     * Importa os aprendizes de uma turma a partir da planilha indicada por
     * {@code turma.urlPlanilha}. Aprendizes já existentes (mesma matrícula) têm a turma
     * e as notas atualizadas; a média global é recalculada a partir das notas lidas.
     *
     * @param turmaId identificador da turma
     * @return aprendizes importados convertidos para DTO
     * @throws Exception se não for possível abrir ou ler a planilha
     * @throws RecursoNaoEncontradoException se a turma não existir
     */
    @Transactional
    public List<AprendizResponseDTO> importarPlanilhaPorTurma(Long turmaId) throws Exception {
        Turma turma = turmaRepository.findById(turmaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Turma não encontrada com o id: " + turmaId));

        if (turma.getUrlPlanilha() == null || turma.getUrlPlanilha().isBlank()) {
            throw new IllegalArgumentException("A turma " + turma.getCodigo() + " não possui URL de planilha cadastrada.");
        }

        URL url = URI.create(turma.getUrlPlanilha()).toURL();

        List<Aprendiz> aprendizesLidos;
        try (InputStream inputStream = url.openStream()) {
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
     * Monta o ranking de aprendizes pela média global decrescente.
     *
     * @return aprendizes ordenados pela média global, com o score igual à média
     */
    @Transactional(readOnly = true)
    public List<AprendizResponseDTO> buscarRankingPorMediaGlobal() {
        return aprendizRepository.findAllByOrderByMediaGlobalDesc().stream()
                .map(aprendiz -> aprendizMapper.toResponseComScore(aprendiz, aprendiz.getMediaGlobal()))
                .toList();
    }

    /**
     * Lista aprendizes elegíveis para indicação por um coordenador, considerando a
     * janela de 120 dias a partir de hoje.
     *
     * @param coordenadorId identificador do coordenador
     * @return aprendizes elegíveis convertidos para DTO
     */
    @Transactional(readOnly = true)
    public List<AprendizResponseDTO> buscarElegiveisParaIndicacao(Long coordenadorId) {
        LocalDate dataLimite = LocalDate.now().plusDays(120);
        List<Aprendiz> elegiveis = aprendizRepository.findElegiveisParaIndicacao(coordenadorId, dataLimite);
        return elegiveis.stream()
                .map(aprendizMapper::toResponse)
                .toList();
    }

    /**
     * Calcula o ranking de aprendizes por pesos de matérias. O score é a média
     * ponderada das notas pelas matérias informadas, ordenada de forma decrescente.
     *
     * @param pesosVaga pesos por matéria usados no cálculo
     * @return aprendizes ordenados pelo score decrescente
     */
    @Transactional(readOnly = true)
    public List<AprendizResponseDTO> buscarRankingComPesos(Map<Materia, BigDecimal> pesosVaga) {
        List<Aprendiz> todos = aprendizRepository.findAll();

        return todos.stream()
                .map(aprendiz -> {
                    BigDecimal score = calcularScoreMatch(aprendiz, pesosVaga);
                    return aprendizMapper.toResponseComScore(aprendiz, score);
                })
                .sorted(Comparator.comparing(AprendizResponseDTO::scoreMatch, Comparator.nullsLast(Comparator.reverseOrder())))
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
        return new HashSet<>(areaInteresseRepository.findAllById(ids));
    }
}
