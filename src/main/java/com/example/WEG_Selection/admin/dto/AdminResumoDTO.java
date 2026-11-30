package com.example.WEG_Selection.admin.dto;

import com.example.WEG_Selection.usuario.model.enums.Role;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Map;

/**
 * Cards do dashboard do administrador: usuários, falhas e pendências do sistema.
 *
 * @param monitoradoDesde     desde quando a API conta falhas de login e de e-mail (contadores
 *                            em memória, zerados ao reiniciar)
 * @param usuarios            totais de usuários
 * @param login               falhas de login na janela atual
 * @param emails              falhas de envio de e-mail
 * @param recuperacaoSenha    pedidos de recuperação de senha
 * @param usuariosComProblema usuários com pelo menos um problema
 * @param pendenciasPorTipo   pendências do processo por tipo (todos os tipos aparecem)
 */
@Schema(description = "Resumo do dashboard do administrador")
public record AdminResumoDTO(
        Instant monitoradoDesde,
        Usuarios usuarios,
        Login login,
        Emails emails,
        RecuperacaoSenha recuperacaoSenha,
        long usuariosComProblema,
        Map<String, Long> pendenciasPorTipo
) {

    /**
     * @param total     usuários cadastrados
     * @param ativos    usuários ativos
     * @param inativos  usuários desativados
     * @param porPerfil usuários por perfil
     */
    public record Usuarios(long total, long ativos, long inativos, Map<Role, Long> porPerfil) {
    }

    /**
     * @param emailsComFalha e-mails com falha de login na janela atual
     * @param bloqueados     e-mails com login barrado (429) agora
     */
    public record Login(long emailsComFalha, long bloqueados) {
    }

    /**
     * @param falhas           falhas de envio guardadas
     * @param falhasUltimas24h falhas nas últimas 24 horas
     */
    public record Emails(long falhas, long falhasUltimas24h) {
    }

    /**
     * @param pendentes      códigos pedidos, ainda válidos e não usados
     * @param expiradosSemUso códigos que venceram sem ser usados
     */
    public record RecuperacaoSenha(long pendentes, long expiradosSemUso) {
    }
}
