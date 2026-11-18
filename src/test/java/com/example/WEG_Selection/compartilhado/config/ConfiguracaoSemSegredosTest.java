package com.example.WEG_Selection.compartilhado.config;

import com.example.WEG_Selection.compartilhado.NaoConformidade;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;

import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Varredura de segredos e dados pessoais nos arquivos de configuração versionados
 * (OWASP API8 — Security Misconfiguration; LGPD art. 6º, III e art. 46).
 *
 * <p>As mensagens de falha NUNCA imprimem o valor encontrado, apenas a chave: o objetivo é
 * apontar o problema sem espalhar o segredo nos logs da pipeline.</p>
 */
@DisplayName("Configuração · segredos e dados pessoais fora do Git")
class ConfiguracaoSemSegredosTest {

    private static Properties carregar(String arquivo) {
        YamlPropertiesFactoryBean fabrica = new YamlPropertiesFactoryBean();
        fabrica.setResources(new ClassPathResource(arquivo));
        return fabrica.getObject();
    }

    private static boolean vemDeVariavelDeAmbiente(String valor) {
        return valor == null || valor.isBlank() || valor.startsWith("${");
    }

    @ParameterizedTest(name = "CT-SEC-01 · [NC-02] {0} do application.yml vem de variável de ambiente")
    @ValueSource(strings = {"spring.datasource.username", "spring.datasource.password", "spring.mail.password"})
    @NaoConformidade("NC-02")
    void deveLerCredenciaisDeVariaveisDeAmbiente(String chave) {
        Properties principal = carregar("application.yml");

        assertThat(vemDeVariavelDeAmbiente(principal.getProperty(chave)))
                .as("'%s' deve ser ${VARIAVEL}; valor omitido do log por segurança", chave)
                .isTrue();
    }

    @Test
    @NaoConformidade("NC-02")
    @DisplayName("CT-SEC-02 · [NC-02] e-mails pessoais da recepção não ficam fixos no application.yml")
    void naoDeveVersionarEmailsPessoais() {
        Properties principal = carregar("application.yml");

        long emailsFixos = principal.stringPropertyNames().stream()
                .filter(chave -> chave.startsWith("weg-selection.notificacoes.recepcao[") && chave.endsWith(".email"))
                .filter(chave -> !vemDeVariavelDeAmbiente(principal.getProperty(chave)))
                .count();

        assertThat(emailsFixos)
                .as("e-mails pessoais fixos no application.yml (valores omitidos do log)")
                .isZero();
    }

    @Test
    @DisplayName("CT-SEC-03 · perfil test usa H2 em memória, SMTP local e contatos fictícios")
    void perfilDeTesteDeveSerIsoladoDeProducao() {
        Properties teste = carregar("application-test.yml");

        assertThat(teste.getProperty("spring.datasource.url")).startsWith("jdbc:h2:mem:");
        assertThat(teste.getProperty("spring.mail.host")).isEqualTo("localhost");
        assertThat(teste.getProperty("weg-selection.notificacoes.recepcao[0].email")).endsWith("@ficticio.test");
        assertThat(teste.getProperty("server.error.include-stacktrace")).isEqualTo("never");
    }
}
