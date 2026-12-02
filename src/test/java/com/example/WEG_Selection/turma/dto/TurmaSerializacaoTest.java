package com.example.WEG_Selection.turma.dto;

import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.turma.mapper.TurmaMapper;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.model.enums.Status;
import com.example.WEG_Selection.turma.model.enums.Turno;
import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prova que a resposta de turmas não expõe entidades JPA nem entra em recursão:
 * curso não devolve turmas, unidade não devolve usuários e a profundidade do JSON
 * fica limitada ao resumo.
 *
 * <p>Atende RF04-A16 (specs/001-aprendizes-e-turmas).</p>
 */
class TurmaSerializacaoTest {

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
    private final TurmaMapper turmaMapper = new TurmaMapper();

    @Test
    void rf04_a16_resposta_sem_recursao() throws Exception {
        Curso curso = Curso.builder()
                .id(2L)
                .nome("Desenvolvimento de Sistemas")
                .build();
        Unidade unidade = Unidade.builder()
                .id(3L)
                .nome("CentroWEG")
                .sigla("CW")
                .build();
        Usuario coordenador = Usuario.builder()
                .id(4L)
                .nome("Coordenador Fictício")
                .build();
        Usuario gestor = Usuario.builder()
                .id(5L)
                .nome("Gestor Fictício")
                .build();

        Turma turma = Turma.builder()
                .id(1L)
                .codigo("T-2026-01")
                .ano(2026)
                .curso(curso)
                .unidade(unidade)
                .coordenador(coordenador)
                .gestor(gestor)
                .dataInicio(LocalDate.parse("2026-02-01"))
                .dataFim(LocalDate.parse("2026-12-15"))
                .status(Status.ATIVA)
                .turno(Turno.PRIMEIRO_TURNO)
                .build();

        Page<TurmaResumo> pagina = new PageImpl<>(
                List.of(turmaMapper.toResumo(turma)),
                PageRequest.of(0, 20),
                1);
        JsonNode raiz = objectMapper.readTree(objectMapper.writeValueAsString(pagina));
        JsonNode conteudo = raiz.path("content");

        assertTrue(conteudo.isArray());
        JsonNode turmaJson = conteudo.get(0);
        assertFalse(turmaJson.has("aprendizes"));
        assertFalse(turmaJson.path("curso").has("turmas"));
        assertFalse(turmaJson.path("unidade").has("usuarios"));
        assertFalse(turmaJson.path("unidade").has("turmas"));
        assertTrue(profundidade(conteudo) <= 3,
                "A resposta de turmas deve ter no máximo três níveis (página, turma e resumo).");
    }

    private int profundidade(JsonNode node) {
        if (node == null || node.isValueNode()) {
            return 0;
        }

        int maiorFilho = 0;
        for (JsonNode filho : node) {
            maiorFilho = Math.max(maiorFilho, profundidade(filho));
        }
        return 1 + maiorFilho;
    }
}
