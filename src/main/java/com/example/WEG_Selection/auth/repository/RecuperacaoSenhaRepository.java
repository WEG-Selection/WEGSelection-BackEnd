package com.example.WEG_Selection.auth.repository;

import com.example.WEG_Selection.auth.model.RecuperacaoSenha;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/** Persistência dos códigos de recuperação com bloqueio durante seu consumo. Atende RF03-A3 a RF03-A5. */
public interface RecuperacaoSenhaRepository extends JpaRepository<RecuperacaoSenha, Long> {
    /**
     * Carrega e bloqueia o código corrente do usuário durante a redefinição, prevenindo uso simultâneo duplicado.
     * @param usuarioId identificador do usuário dono do código
     * @return registro de recuperação, se existir
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from RecuperacaoSenha r where r.usuario.id = :usuarioId")
    Optional<RecuperacaoSenha> buscarParaConsumo(@Param("usuarioId") Long usuarioId);
}
