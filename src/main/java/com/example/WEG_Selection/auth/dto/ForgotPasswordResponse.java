package com.example.WEG_Selection.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** Mensagem genérica da solicitação, sem indicar se a conta existe. Atende RF03-A1. */
@Schema(description = "Confirmação genérica de solicitação de recuperação")
public record ForgotPasswordResponse(
        @Schema(description = "Instrução genérica apresentada ao solicitante", example = "Se o e-mail estiver cadastrado, você receberá instruções para redefinir sua senha.")
        String mensagem
) { }
