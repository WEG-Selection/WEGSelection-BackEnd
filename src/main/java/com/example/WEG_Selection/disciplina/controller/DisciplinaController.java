package com.example.WEG_Selection.disciplina.controller;

import com.example.WEG_Selection.disciplina.dto.DisciplinaRequestDTO;
import com.example.WEG_Selection.disciplina.dto.DisciplinaResponseDTO;
import com.example.WEG_Selection.disciplina.service.DisciplinaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/disciplinas")
@RequiredArgsConstructor
public class DisciplinaController {

    private final DisciplinaService disciplinaService;

    @GetMapping
    public ResponseEntity<Page<DisciplinaResponseDTO>> findAll(Pageable pageable) {
        return ResponseEntity.ok(disciplinaService.findAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DisciplinaResponseDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(disciplinaService.findById(id));
    }

    @PostMapping
    public ResponseEntity<DisciplinaResponseDTO> create(@Valid @RequestBody DisciplinaRequestDTO request) {
        DisciplinaResponseDTO response = disciplinaService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<DisciplinaResponseDTO> update(
            @PathVariable Long id,
            @Valid @RequestBody DisciplinaRequestDTO request
    ) {
        return ResponseEntity.ok(disciplinaService.update(id, request));
    }
}