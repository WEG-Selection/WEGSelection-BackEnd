package com.example.WEG_Selection.alocacao.controller;

import com.example.WEG_Selection.alocacao.dto.AlocacaoRequestDTO;
import com.example.WEG_Selection.alocacao.dto.AlocacaoResponseDTO;
import com.example.WEG_Selection.alocacao.service.AlocacaoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/alocacoes")
@RequiredArgsConstructor
public class AlocacaoController {

    private final AlocacaoService alocacaoService;

    @GetMapping
    public ResponseEntity<Page<AlocacaoResponseDTO>> findAll(Pageable pageable) {
        return ResponseEntity.ok(alocacaoService.findAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AlocacaoResponseDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(alocacaoService.findById(id));
    }

    @PostMapping
    public ResponseEntity<AlocacaoResponseDTO> create(@Valid @RequestBody AlocacaoRequestDTO request) {
        AlocacaoResponseDTO response = alocacaoService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<AlocacaoResponseDTO> update(
            @PathVariable Long id,
            @Valid @RequestBody AlocacaoRequestDTO request
    ) {
        return ResponseEntity.ok(alocacaoService.update(id, request));
    }
}