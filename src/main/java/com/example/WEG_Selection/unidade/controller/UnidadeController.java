package com.example.WEG_Selection.unidade.controller;

import com.example.WEG_Selection.unidade.dto.UnidadeResponseDTO;
import com.example.WEG_Selection.unidade.service.UnidadeService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RequiredArgsConstructor
@RestController
@RequestMapping("/v1/unidades")
public class UnidadeController {

    private final UnidadeService unidadeService;

    @GetMapping
    public ResponseEntity<Page<UnidadeResponseDTO>> findAll(
            Pageable pageable
    ){
        return ResponseEntity.ok(unidadeService.findAll(pageable));
    }

}
