package com.example.WEG_Selection;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Ponto de partida da aplicação WEG Selection. Habilita a autoconfiguração do Spring Boot
 * e a varredura de {@code @ConfigurationProperties} do projeto.
 */
@ConfigurationPropertiesScan
@SpringBootApplication
public class
WegSelectionApplication {

	/**
	 * Inicializa o contexto Spring Boot.
	 *
	 * @param args argumentos de linha de comando
	 */
	public static void main(String[] args) {
		SpringApplication.run(WegSelectionApplication.class, args);
	}

}
