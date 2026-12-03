package com.example.WEG_Selection.compartilhado.security;

import com.example.WEG_Selection.acesso.service.MatrizPermissoes;
import com.example.WEG_Selection.auth.service.JwtService;
import com.example.WEG_Selection.auth.service.TokenRevogacaoService;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Configuração do Spring Security para a API: stateless, sem sessão e com CSRF desativado.
 *
 * <p>Rotas públicas: login e recuperação de senha em {@code /api/v1/auth}, além da documentação OpenAPI/Swagger;
 * todo o restante exige autenticação. Registra o {@link JwtAuthenticationFilter} e o
 * {@link PasswordEncoder} (BCrypt). Erros de autenticação e autorização respondem
 * {@code 401} e {@code 403} em {@code application/problem+json}.</p>
 *
 * <p>Com {@link EnableMethodSecurity}, cada endpoint pode exigir a permissão do perfil por
 * código ({@code @PreAuthorize("hasAuthority('...')")}), nunca pelo nome do perfil
 * (constituição, regra 3).</p>
 *
 * <p>Atende RF01-A1, RF01-A2, RF01-A4, RF01-A5, RF01-A6 e RF01-A8 (specs/000-login-perfis-e-permissoes).</p>
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private static final String[] AUTH_PUBLICA = {
            "/api/v1/auth/login",
            "/api/v1/auth/forgot-password",
            "/api/v1/auth/reset-password"
    };

    private static final String[] DOCUMENTACAO = {
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html"
    };

    /**
     * Health check do Actuator, usado pelo {@code HEALTHCHECK} do Dockerfile e pelo compose.
     * Responde só {@code UP}/{@code DOWN}, sem detalhes ({@code show-details: never}).
     */
    private static final String[] SAUDE = {
            "/actuator/health",
            "/actuator/health/**"
    };

    /**
     * Define a cadeia de segurança stateless, as rotas públicas e os tratamentos de
     * {@code 401}/{@code 403} no formato {@code application/problem+json}, registrando o
     * filtro JWT antes da autenticação por usuário e senha.
     *
     * @param http configuração do Spring Security
     * @param jwtService serviço de leitura do token JWT
     * @param tokenRevogacaoService verifica tokens revogados em cada chamada autenticada
     * @param usuarioRepository repositório usado para recarregar o usuário a cada requisição
     * @param matrizPermissoes matriz que traduz o perfil nas permissões do usuário
     * @param entryPoint tratamento de autenticação ausente ou inválida
     * @param acessoNegadoHandler tratamento de permissão insuficiente
     * @return a cadeia de filtros configurada
     * @throws Exception em caso de falha na configuração do Spring Security
     */
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtService jwtService,
            TokenRevogacaoService tokenRevogacaoService,
            UsuarioRepository usuarioRepository,
            MatrizPermissoes matrizPermissoes,
            AutenticacaoEntryPoint entryPoint,
            AcessoNegadoHandler acessoNegadoHandler) throws Exception {

        JwtAuthenticationFilter jwtAuthenticationFilter =
                new JwtAuthenticationFilter(
                        jwtService, tokenRevogacaoService, usuarioRepository, matrizPermissoes, entryPoint);

        http
                // Origens e métodos vêm do bean de CorsConfig (NC-14).
                .cors(Customizer.withDefaults())

                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sessao ->
                        sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(autorizacao -> autorizacao
                        .requestMatchers(HttpMethod.POST, AUTH_PUBLICA).permitAll()
                        .requestMatchers(DOCUMENTACAO).permitAll()
                        .requestMatchers(HttpMethod.GET, SAUDE).permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(excecoes -> excecoes
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(acessoNegadoHandler))
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * Codificador de senhas usado no login e no cadastro de usuários.
     *
     * @return {@link BCryptPasswordEncoder}, conforme RF01-A5 (senha só como hash BCrypt)
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
