package com.example.WEG_Selection.usuario.mapper;

import com.example.WEG_Selection.unidade.mapper.UnidadeMapper;
import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.usuario.dto.UsuarioPermissoesResponseDTO;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * Conversão de usuário para a resposta de permissões (N-07): usuário sem unidade, como o
 * administrador do seed, não pode derrubar a rota com 500.
 */
@DisplayName("UsuarioMapper · resposta de permissões")
class UsuarioMapperTest {

    private final UsuarioMapper mapper = new UsuarioMapper(mock(UnidadeMapper.class));

    @Test
    @DisplayName("CT-USU-30 · usuário sem unidade gera unidadeId nulo, sem NullPointerException (N-07)")
    void usuarioSemUnidadeNaoQuebraAConversao() {
        // Dado
        Usuario administrador = new Usuario();
        administrador.setId(1L);
        administrador.setNome("Administrador Fictício");
        administrador.setRole(Role.ADMINISTRADOR);

        // Quando
        UsuarioPermissoesResponseDTO resposta = mapper.toResponsePermission(administrador);

        // Então
        assertThat(resposta.unidadeId()).isNull();
        assertThat(resposta.role()).isEqualTo(Role.ADMINISTRADOR);
    }

    @Test
    @DisplayName("CT-USU-31 · usuário com unidade devolve o id da unidade")
    void usuarioComUnidadeDevolveOId() {
        Usuario coordenador = new Usuario();
        coordenador.setId(2L);
        coordenador.setRole(Role.COORDENADOR);
        coordenador.setUnidade(Unidade.builder().id(7L).build());

        assertThat(mapper.toResponsePermission(coordenador).unidadeId()).isEqualTo(7L);
    }
}
