package com.example.WEG_Selection.oportunidade.controller;

import com.example.WEG_Selection.oportunidade.dto.OportunidadeRequestDTO;
import com.example.WEG_Selection.oportunidade.dto.OportunidadeResponseDTO;
import com.example.WEG_Selection.oportunidade.service.OportunidadeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/oportunidades")
@RequiredArgsConstructor
public class OportunidadeController {

    private final OportunidadeService oportunidadeService;

    @GetMapping
    public ResponseEntity<Page<OportunidadeResponseDTO>> findAll(Pageable pageable) {
        return ResponseEntity.ok(oportunidadeService.findAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OportunidadeResponseDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(oportunidadeService.findById(id));
    }

    @PostMapping
    public ResponseEntity<OportunidadeResponseDTO> create(@Valid @RequestBody OportunidadeRequestDTO request) {
        OportunidadeResponseDTO response = oportunidadeService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<OportunidadeResponseDTO> update(
            @PathVariable Long id,
            @Valid @RequestBody OportunidadeRequestDTO request
    ) {
        return ResponseEntity.ok(oportunidadeService.update(id, request));
    }
}