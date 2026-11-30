package com.example.WEG_Selection.usuario.mapper;

import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.unidade.dto.UnidadeResponseDTO;
import com.example.WEG_Selection.unidade.mapper.UnidadeMapper;
import com.example.WEG_Selection.usuario.dto.UsuarioPermissoesResponseDTO;
import com.example.WEG_Selection.usuario.dto.UsuarioRequestDTO;
import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import com.example.WEG_Selection.usuario.model.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Converte {@link Usuario} para os DTOs de entrada/saída.
 *
 * <p>Os carimbos de data vêm como {@link OffsetDateTime} (coluna {@code timestamptz}
 * do DER v3) e são convertidos para {@link LocalDateTime} na resposta, mantendo o
 * contrato da API. Atende RF02 (specs/000-login-perfis-e-permissoes).</p>
 */
@Component
@RequiredArgsConstructor
public class UsuarioMapper {

    private final UnidadeMapper unidadeMapper;

    /**
     * Monta a entidade a partir do formulário de cadastro. A senha <strong>não</strong> é
     * copiada aqui: quem grava o hash BCrypt é o {@link com.example.WEG_Selection.usuario.service.UsuarioService},
     * com o {@code PasswordEncoder} (RF01-A5).
     *
     * @param request dados do cadastro
     * @return a entidade montada, sem senha
     */
    public Usuario toEntity(UsuarioRequestDTO request) {
        if (request == null) {
            return null;
        }

        Usuario usuario = new Usuario();
        usuario.setNome(request.nome());
        usuario.setEmail(request.email());
        usuario.setMatricula(request.matricula());
        usuario.setRole(request.role());
        usuario.setAtivo(true);

        return usuario;
    }

    /**
     * Converte a entidade para o DTO de saída, sem expor senha nem hash.
     *
     * @param entity usuário a converter (pode ser {@code null})
     * @return o DTO correspondente, ou {@code null} quando a entidade for nula
     */
    public UsuarioResponseDTO toResponse(Usuario entity) {
        if (entity == null) {
            return null;
        }

        UnidadeResponseDTO unidadeDTO = (entity.getUnidade() != null)
                ? unidadeMapper.toResponse(entity.getUnidade())
                : null;

        return UsuarioResponseDTO.builder()
                .id(entity.getId())
                .nome(entity.getNome())
                .email(entity.getEmail())
                .matricula(entity.getMatricula())
                .fotoUrl(entity.getFotoUrl())
                .ativo(entity.getAtivo())
                .role(entity.getRole())
                .unidade(unidadeDTO)
                .criadoEm(paraLocalDateTime(entity.getCriadoEm()))
                .atualizadoEm(paraLocalDateTime(entity.getAtualizadoEm()))
                .build();
    }

    /**
     * Monta o DTO da tela de permissões com perfil, unidade e ids das turmas do usuário.
     *
     * @param usuario usuário a converter (pode ser {@code null})
     * @return o DTO com perfil e escopo, ou {@code null} quando o usuário for nulo
     */
    public UsuarioPermissoesResponseDTO toResponsePermission(Usuario usuario) {
        if (usuario == null) return null;

        // Usuário sem unidade (ex.: administrador do seed) não pode virar 500 (N-07).
        Long unidadeId = usuario.getUnidade() != null ? usuario.getUnidade().getId() : null;

        Set<Long> turmasIds = new HashSet<>();
        if (usuario.getTurmas() != null) {
            for (Turma turma : usuario.getTurmas()) {
                turmasIds.add(turma.getId());
            }
        }

        return new UsuarioPermissoesResponseDTO(
                usuario.getId(),
                usuario.getNome(),
                usuario.getRole(),
                unidadeId,
                turmasIds
        );
    }

    /**
     * Converte um carimbo {@code timestamptz} da entidade para o {@code LocalDateTime}
     * exposto pela API.
     *
     * @param valor data/hora com fuso da entidade (pode ser {@code null})
     * @return a data/hora local correspondente, ou {@code null}
     */
    private LocalDateTime paraLocalDateTime(OffsetDateTime valor) {
        return valor == null ? null : valor.toLocalDateTime();
    }
}