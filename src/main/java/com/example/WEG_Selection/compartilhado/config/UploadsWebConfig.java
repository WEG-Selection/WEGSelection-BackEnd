package com.example.WEG_Selection.compartilhado.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

/** Serve os arquivos da pasta de uploads em GET /uploads/** (exige login, como o resto da API). */
@Configuration
public class UploadsWebConfig implements WebMvcConfigurer {

    private final String pastaUploads;

    public UploadsWebConfig(@Value("${app.uploads.dir:uploads}") String pastaUploads) {
        this.pastaUploads = pastaUploads;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String local = Path.of(pastaUploads).toAbsolutePath().normalize().toUri().toString();
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(local.endsWith("/") ? local : local + "/");
    }
}