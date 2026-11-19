package com.example.WEG_Selection.compartilhado.escopo.service;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.repository.TurmaRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Regra única de escopo do usuário: define quais dados o usuário autenticado pode
 * ler (constituição, regra 2).
 *
 * <p><strong>Fonte do escopo:</strong> as turmas em que o usuário é o
 * <em>coordenador</em> ({@code turma.coordenador_id}) ou gestor
 * ({@code turma.gestor_id}). O vínculo em {@code usuario_turma} <strong>não</strong> define escopo: ele é apenas um
 * cadastro de vínculo. A regra fica centralizada neste componente, sem espalhar
 * verificações pelas funcionalidades.</p>
 *
 * <p>O {@code ADMINISTRADOR} tem acesso total (escopo de leitura amplo), mas o
 * endpoint continua exigindo o <em>código</em> da permissão: esta é uma regra
 * de escopo, não de permissão (constituição, regra 3).</p>
 *
 * <p>Atende RF04-A3, RF05-A4, RF06-A3 e RF21-A4 (specs/001-aprendizes-e-turmas,
 * specs/002-conversas-e-interesses e specs/007-historico-e-carga-de-dados) e é reutilizado
 * por {@code GET /auth/me} para montar o escopo devolvido ao front
 * (specs/000-login-perfis-e-permissoes, RF01-A3).</p>
 */
@Component
@RequiredArgsConstructor
public class EscopoService {

    private final AprendizRepository aprendizRepository;
    private final TurmaRepository turmaRepository;

    /**
     * Busca o aprendiz e exige que ele esteja no escopo do usuário.
     *
     * @param usuario     usuário autenticado
     * @param aprendizId  id do aprendiz acessado
     * @return o aprendiz, com turma, coordenador e gestor carregados
     * @throws RecursoNaoEncontradoException se o aprendiz não existir
     * @throws ForaDoEscopoException se o aprendiz estiver fora do escopo do usuário
     */
    @Transactional(readOnly = true)
    public Aprendiz exigirAprendizNoEscopo(Usuario usuario, Long aprendizId) {
        Aprendiz aprendiz = aprendizRepository.findComTurmaECoordenador(aprendizId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Aprendiz não encontrado com o id: " + aprendizId));

        if (!podeAcesser(usuario, aprendiz)) {
            throw new ForaDoEscopoException();
        }

        return aprendiz;
    }

    /**
     * Verifica se o usuário pode acessar o aprendiz informado.
     *
     * @param usuario  usuário autenticado
     * @param aprendiz aprendiz com turma e coordenador carregados
     * @return {@code true} quando o acesso é permitido
     */
    public boolean podeAcesser(Usuario usuario, Aprendiz aprendiz) {
        if (usuario == null || aprendiz == null) {
            return false;
        }

        if (acessoTotal(usuario)) {
            return true;
        }

        Turma turma = aprendiz.getTurma();
        if (turma == null) {
            return false;
        }

        return usuarioResponsavelPelaTurma(usuario, turma);
    }

    /**
     * Exige que a turma esteja no escopo do usuário: administrador acessa qualquer
     * turma; os demais acessam as turmas que coordenam ou gerem.
     *
     * @param usuario usuário autenticado
     * @param turma   turma acessada
     * @throws ForaDoEscopoException se a turma estiver fora do escopo do usuário
     */
    public void exigirTurmaNoEscopo(Usuario usuario, Turma turma) {
        if (usuario == null || turma == null) {
            throw new ForaDoEscopoException();
        }

        if (acessoTotal(usuario)) {
            return;
        }

        if (!usuarioResponsavelPelaTurma(usuario, turma)) {
            throw new ForaDoEscopoException();
        }
    }

    /**
     * Lista as turmas que o usuário pode acessar: as que coordena ou gere, ou todas
     * quando o usuário tem acesso total.
     *
     * @param usuario usuário autenticado
     * @return ids das turmas no escopo do usuário, ordenados
     */
    @Transactional(readOnly = true)
    public List<Long> turmaIdsNoEscopo(Usuario usuario) {
        if (usuario == null) {
            return List.of();
        }

        List<Turma> turmas;
        if (acessoTotal(usuario)) {
            turmas = turmaRepository.findAll();
        } else {
            java.util.Map<Long, Turma> turmasDoUsuario = new java.util.HashMap<>();
            turmaRepository.findAllByCoordenadorId(usuario.getId()).forEach(t -> turmasDoUsuario.put(t.getId(), t));
            turmaRepository.findAllByGestorId(usuario.getId()).forEach(t -> turmasDoUsuario.put(t.getId(), t));
            turmas = List.copyOf(turmasDoUsuario.values());
        }

        return turmas.stream()
                .map(Turma::getId)
                .sorted()
                .toList();
    }

    /**
     * Indica se o usuário tem acesso total aos dados.
     *
     * @param usuario usuário autenticado
     * @return {@code true} para o perfil {@code ADMINISTRADOR}
     */
    public boolean acessoTotal(Usuario usuario) {
        return usuario != null && Role.ADMINISTRADOR.equals(usuario.getRole());
    }

    private boolean usuarioResponsavelPelaTurma(Usuario usuario, Turma turma) {
        Long usuarioId = usuario.getId();
        boolean coordenadorDaTurma = turma.getCoordenador() != null
                && usuarioId.equals(turma.getCoordenador().getId());
        boolean gestorDaTurma = turma.getGestor() != null
                && usuarioId.equals(turma.getGestor().getId());
        return coordenadorDaTurma || gestorDaTurma;
    }
}
