package com.example.WEG_Selection.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Dados públicos para trocar a senha usando o código enviado por e-mail. Atende RF03-A4 e RF03-A5. */
@Schema(description = "Código de recuperação e nova senha")
public record ResetPasswordRequest(
        @Schema(description = "E-mail da conta", example = "pessoa@exemplo.test")
        @NotBlank @Email String email,
        @Schema(description = "Código numérico de seis dígitos", example = "482951")
        @NotBlank @Pattern(regexp = "^[0-9]{6}$") String codigo,
        @Schema(description = "Nova senha com no mínimo oito caracteres", example = "SenhaFicticia123!")
        @NotBlank @Size(min = 8, max = 72) String novaSenha
) { }
