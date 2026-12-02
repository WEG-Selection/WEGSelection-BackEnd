package com.example.WEG_Selection.admin.service;

import com.example.WEG_Selection.admin.dto.AdminResumoDTO;
import com.example.WEG_Selection.admin.dto.FalhaEmailDTO;
import com.example.WEG_Selection.admin.dto.FalhaLoginDTO;
import com.example.WEG_Selection.admin.dto.PendenciaDTO;
import com.example.WEG_Selection.admin.dto.UsuarioProblemaDTO;
import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.model.enums.StatusAprendiz;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.auth.model.RecuperacaoSenha;
import com.example.WEG_Selection.auth.repository.RecuperacaoSenhaRepository;
import com.example.WEG_Selection.auth.service.LimiteTentativasLogin;
import com.example.WEG_Selection.entrevista.model.Entrevista;
import com.example.WEG_Selection.entrevista.model.enums.StatusEntrevista;
import com.example.WEG_Selection.entrevista.repository.EntrevistaRepository;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.notificacao.service.RegistroFalhasEmail;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.model.enums.StatusOportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.model.enums.Status;
import com.example.WEG_Selection.turma.repository.TurmaRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Dashboard do administrador: saúde dos usuários e pendências do processo seletivo.
 *
 * <p><strong>Usuários com problema</strong>: inativo, sem unidade, coordenador sem turma
 * (não vê aprendizes, RF02-A6), falhas ou bloqueio de login (NC-19), e-mail que não chegou e
 * pedido de recuperação de senha pendente ou vencido sem uso.</p>
 *
 * <p><strong>Pendências do processo</strong>: oportunidade aberta com prazo vencido, entrevista
 * agendada no passado sem resultado, indicação parada sem entrevista há mais de
 * {@value #DIAS_INDICACAO_PARADA} dias, turma em andamento sem coordenador ou gestor e
 * aprendiz ativo sem média global.</p>
 *
 * <p>Falhas de login e de e-mail ficam em memória (sem tabela nova): contam desde que a API
 * subiu, informado em {@code monitoradoDesde}.</p>
 */
@Service
@RequiredArgsConstructor
public class AdminDashboardService {

    /** Dias sem entrevista para uma indicação {@code INDICADA} ser considerada parada. */
    static final int DIAS_INDICACAO_PARADA = 15;

    static final String OPORTUNIDADE_PRAZO_VENCIDO = "OPORTUNIDADE_PRAZO_VENCIDO";
    static final String ENTREVISTA_ATRASADA = "ENTREVISTA_ATRASADA";
    static final String INDICACAO_PARADA = "INDICACAO_PARADA";
    static final String TURMA_SEM_RESPONSAVEL = "TURMA_SEM_RESPONSAVEL";
    static final String APRENDIZ_SEM_MEDIA = "APRENDIZ_SEM_MEDIA";
    private static final List<String> TIPOS_PENDENCIA = List.of(OPORTUNIDADE_PRAZO_VENCIDO, ENTREVISTA_ATRASADA,
            INDICACAO_PARADA, TURMA_SEM_RESPONSAVEL, APRENDIZ_SEM_MEDIA);

    private final UsuarioRepository usuarioRepository;
    private final TurmaRepository turmaRepository;
    private final RecuperacaoSenhaRepository recuperacaoSenhaRepository;
    private final OportunidadeRepository oportunidadeRepository;
    private final EntrevistaRepository entrevistaRepository;
    private final IndicacaoRepository indicacaoRepository;
    private final AprendizRepository aprendizRepository;
    private final LimiteTentativasLogin limiteTentativasLogin;
    private final RegistroFalhasEmail registroFalhasEmail;
    private final Clock relogio = Clock.systemUTC();

    /**
     * Cards do dashboard.
     *
     * @return resumo de usuários, falhas e pendências
     */
    @Transactional(readOnly = true)
    public AdminResumoDTO resumo() {
        List<Usuario> usuarios = usuarioRepository.findAll();
        Map<Role, Long> porPerfil = new EnumMap<>(Role.class);
        for (Role role : Role.values()) {
            porPerfil.put(role, 0L);
        }
        usuarios.stream().filter(u -> u.getRole() != null).forEach(u -> porPerfil.merge(u.getRole(), 1L, Long::sum));
        long ativos = usuarios.stream().filter(u -> Boolean.TRUE.equals(u.getAtivo())).count();

        List<LimiteTentativasLogin.SituacaoLogin> login = limiteTentativasLogin.situacoes();
        List<RegistroFalhasEmail.FalhaEmail> emails = registroFalhasEmail.listar();
        Instant ontem = relogio.instant().minus(Duration.ofHours(24));

        OffsetDateTime agora = OffsetDateTime.now(relogio);
        List<RecuperacaoSenha> pedidos = recuperacaoSenhaRepository.findAll().stream()
                .filter(r -> r.getUtilizadoEm() == null).toList();
        long pendentes = pedidos.stream().filter(r -> r.getExpiraEm() != null && r.getExpiraEm().isAfter(agora)).count();

        Map<String, Long> pendenciasPorTipo = new LinkedHashMap<>();
        TIPOS_PENDENCIA.forEach(tipo -> pendenciasPorTipo.put(tipo, 0L));
        pendencias().forEach(p -> pendenciasPorTipo.merge(p.tipo(), 1L, Long::sum));

        return new AdminResumoDTO(
                limiteTentativasLogin.monitoradoDesde(),
                new AdminResumoDTO.Usuarios(usuarios.size(), ativos, usuarios.size() - ativos, porPerfil),
                new AdminResumoDTO.Login(login.size(), login.stream().filter(LimiteTentativasLogin.SituacaoLogin::bloqueado).count()),
                new AdminResumoDTO.Emails(emails.size(), emails.stream().filter(f -> f.momento().isAfter(ontem)).count()),
                new AdminResumoDTO.RecuperacaoSenha(pendentes, pedidos.size() - pendentes),
                usuariosComProblema().size(),
                pendenciasPorTipo);
    }

    /**
     * E-mails com falhas de login na janela atual, mais falhas primeiro.
     *
     * @return falhas de login, com o usuário dono do e-mail quando existir
     */
    @Transactional(readOnly = true)
    public List<FalhaLoginDTO> falhasLogin() {
        Map<String, Usuario> porEmail = usuariosPorEmail();
        return limiteTentativasLogin.situacoes().stream()
                .map(s -> {
                    Usuario u = porEmail.get(s.email());
                    return new FalhaLoginDTO(s.email(),
                            u == null ? null : u.getId(), u == null ? null : u.getNome(),
                            u == null ? null : u.getRole(), u == null ? null : u.getAtivo(),
                            s.falhas(), s.primeiraFalhaEm(), s.bloqueado(), s.liberaEm());
                })
                .toList();
    }

    /**
     * Falhas de envio de e-mail, da mais recente para a mais antiga.
     *
     * @return falhas de e-mail, com os usuários do sistema entre os destinatários
     */
    @Transactional(readOnly = true)
    public List<FalhaEmailDTO> falhasEmail() {
        Map<String, Usuario> porEmail = usuariosPorEmail();
        return registroFalhasEmail.listar().stream()
                .map(f -> new FalhaEmailDTO(f.momento(), f.destinatarios(), f.assunto(), f.template(), f.erro(),
                        f.destinatarios().stream()
                                .map(d -> porEmail.get(normalizar(d)))
                                .filter(Objects::nonNull)
                                .map(Usuario::getId)
                                .distinct()
                                .toList()))
                .toList();
    }

    /**
     * Usuários com pelo menos um problema, ordenados pela quantidade de problemas.
     *
     * @return usuários com problemas
     */
    @Transactional(readOnly = true)
    public List<UsuarioProblemaDTO> usuariosComProblema() {
        Map<String, LimiteTentativasLogin.SituacaoLogin> login = limiteTentativasLogin.situacoes().stream()
                .collect(Collectors.toMap(LimiteTentativasLogin.SituacaoLogin::email, Function.identity()));
        Set<String> emailsComFalha = new HashSet<>();
        registroFalhasEmail.listar().forEach(f -> f.destinatarios().forEach(d -> emailsComFalha.add(normalizar(d))));
        Map<Long, RecuperacaoSenha> recuperacoes = recuperacaoSenhaRepository.findAll().stream()
                .filter(r -> r.getUtilizadoEm() == null && r.getUsuario() != null)
                .collect(Collectors.toMap(r -> r.getUsuario().getId(), Function.identity(), (a, b) -> a));
        Set<Long> responsaveisDeTurma = new HashSet<>();
        for (Turma turma : turmaRepository.findAll()) {
            if (turma.getCoordenador() != null) {
                responsaveisDeTurma.add(turma.getCoordenador().getId());
            }
            if (turma.getGestor() != null) {
                responsaveisDeTurma.add(turma.getGestor().getId());
            }
        }
        OffsetDateTime agora = OffsetDateTime.now(relogio);

        List<UsuarioProblemaDTO> resultado = new ArrayList<>();
        for (Usuario u : usuarioRepository.findAll()) {
            List<UsuarioProblemaDTO.Problema> problemas = new ArrayList<>();
            boolean ativo = Boolean.TRUE.equals(u.getAtivo());
            if (!ativo) {
                problemas.add(new UsuarioProblemaDTO.Problema("INATIVO", "Usuário desativado: não consegue entrar."));
            }
            if (u.getUnidade() == null && u.getRole() != Role.ADMINISTRADOR) {
                problemas.add(new UsuarioProblemaDTO.Problema("SEM_UNIDADE", "Usuário sem unidade cadastrada."));
            }
            if (ativo && u.getRole() == Role.COORDENADOR && !responsaveisDeTurma.contains(u.getId())) {
                problemas.add(new UsuarioProblemaDTO.Problema("COORDENADOR_SEM_TURMA",
                        "Coordenador sem turma: não vê nenhum aprendiz."));
            }
            LimiteTentativasLogin.SituacaoLogin situacao = login.get(normalizar(u.getEmail()));
            if (situacao != null) {
                problemas.add(situacao.bloqueado()
                        ? new UsuarioProblemaDTO.Problema("BLOQUEADO_LOGIN",
                                "Login bloqueado por excesso de tentativas até " + situacao.liberaEm() + ".")
                        : new UsuarioProblemaDTO.Problema("FALHAS_LOGIN",
                                situacao.falhas() + " tentativa(s) de login com senha errada."));
            }
            if (emailsComFalha.contains(normalizar(u.getEmail()))) {
                problemas.add(new UsuarioProblemaDTO.Problema("FALHA_EMAIL", "Um e-mail do sistema não chegou a este usuário."));
            }
            RecuperacaoSenha pedido = recuperacoes.get(u.getId());
            if (pedido != null && pedido.getExpiraEm() != null) {
                problemas.add(pedido.getExpiraEm().isAfter(agora)
                        ? new UsuarioProblemaDTO.Problema("RECUPERACAO_SENHA_PENDENTE",
                                "Pediu código de recuperação de senha e ainda não usou.")
                        : new UsuarioProblemaDTO.Problema("RECUPERACAO_SENHA_EXPIRADA",
                                "Pediu código de recuperação de senha e ele venceu sem uso."));
            }
            if (!problemas.isEmpty()) {
                resultado.add(new UsuarioProblemaDTO(u.getId(), u.getNome(), u.getEmail(), u.getRole(), ativo, problemas));
            }
        }
        resultado.sort(Comparator.comparingInt((UsuarioProblemaDTO d) -> d.problemas().size()).reversed()
                .thenComparing(UsuarioProblemaDTO::nome, Comparator.nullsLast(String::compareToIgnoreCase)));
        return resultado;
    }

    /**
     * Pendências do processo seletivo, mais antigas primeiro dentro de cada tipo.
     *
     * @return pendências
     */
    @Transactional(readOnly = true)
    public List<PendenciaDTO> pendencias() {
        OffsetDateTime agora = OffsetDateTime.now(relogio);
        LocalDate hoje = agora.toLocalDate();
        List<PendenciaDTO> pendencias = new ArrayList<>();

        for (Oportunidade o : oportunidadeRepository.findAll()) {
            if (o.getStatusOportunidade() == StatusOportunidade.ABERTA
                    && o.getPrazoIndicacao() != null && o.getPrazoIndicacao().isBefore(hoje)) {
                pendencias.add(new PendenciaDTO(OPORTUNIDADE_PRAZO_VENCIDO,
                        "Oportunidade aberta com o prazo de indicação vencido: finalizar ou cancelar.",
                        "OPORTUNIDADE", o.getId(), o.getTitulo(),
                        o.getPrazoIndicacao().plusDays(1).atStartOfDay().atOffset(ZoneOffset.UTC)));
            }
        }

        Set<Long> indicacoesComEntrevista = new HashSet<>();
        for (Entrevista e : entrevistaRepository.findAll()) {
            if (e.getIndicacao() != null) {
                indicacoesComEntrevista.add(e.getIndicacao().getId());
            }
            if (e.getStatus() == StatusEntrevista.AGENDADA && e.getDataHora() != null && e.getDataHora().isBefore(agora)) {
                String aprendiz = e.getIndicacao() == null || e.getIndicacao().getAprendiz() == null
                        ? null : e.getIndicacao().getAprendiz().getNomeCompleto();
                pendencias.add(new PendenciaDTO(ENTREVISTA_ATRASADA,
                        "Entrevista já passou e continua AGENDADA: registrar o resultado.",
                        "ENTREVISTA", e.getId(), aprendiz, e.getDataHora()));
            }
        }

        OffsetDateTime limiteParada = agora.minusDays(DIAS_INDICACAO_PARADA);
        for (Indicacao i : indicacaoRepository.findAll()) {
            if (i.getStatus() == StatusIndicacao.INDICADA && !indicacoesComEntrevista.contains(i.getId())
                    && i.getCriadaEm() != null && i.getCriadaEm().isBefore(limiteParada)) {
                pendencias.add(new PendenciaDTO(INDICACAO_PARADA,
                        "Indicação sem entrevista há mais de " + DIAS_INDICACAO_PARADA + " dias.",
                        "INDICACAO", i.getId(),
                        i.getAprendiz() == null ? null : i.getAprendiz().getNomeCompleto(), i.getCriadaEm()));
            }
        }

        for (Turma t : turmaRepository.findAll()) {
            boolean emAndamento = t.getStatus() != Status.FINALIZADA && t.getStatus() != Status.CANCELADA;
            if (emAndamento && (t.getCoordenador() == null || t.getGestor() == null)) {
                String falta = t.getCoordenador() == null && t.getGestor() == null ? "coordenador e gestor"
                        : t.getCoordenador() == null ? "coordenador" : "gestor";
                pendencias.add(new PendenciaDTO(TURMA_SEM_RESPONSAVEL, "Turma sem " + falta + ".",
                        "TURMA", t.getId(), t.getCodigo(), null));
            }
        }

        for (Aprendiz a : aprendizRepository.findByStatus(StatusAprendiz.ATIVO)) {
            if (a.getMediaGlobal() == null) {
                pendencias.add(new PendenciaDTO(APRENDIZ_SEM_MEDIA,
                        "Aprendiz ativo sem média global: fica no fim do ranking e sem score no matching.",
                        "APRENDIZ", a.getId(), a.getNomeCompleto(), null));
            }
        }

        pendencias.sort(Comparator.comparingInt((PendenciaDTO p) -> TIPOS_PENDENCIA.indexOf(p.tipo()))
                .thenComparing(PendenciaDTO::desde, Comparator.nullsLast(Comparator.naturalOrder())));
        return pendencias;
    }

    private Map<String, Usuario> usuariosPorEmail() {
        return usuarioRepository.findAll().stream()
                .filter(u -> u.getEmail() != null)
                .collect(Collectors.toMap(u -> normalizar(u.getEmail()), Function.identity(), (a, b) -> a));
    }

    private static String normalizar(String email) {
        return email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
    }
}
