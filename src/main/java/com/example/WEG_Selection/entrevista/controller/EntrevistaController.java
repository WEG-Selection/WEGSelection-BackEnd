package com.example.WEG_Selection.entrevista.controller;

import com.example.WEG_Selection.entrevista.dto.EntrevistaRequestDTO;
import com.example.WEG_Selection.entrevista.dto.EntrevistaResponseDTO;
import com.example.WEG_Selection.entrevista.dto.ResultadoEntrevistaRequestDTO;
import com.example.WEG_Selection.entrevista.service.EntrevistaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/entrevistas")
@RequiredArgsConstructor
public class EntrevistaController {

    private final EntrevistaService entrevistaService;

    @GetMapping
    public ResponseEntity<Page<EntrevistaResponseDTO>> findAll(Pageable pageable) {
        return ResponseEntity.ok(entrevistaService.findAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EntrevistaResponseDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(entrevistaService.findById(id));
    }

    @PostMapping
    public ResponseEntity<EntrevistaResponseDTO> create(@Valid @RequestBody EntrevistaRequestDTO request) {
        EntrevistaResponseDTO response = entrevistaService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<EntrevistaResponseDTO> update(
            @PathVariable Long id,
            @Valid @RequestBody EntrevistaRequestDTO request
    ) {
        return ResponseEntity.ok(entrevistaService.update(id, request));
    }

    @PostMapping("/{id}/resultado")
    public ResponseEntity<EntrevistaResponseDTO> registrarResultado(
            @PathVariable Long id,
            @Valid @RequestBody ResultadoEntrevistaRequestDTO request
    ) {
        return ResponseEntity.ok(entrevistaService.registrarResultado(id, request));
    }
}