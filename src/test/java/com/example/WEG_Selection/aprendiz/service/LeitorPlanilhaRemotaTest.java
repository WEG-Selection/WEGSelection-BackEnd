package com.example.WEG_Selection.aprendiz.service;

import com.example.WEG_Selection.compartilhado.exception.RequisicaoInvalidaException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Validação do endereço da planilha de importação (N-05): só {@code https} para host
 * público. Os endereços usados são literais de IP ou {@code localhost}, então o teste não
 * depende de rede.
 */
@DisplayName("LeitorPlanilhaRemota · bloqueio de SSRF e leitura de arquivo local (N-05)")
class LeitorPlanilhaRemotaTest {

    private final LeitorPlanilhaRemota leitor = new LeitorPlanilhaRemota();

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {
            "file:///etc/passwd",
            "file:///C:/Windows/win.ini",
            "http://203.0.113.10/planilha.xlsx",
            "ftp://203.0.113.10/planilha.xlsx",
            "jar:file:///tmp/x.jar!/a.xlsx"
    })
    @DisplayName("CT-IMP-01 · esquema diferente de https → 400")
    void recusaEsquemaDiferenteDeHttps(String endereco) {
        assertThatThrownBy(() -> leitor.validar(endereco))
                .isInstanceOf(RequisicaoInvalidaException.class)
                .hasMessageContaining("https");
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {
            "https://localhost/planilha.xlsx",
            "https://127.0.0.1/planilha.xlsx",
            "https://10.0.0.5/planilha.xlsx",
            "https://172.16.0.1/planilha.xlsx",
            "https://192.168.0.10/planilha.xlsx",
            "https://169.254.169.254/latest/meta-data",
            "https://100.64.0.1/planilha.xlsx",
            "https://0.0.0.0/planilha.xlsx",
            "https://[::1]/planilha.xlsx",
            "https://[fd00::1]/planilha.xlsx"
    })
    @DisplayName("CT-IMP-02 · host local, privado ou de metadados de nuvem → 400")
    void recusaEnderecoInterno(String endereco) {
        assertThatThrownBy(() -> leitor.validar(endereco))
                .isInstanceOf(RequisicaoInvalidaException.class)
                .hasMessageContaining("não permitido");
    }

    @ParameterizedTest(name = "\"{0}\"")
    @ValueSource(strings = {"", "   ", "https://", "https:// espaço/x"})
    @DisplayName("CT-IMP-03 · URL vazia ou malformada → 400")
    void recusaUrlVaziaOuMalformada(String endereco) {
        assertThatThrownBy(() -> leitor.validar(endereco)).isInstanceOf(RequisicaoInvalidaException.class);
        assertThatThrownBy(() -> leitor.validar(null)).isInstanceOf(RequisicaoInvalidaException.class);
    }

    @Test
    @DisplayName("CT-IMP-04 · https para IP público é aceito")
    void aceitaHttpsParaIpPublico() {
        assertThat(leitor.validar("https://203.0.113.10/turma.xlsx").getHost()).isEqualTo("203.0.113.10");
    }
}
