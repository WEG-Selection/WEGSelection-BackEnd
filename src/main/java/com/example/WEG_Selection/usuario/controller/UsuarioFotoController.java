package com.example.WEG_Selection.usuario.controller;

import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import com.example.WEG_Selection.usuario.service.FotoUsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Upload da foto de perfil de um colaborador. */
@RestController
@RequestMapping("/api/v1/usuarios")
@RequiredArgsConstructor
@Tag(name = "Usuários")
public class UsuarioFotoController {

    private final FotoUsuarioService fotoUsuarioService;

    @PostMapping(value = "/{id}/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('USUARIO_GERENCIAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Envia ou troca a foto do colaborador",
            operationId = "post_usuarios_id_foto",
            description = "Permissão exigida: USUARIO_GERENCIAR. Aceita JPG, PNG ou WEBP de até 5 MB, "
                    + "no campo multipart \"arquivo\". Guarda o arquivo numa pasta do back e grava só o "
                    + "caminho em fotoUrl."
    )
    public ResponseEntity<UsuarioResponseDTO> enviarFoto(
            @Parameter(description = "Id do colaborador") @PathVariable Long id,
            @RequestPart("arquivo") MultipartFile arquivo) {
        return ResponseEntity.ok(fotoUsuarioService.salvarFoto(id, arquivo));
    }
}