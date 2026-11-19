package com.example.WEG_Selection.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Dados necessários para solicitar recuperação de senha. Atende RF03-A1. */
@Schema(description = "Solicitação pública de recuperação de senha")
public record ForgotPasswordRequest(
        @Schema(description = "E-mail da conta", example = "pessoa@exemplo.test")
        @NotBlank @Email String email
) { }
