package com.example.WEG_Selection.usuario.config;

import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Seed <strong>exclusivo de desenvolvimento</strong> (perfil {@code dev}): cria um usuário
 * {@code ADMINISTRADOR} fictício para permitir o login local.
 *
 * <p>A senha nunca fica no código nem no repositório: vem da variável de ambiente
 * {@code DEV_ADMIN_PASSWORD} e é gravada apenas como hash BCrypt (RF01-A5). Se o e-mail já
 * existir, o seed <strong>redefine</strong> a senha para o valor atual da variável de ambiente
 * (e garante perfil {@code ADMINISTRADOR} e usuário ativo), de modo que a senha de
 * desenvolvimento seja sempre a que está no ambiente — útil quando a senha se perde.</p>
 *
 * <p>Fora do perfil {@code dev} este seed não é carregado; em produção inexiste. Por
 * redefinir a senha a cada start, ele nunca deve ser habilitado fora de desenvolvimento.</p>
 */
@Configuration
@Profile("dev")
public class SeedUsuarioDev {

    private static final Logger log = LoggerFactory.getLogger(SeedUsuarioDev.class);

    private static final String ADMIN_EMAIL = "admin.dev@weg.net";
    private static final String ADMIN_NOME = "Administrador DEV";
    private static final String ADMIN_MATRICULA = "DEV-0001";

    /**
     * Garante o administrador de desenvolvimento, exigindo {@code DEV_ADMIN_PASSWORD}.
     *
     * <p>Se o e-mail ainda não existir, cria o usuário. Se já existir, redefine a senha para a
     * {@code DEV_ADMIN_PASSWORD} atual e garante perfil {@code ADMINISTRADOR} e usuário ativo.</p>
     *
     * @param usuarioRepository repositório de usuários
     * @param passwordEncoder codificador BCrypt usado no login e no cadastro
     * @param senhaDev senha do administrador, lida de {@code DEV_ADMIN_PASSWORD}
     * @return runner executado na inicialização do perfil {@code dev}
     */
    @Bean
    CommandLineRunner seedUsuarioAdministrador(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            @Value("${DEV_ADMIN_PASSWORD:}") String senhaDev) {

        return args -> {
            if (senhaDev == null || senhaDev.isBlank()) {
                throw new IllegalStateException(
                        "A variável de ambiente DEV_ADMIN_PASSWORD é obrigatória para o seed de "
                                + "desenvolvimento (perfil 'dev').");
            }

            String hash = passwordEncoder.encode(senhaDev);

            Usuario admin = usuarioRepository.findByEmail(ADMIN_EMAIL).orElseGet(() -> {
                Usuario novo = new Usuario();
                novo.setNome(ADMIN_NOME);
                novo.setEmail(ADMIN_EMAIL);
                novo.setMatricula(ADMIN_MATRICULA);
                return novo;
            });

            admin.setRole(Role.ADMINISTRADOR);
            admin.setSenhaHash(hash);
            admin.setAtivo(true);

            usuarioRepository.save(admin);
            log.info("Seed dev: administrador '{}' garantido com a senha atual de DEV_ADMIN_PASSWORD.", ADMIN_EMAIL);
        };
    }
}
