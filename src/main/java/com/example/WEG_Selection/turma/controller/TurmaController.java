package com.example.WEG_Selection.turma.controller;

import com.example.WEG_Selection.turma.dto.TurmaResponseDTO;
import com.example.WEG_Selection.turma.dto.TurmaUpdateRequestDTO;
import com.example.WEG_Selection.turma.service.TurmaService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RequiredArgsConstructor
@RestController
@RequestMapping("/v1/turmas")
public class TurmaController {

    private final TurmaService turmaService;

    @GetMapping
    public ResponseEntity<Page<TurmaResponseDTO>> listAll(
            @PageableDefault Pageable pageable
    ){
        return ResponseEntity.ok(turmaService.findAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TurmaResponseDTO> findById(
            @PathVariable Long id
    ){
        return ResponseEntity.ok(turmaService.findById(id));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<TurmaResponseDTO> partialUpdate(
            @PathVariable Long id,
            @RequestBody TurmaUpdateRequestDTO request
    ){
        return ResponseEntity.ok(turmaService.partialUpdate(id, request));
    }
}
