package com.example.WEG_Selection;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Sobe o contexto completo da aplicação no perfil {@code test} (H2 em memória e valores
 * fictícios), sem depender do banco Neon nem de variáveis de ambiente (corrige B-13).
 */
@SpringBootTest
@ActiveProfiles("test")
class WegSelectionApplicationTests {

	@Test
	@DisplayName("CT-INF-01 · contexto Spring sobe isolado no perfil test")
	void deveCarregarOContextoNoPerfilDeTeste() {
	}

}
