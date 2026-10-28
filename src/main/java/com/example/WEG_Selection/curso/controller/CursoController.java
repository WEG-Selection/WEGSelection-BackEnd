package com.example.WEG_Selection.curso.controller;

import com.example.WEG_Selection.curso.dto.CursoRequestDTO;
import com.example.WEG_Selection.curso.dto.CursoResponseDTO;
import com.example.WEG_Selection.curso.service.CursoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/cursos")
@RequiredArgsConstructor
public class CursoController {

    private final CursoService cursoService;

    @GetMapping
    public ResponseEntity<Page<CursoResponseDTO>> findAll(Pageable pageable) {
        return ResponseEntity.ok(cursoService.findAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CursoResponseDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(cursoService.findById(id));
    }

    @PostMapping
    public ResponseEntity<CursoResponseDTO> create(@Valid @RequestBody CursoRequestDTO request) {
        CursoResponseDTO response = cursoService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<CursoResponseDTO> update(
            @PathVariable Long id,
            @Valid @RequestBody CursoRequestDTO request
    ) {
        return ResponseEntity.ok(cursoService.update(id, request));
    }
}