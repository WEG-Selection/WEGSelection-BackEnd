package com.example.WEG_Selection.compartilhado.security;

import com.example.WEG_Selection.acesso.service.MatrizPermissoes;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;

/**
 * Cadeia de segurança REAL da API para os testes fatiados com {@code @WebMvcTest}:
 * filtro JWT, matriz de permissões e respostas {@code 401}/{@code 403} em
 * {@code application/problem+json}. Apenas o {@code JwtService} e o
 * {@code UsuarioRepository} são dublês (ver {@link ApiWebMvcTestBase}).
 */
@TestConfiguration
@Import({
        SecurityConfig.class,
        MatrizPermissoes.class,
        ProblemaJson.class,
        AutenticacaoEntryPoint.class,
        AcessoNegadoHandler.class
})
public class SegurancaApiTestConfig {
}
