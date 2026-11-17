package com.example.WEG_Selection.turma.service;

import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.curso.repository.CursoRepository;
import com.example.WEG_Selection.turma.dto.TurmaResumo;
import com.example.WEG_Selection.turma.mapper.TurmaMapper;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.model.enums.Status;
import com.example.WEG_Selection.turma.model.enums.Turno;
import com.example.WEG_Selection.turma.repository.TurmaRepository;
import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.unidade.repository.UnidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prova, com persistência real em H2, que o administrador lê todas as turmas e o
 * coordenador lê apenas as turmas que coordena, com curso, unidade, coordenador e
 * gestor carregados no resumo.
 *
 * <p>Atende RF04-A14 e RF04-A17 (specs/001-aprendizes-e-turmas).</p>
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({TurmaService.class, TurmaMapper.class, EscopoService.class})
class TurmaEscopoIntegrationTest {

    @Autowired
    private TurmaService turmaService;

    @Autowired
    private TurmaRepository turmaRepository;

    @Autowired
    private CursoRepository cursoRepository;

    @Autowired
    private UnidadeRepository unidadeRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    private Usuario administrador;
    private Usuario coordenadorA;
    private Usuario coordenadorB;

    @BeforeEach
    void setUp() {
        Curso curso = cursoRepository.save(Curso.builder()
                .nome("Curso Fictício")
                .cargaHorariaHoras(1000)
                .build());
        Unidade unidade = unidadeRepository.save(Unidade.builder()
                .nome("Unidade Fictícia")
                .sigla("UF")
                .build());

        administrador = usuarioRepository.save(usuario("Admin Fictício", "admin@ficticio.test",
                Role.ADMINISTRADOR, unidade));
        coordenadorA = usuarioRepository.save(usuario("Coordenador A", "coord.a@ficticio.test",
                Role.COORDENADOR, unidade));
        coordenadorB = usuarioRepository.save(usuario("Coordenador B", "coord.b@ficticio.test",
                Role.COORDENADOR, unidade));

        for (int i = 1; i <= 5; i++) {
            turmaRepository.save(turma("A-" + i, curso, unidade, coordenadorA));
        }
        for (int i = 1; i <= 5; i++) {
            turmaRepository.save(turma("B-" + i, curso, unidade, coordenadorB));
        }
    }

    @Test
    void rf04_a17_lista_todas_as_turmas_do_escopo() {
        Page<TurmaResumo> doAdministrador = turmaService.findAll(
                administrador, null, null, null, PageRequest.of(0, 20));
        Page<TurmaResumo> doCoordenadorA = turmaService.findAll(
                coordenadorA, null, null, null, PageRequest.of(0, 20));
        Page<TurmaResumo> doCoordenadorB = turmaService.findAll(
                coordenadorB, null, null, null, PageRequest.of(0, 20));

        assertEquals(10, doAdministrador.getTotalElements());
        assertEquals(5, doCoordenadorA.getTotalElements());
        assertEquals(5, doCoordenadorB.getTotalElements());

        assertTrue(doCoordenadorA.getContent().stream()
                .allMatch(turma -> coordenadorA.getId().equals(turma.coordenador().id())));
        assertTrue(doCoordenadorB.getContent().stream()
                .allMatch(turma -> coordenadorB.getId().equals(turma.coordenador().id())));

        TurmaResumo primeira = doAdministrador.getContent().get(0);
        assertNotNull(primeira.curso());
        assertNotNull(primeira.unidade());
    }

    private Usuario usuario(String nome, String email, Role role, Unidade unidade) {
        return Usuario.builder()
                .nome(nome)
                .email(email)
                .senhaHash("hash-ficticio")
                .role(role)
                .unidade(unidade)
                .ativo(true)
                .build();
    }

    private Turma turma(String codigo, Curso curso, Unidade unidade, Usuario coordenador) {
        return Turma.builder()
                .codigo(codigo)
                .ano(2026)
                .curso(curso)
                .unidade(unidade)
                .coordenador(coordenador)
                .dataInicio(java.time.LocalDate.parse("2026-02-01"))
                .dataFim(java.time.LocalDate.parse("2026-12-15"))
                .status(Status.ATIVA)
                .turno(Turno.PRIMEIRO_TURNO)
                .aprendizes(new HashSet<>())
                .build();
    }
}
