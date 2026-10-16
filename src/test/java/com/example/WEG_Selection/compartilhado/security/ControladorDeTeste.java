package com.example.WEG_Selection.compartilhado.security;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller mínimo usado apenas pelo {@link SecurityConfigTest} para exercitar as regras de
 * autorização de uma rota autenticada, sem depender dos controllers reais.
 *
 * <p>Não declara o login: essa rota passa a ser do {@code AuthController}, para não haver
 * mapeamento ambíguo quando o contexto completo é carregado nos testes.</p>
 */
@RestController
class ControladorDeTeste {

    @GetMapping("/api/v1/protegida")
    String protegida() {
        return "ok";
    }
}
