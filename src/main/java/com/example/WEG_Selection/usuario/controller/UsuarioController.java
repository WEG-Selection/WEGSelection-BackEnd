package com.example.WEG_Selection.usuario.controller;

import com.example.WEG_Selection.usuario.dto.UsuarioPermissoesResponseDTO;
import com.example.WEG_Selection.usuario.dto.UsuarioRequestDTO;
import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import com.example.WEG_Selection.usuario.dto.UsuarioUpdateRequestDTO;
import com.example.WEG_Selection.usuario.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping
    public ResponseEntity<Page<UsuarioResponseDTO>> findAll(
            Pageable pageable
    ){
        return ResponseEntity.ok(usuarioService.findAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UsuarioResponseDTO> findById(
            @PathVariable UUID id
    ){
        return ResponseEntity.ok(usuarioService.findById(id));
    }

    @PostMapping
    public ResponseEntity<UsuarioResponseDTO> create(
            @Valid @RequestBody UsuarioRequestDTO request
    ){
        UsuarioResponseDTO response = usuarioService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}/escopo")
    public ResponseEntity<UsuarioResponseDTO> fullUpdate(
            @PathVariable UUID id,
            @Valid @RequestBody UsuarioUpdateRequestDTO request
    ){
        return ResponseEntity.ok(usuarioService.fullUpdate(id, request));
    }

    //@PatchMapping("/{id}")
    //public ResponseEntity<UsuarioResponseDTO> partialUpdate(
    //        @PathVariable UUID id,
    //        @Valid @RequestBody UsuarioUpdateRequestDTO partialRequest
    //){
    //    return ResponseEntity.ok(usuarioService.partialUpdate(id, partialRequest));
    //}

    @GetMapping("/{id}/permissoes")
    public ResponseEntity<UsuarioPermissoesResponseDTO> findPermissoesByUsuarioId(@PathVariable UUID id) {
        return ResponseEntity.ok(usuarioService.findPermissoesByUsuarioId(id));
    }
}