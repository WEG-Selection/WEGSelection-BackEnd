package com.example.WEG_Selection.usuario.repository;

import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.unidade.repository.UnidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.unidade;
import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.usuario;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Persistência de usuários ({@code @DataJpaTest}): busca por e-mail usada no login
 * (RF01-A1) e unicidade de e-mail (RF02-A2).
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@DisplayName("UsuarioRepository · @DataJpaTest")
class UsuarioRepositoryTest {

    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private UnidadeRepository unidadeRepository;

    private Unidade unidade;

    @BeforeEach
    void prepararMassaFicticia() {
        unidade = unidadeRepository.save(unidade());
        usuarioRepository.save(usuario("gestora", Role.GESTAO_CTW, unidade));
    }

    @Test
    @DisplayName("CT-REP-08 · findByEmail encontra o usuário cadastrado e ignora e-mail inexistente")
    void deveEncontrarUsuarioPorEmail() {
        assertThat(usuarioRepository.findByEmail("gestora@ficticio.test"))
                .hasValueSatisfying(encontrado -> assertThat(encontrado.getRole()).isEqualTo(Role.GESTAO_CTW));
        assertThat(usuarioRepository.findByEmail("ninguem@ficticio.test")).isEmpty();
    }

    @Test
    @DisplayName("CT-REP-09 · e-mail duplicado é rejeitado pelo banco (RF02-A2)")
    void deveRejeitarEmailDuplicado() {
        Usuario duplicado = usuario("gestora", Role.COORDENADOR, unidade);
        duplicado.setMatricula("FIC-OUTRA");

        assertThatThrownBy(() -> usuarioRepository.saveAndFlush(duplicado))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
