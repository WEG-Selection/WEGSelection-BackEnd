package com.example.WEG_Selection.matching.service;

import com.example.WEG_Selection.matching.dto.CandidatoRanqueadoDTO;
import com.example.WEG_Selection.matching.dto.ComposicaoDTO;
import com.example.WEG_Selection.matching.dto.CriterioDTO;
import com.example.WEG_Selection.matching.dto.RequisitoAvaliadoDTO;
import com.example.WEG_Selection.matching.model.CandidatoMatching;
import com.example.WEG_Selection.matching.model.RequisitoMatching;
import com.example.WEG_Selection.matching.model.TextoNormalizado;
import com.example.WEG_Selection.matching.model.enums.PerfilPesos;
import com.example.WEG_Selection.matching.model.enums.StatusRequisito;
import com.example.WEG_Selection.oportunidade.model.enums.TipoRequisito;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Collator;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Cálculo determinístico do matching por critérios, sem IA: mesma entrada, mesma saída.
 * É lógica pura (sem banco, rede nem estado), por isso é testada isoladamente.
 *
 * <p>Score de 0 a 100 = média relevante + obrigatórios atendidos + desejáveis atendidos +
 * média global, cada critério com o peso do {@link PerfilPesos} escolhido. Um requisito
 * obrigatório {@code NAO_ATENDE} elimina o aprendiz; {@code SEM_NOTA} e
 * {@code SEM_REGISTRO} não pontuam, não eliminam e geram alerta.</p>
 *
 * <p>Atende a seção 4, RF12-A3, RF12-A6, RF12-A7 e RF12-A10 (specs/004-matching).</p>
 */
@Component
public class CalculadoraMatching {

    private static final BigDecimal DEZ = BigDecimal.TEN;
    private static final Locale PT_BR = Locale.of("pt", "BR");

    /**
     * Avaliação de um aprendiz, antes de entrar no ranking.
     *
     * @param candidato      dados usados no cálculo
     * @param eliminado      se algum requisito obrigatório não foi atendido
     * @param score          score de 0 a 100
     * @param mediaRelevante média nas disciplinas da vaga
     * @param composicao     pontos por critério
     * @param requisitos     situação em cada requisito
     * @param alertas        avisos que não eliminam
     */
    public record Avaliacao(
            CandidatoMatching candidato,
            boolean eliminado,
            int score,
            BigDecimal mediaRelevante,
            ComposicaoDTO composicao,
            List<RequisitoAvaliadoDTO> requisitos,
            List<String> alertas
    ) {}

    /**
     * Resultado do ranking.
     *
     * @param candidatos candidatos ordenados, sem os eliminados
     * @param eliminados quantidade de eliminados
     */
    public record Ranking(List<CandidatoRanqueadoDTO> candidatos, int eliminados) {}

    /**
     * Avalia todos os aprendizes e devolve o ranking: score decrescente e, no empate, nome
     * de A a Z; posições sequenciais e destaque só para o 1º (RF12-A6).
     *
     * @param candidatos aprendizes elegíveis
     * @param requisitos requisitos da vaga
     * @param perfil     perfil de pesos
     * @return candidatos ranqueados e quantidade de eliminados
     */
    public Ranking ranquear(List<CandidatoMatching> candidatos, List<RequisitoMatching> requisitos, PerfilPesos perfil) {
        Collator collator = Collator.getInstance(PT_BR);
        collator.setStrength(Collator.PRIMARY);

        List<Avaliacao> aprovados = new ArrayList<>();
        int eliminados = 0;
        for (CandidatoMatching candidato : candidatos) {
            Avaliacao avaliacao = avaliar(candidato, requisitos, perfil);
            if (avaliacao.eliminado()) {
                eliminados++;
            } else {
                aprovados.add(avaliacao);
            }
        }

        aprovados.sort(Comparator.comparingInt(Avaliacao::score).reversed()
                .thenComparing(a -> a.candidato().nome() == null ? "" : a.candidato().nome(), collator)
                .thenComparing(a -> a.candidato().aprendizId(), Comparator.nullsLast(Comparator.naturalOrder())));

        List<CandidatoRanqueadoDTO> ranking = new ArrayList<>();
        for (int i = 0; i < aprovados.size(); i++) {
            Avaliacao a = aprovados.get(i);
            CandidatoMatching c = a.candidato();
            ranking.add(new CandidatoRanqueadoDTO(
                    i + 1, i == 0, c.aprendizId(), c.nome(), c.matricula(), c.turma(), a.score(),
                    c.mediaGlobal(), a.mediaRelevante(), a.composicao(), a.requisitos(), a.alertas()));
        }
        return new Ranking(ranking, eliminados);
    }

    /**
     * Calcula o score e a situação de um aprendiz em cada requisito.
     *
     * @param candidato  dados do aprendiz
     * @param requisitos requisitos da vaga
     * @param perfil     perfil de pesos
     * @return a avaliação do aprendiz
     */
    public Avaliacao avaliar(CandidatoMatching candidato, List<RequisitoMatching> requisitos, PerfilPesos perfil) {
        List<String> alertas = new ArrayList<>();
        List<RequisitoAvaliadoDTO> avaliados = new ArrayList<>();
        Map<String, BigDecimal> notasDaVaga = new LinkedHashMap<>();
        boolean vagaTemTecnico = false;
        boolean eliminado = false;
        int obrigatoriosTotal = 0;
        int obrigatoriosAtendidos = 0;
        int desejaveisTotal = 0;
        int desejaveisAtendidos = 0;

        for (RequisitoMatching requisito : requisitos) {
            RequisitoAvaliadoDTO avaliado;
            if (requisito.tipo() == TipoRequisito.TECNICO) {
                vagaTemTecnico = true;
                avaliado = avaliarTecnico(candidato, requisito, notasDaVaga);
            } else {
                avaliado = avaliarComportamental(candidato, requisito);
            }
            avaliados.add(avaliado);

            if (avaliado.status() == StatusRequisito.SEM_NOTA || avaliado.status() == StatusRequisito.SEM_REGISTRO) {
                alertas.add(avaliado.status().name() + ": " + requisito.descricao());
            }
            boolean atende = avaliado.status() == StatusRequisito.ATENDE;
            if (requisito.obrigatorio()) {
                obrigatoriosTotal++;
                if (atende) obrigatoriosAtendidos++;
                if (avaliado.status() == StatusRequisito.NAO_ATENDE) eliminado = true;
            } else {
                desejaveisTotal++;
                if (atende) desejaveisAtendidos++;
            }
        }

        BigDecimal mediaGlobal = candidato.mediaGlobal();
        if (mediaGlobal == null) {
            alertas.add("SEM_MEDIA_GLOBAL");
            mediaGlobal = BigDecimal.ZERO;
        }

        BigDecimal mediaRelevante;
        if (notasDaVaga.isEmpty()) {
            mediaRelevante = mediaGlobal;
            if (vagaTemTecnico) {
                alertas.add("USOU_MEDIA_GLOBAL");
            }
        } else {
            mediaRelevante = media(notasDaVaga.values());
        }

        BigDecimal pontosMediaRelevante = proporcao(perfil.getMediaRelevante(), mediaRelevante, DEZ);
        BigDecimal pontosObrigatorios = fatia(perfil.getObrigatorios(), obrigatoriosAtendidos, obrigatoriosTotal);
        BigDecimal pontosDesejaveis = fatia(perfil.getDesejaveis(), desejaveisAtendidos, desejaveisTotal);
        BigDecimal pontosMediaGlobal = proporcao(perfil.getMediaGlobal(), mediaGlobal, DEZ);

        BigDecimal total = pontosMediaRelevante.add(pontosObrigatorios).add(pontosDesejaveis).add(pontosMediaGlobal);
        int score = Math.max(0, Math.min(100, total.setScale(0, RoundingMode.HALF_UP).intValue()));

        ComposicaoDTO composicao = new ComposicaoDTO(
                new CriterioDTO(umaCasa(pontosMediaRelevante), perfil.getMediaRelevante()),
                new CriterioDTO(umaCasa(pontosObrigatorios), perfil.getObrigatorios()),
                new CriterioDTO(umaCasa(pontosDesejaveis), perfil.getDesejaveis()),
                new CriterioDTO(umaCasa(pontosMediaGlobal), perfil.getMediaGlobal()));

        return new Avaliacao(candidato, eliminado, score, mediaRelevante.setScale(2, RoundingMode.HALF_UP),
                composicao, avaliados, alertas);
    }

    /**
     * Requisito técnico: média das notas nas disciplinas ligadas, ignorando as sem nota.
     * Nenhuma nota → {@code SEM_NOTA}; média ≥ mínimo → {@code ATENDE}; abaixo → {@code NAO_ATENDE}.
     */
    private RequisitoAvaliadoDTO avaliarTecnico(CandidatoMatching candidato, RequisitoMatching requisito,
                                                Map<String, BigDecimal> notasDaVaga) {
        List<String> partes = new ArrayList<>();
        List<BigDecimal> notas = new ArrayList<>();
        for (String disciplina : requisito.disciplinas()) {
            String chave = TextoNormalizado.de(disciplina);
            BigDecimal nota = candidato.notasPorDisciplina() == null ? null : candidato.notasPorDisciplina().get(chave);
            if (nota == null) {
                partes.add(disciplina + " sem nota");
            } else {
                notas.add(nota);
                notasDaVaga.putIfAbsent(chave, nota);
                partes.add(disciplina + " " + formatar(nota));
            }
        }

        StatusRequisito status;
        if (notas.isEmpty()) {
            status = StatusRequisito.SEM_NOTA;
        } else {
            BigDecimal minimo = requisito.notaMinima() == null ? BigDecimal.ZERO : requisito.notaMinima();
            status = media(notas).compareTo(minimo) >= 0 ? StatusRequisito.ATENDE : StatusRequisito.NAO_ATENDE;
        }
        String detalhe = String.join(" · ", partes)
                + (requisito.notaMinima() == null ? "" : " · mínimo " + formatar(requisito.notaMinima()));
        return new RequisitoAvaliadoDTO(requisito.id(), requisito.descricao(), requisito.tipo(),
                requisito.obrigatorio(), status, detalhe, null, List.of());
    }

    /**
     * Requisito comportamental: ao menos uma evidência nas conversas → {@code ATENDE};
     * nenhuma → {@code SEM_REGISTRO} ("falta de registro não é falta de competência").
     */
    private RequisitoAvaliadoDTO avaliarComportamental(CandidatoMatching candidato, RequisitoMatching requisito) {
        int evidencias = candidato.evidenciasPorRequisito() == null ? 0
                : candidato.evidenciasPorRequisito().getOrDefault(requisito.id(), 0);
        List<String> trechos = candidato.trechosPorRequisito() == null ? List.of()
                : candidato.trechosPorRequisito().getOrDefault(requisito.id(), List.of());
        StatusRequisito status = evidencias > 0 ? StatusRequisito.ATENDE : StatusRequisito.SEM_REGISTRO;
        String detalhe = evidencias > 0
                ? evidencias + (evidencias == 1 ? " conversa com evidência" : " conversas com evidência")
                : "Nenhum registro nas conversas (falta de registro não é falta de competência)";
        return new RequisitoAvaliadoDTO(requisito.id(), requisito.descricao(), requisito.tipo(),
                requisito.obrigatorio(), status, detalhe, evidencias, trechos);
    }

    /** Peso × atendidos ÷ total; sem requisitos daquele tipo, a fatia sai integral. */
    private static BigDecimal fatia(int peso, int atendidos, int total) {
        if (total == 0) {
            return BigDecimal.valueOf(peso);
        }
        return proporcao(peso, BigDecimal.valueOf(atendidos), BigDecimal.valueOf(total));
    }

    private static BigDecimal proporcao(int peso, BigDecimal valor, BigDecimal escala) {
        return BigDecimal.valueOf(peso).multiply(valor).divide(escala, 6, RoundingMode.HALF_UP);
    }

    private static BigDecimal media(java.util.Collection<BigDecimal> valores) {
        BigDecimal soma = valores.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return soma.divide(BigDecimal.valueOf(valores.size()), 6, RoundingMode.HALF_UP);
    }

    private static BigDecimal umaCasa(BigDecimal valor) {
        return valor.setScale(1, RoundingMode.HALF_UP);
    }

    private static String formatar(BigDecimal nota) {
        DecimalFormat formato = new DecimalFormat("0.0", DecimalFormatSymbols.getInstance(PT_BR));
        return formato.format(nota);
    }
}
