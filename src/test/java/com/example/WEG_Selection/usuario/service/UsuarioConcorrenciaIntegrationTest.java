package com.example.WEG_Selection.usuario.service;

import com.example.WEG_Selection.usuario.dto.UsuarioRequestDTO;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Concorrência no cadastro de usuários: a restrição única do banco deve impedir dois
 * registros com o mesmo e-mail (RF02).
 */
@SpringBootTest
@ActiveProfiles("test")
@DisplayName("UsuarioService · concorrência")
class UsuarioConcorrenciaIntegrationTest {

    private static final String EMAIL = "concorrente@ficticio.test";

    @Autowired private UsuarioService usuarioService;
    @Autowired private UsuarioRepository usuarioRepository;

    @AfterEach
    void limparBanco() {
        usuarioRepository.deleteAll(usuariosComEmailDeTeste());
    }

    private List<Usuario> usuariosComEmailDeTeste() {
        return usuarioRepository.findAll().stream()
                .filter(usuario -> EMAIL.equals(usuario.getEmail()))
                .toList();
    }

    private static UsuarioRequestDTO cadastro(String matricula) {
        return new UsuarioRequestDTO(
                "Usuário Fictício", EMAIL, "senha-ficticia", matricula,
                "47 90000-0000", true, Role.COORDENADOR, null);
    }

    @Test
    @DisplayName("CT-CNC-02 · 2 cadastros SIMULTÂNEOS com o mesmo e-mail → só 1 gravado, o outro rejeitado")
    void deveGravarApenasUmUsuarioQuandoEmailForRepetidoSimultaneamente() throws Exception {
        // Dado
        CountDownLatch largada = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        List<Throwable> falhas = new ArrayList<>();

        // Quando
        try {
            List<Future<?>> execucoes = List.of(
                    executor.submit(() -> cadastrarAposLargada(largada, "FIC-CNC-A")),
                    executor.submit(() -> cadastrarAposLargada(largada, "FIC-CNC-B")));
            largada.countDown();

            for (Future<?> execucao : execucoes) {
                try {
                    execucao.get(30, TimeUnit.SECONDS);
                } catch (ExecutionException falha) {
                    falhas.add(falha.getCause());
                }
            }
        } finally {
            executor.shutdownNow();
        }

        // Então
        assertThat(usuariosComEmailDeTeste()).as("usuários gravados com o mesmo e-mail").hasSize(1);
        assertThat(falhas).as("requisições rejeitadas").hasSize(1);
        assertThat(falhas.get(0)).isInstanceOf(DataAccessException.class);
    }

    private Object cadastrarAposLargada(CountDownLatch largada, String matricula) throws InterruptedException {
        largada.await(10, TimeUnit.SECONDS);
        return usuarioService.create(cadastro(matricula));
    }
}
