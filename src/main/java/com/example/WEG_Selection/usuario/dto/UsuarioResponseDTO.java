package com.example.WEG_Selection.usuario.dto;

import com.example.WEG_Selection.unidade.dto.UnidadeResponseDTO;
import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.usuario.model.enums.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.time.LocalDateTime;

/**
 * DTO de saída de um colaborador, com perfil, unidade e carimbos de data. Nunca inclui
 * senha nem hash.
 *
 * <p>Atende RF02-A1 e RF02-A2 (specs/000-login-perfis-e-permissoes).</p>
 *
 * @param id           identificador do usuário
 * @param nome         nome do usuário
 * @param email        e-mail do usuário
 * @param matricula    matrícula do usuário
 * @param ativo        indica se o usuário está ativo
 * @param role         perfil do usuário
 * @param unidade      unidade do usuário
 * @param criadoEm     instante de criação (ISO-8601)
 * @param atualizadoEm instante da última atualização (ISO-8601)
 */
@Builder
@Schema(name = "UsuarioResponse", description = "Dados de um colaborador, sem senha nem hash.")
public record UsuarioResponseDTO(

        @Schema(description = "Identificador do usuário.", example = "1")
        Long id,

        @Schema(description = "Nome do usuário.", example = "Maria Souza")
        String nome,

        @Schema(description = "E-mail do usuário.", example = "maria.souza@weg.net")
        String email,

        @Schema(description = "Matrícula do usuário.", example = "W123456")
        String matricula,

        @Schema(description = "Caminho da foto de perfil, ou nulo se não houver.", example = "/uploads/usuarios/usuario-1-3f2a.png")
        String fotoUrl,
        @Schema(description = "Indica se o usuário está ativo.", example = "true")
        Boolean ativo,

        @Schema(description = "Perfil do usuário.", example = "COORDENADOR")
        Role role,

        @Schema(description = "Unidade do usuário.")
        UnidadeResponseDTO unidade,

        @Schema(description = "Instante de criação (ISO-8601).", example = "2026-02-01T10:00:00")
        LocalDateTime criadoEm,

        @Schema(description = "Instante da última atualização (ISO-8601).", example = "2026-02-01T10:00:00")
        LocalDateTime atualizadoEm
) {}