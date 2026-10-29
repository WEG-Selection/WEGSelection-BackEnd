package com.example.WEG_Selection.aprendiz.controller;

import com.example.WEG_Selection.aprendiz.dto.AprendizRequestDTO;
import com.example.WEG_Selection.aprendiz.dto.AprendizResponseDTO;
import com.example.WEG_Selection.aprendiz.model.enums.Materia;
import com.example.WEG_Selection.aprendiz.service.AprendizService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/aprendizes")
@RequiredArgsConstructor
public class AprendizController {

    private final AprendizService aprendizService;

    @GetMapping
    public ResponseEntity<Page<AprendizResponseDTO>> findAll(Pageable pageable) {
        return ResponseEntity.ok(aprendizService.findAll(pageable));
    }

    @GetMapping("/elegiveis/coordenador/{coordenadorId}")
    public ResponseEntity<List<AprendizResponseDTO>> buscarElegiveisParaIndicacao(@PathVariable Long coordenadorId) {
        return ResponseEntity.ok(aprendizService.buscarElegiveisParaIndicacao(coordenadorId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AprendizResponseDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(aprendizService.findById(id));
    }

    @PostMapping
    public ResponseEntity<AprendizResponseDTO> create(@Valid @RequestBody AprendizRequestDTO request) {
        AprendizResponseDTO response = aprendizService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<AprendizResponseDTO> update(
            @PathVariable Long id,
            @Valid @RequestBody AprendizRequestDTO request
    ) {
        return ResponseEntity.ok(aprendizService.update(id, request));
    }

    @PostMapping("/importar/turma/{turmaId}")
    public ResponseEntity<List<AprendizResponseDTO>> importarPlanilhaPorTurma(@PathVariable Long turmaId) throws Exception {
        return ResponseEntity.ok(aprendizService.importarPlanilhaPorTurma(turmaId));
    }

    @PostMapping("/ranking")
    public ResponseEntity<List<AprendizResponseDTO>> buscarRanking(@RequestBody Map<Materia, BigDecimal> pesosVaga) {
        return ResponseEntity.ok(aprendizService.buscarRankingComPesos(pesosVaga));
    }

    @GetMapping("/ranking-media-global")
    public ResponseEntity<List<AprendizResponseDTO>> buscarRankingPorMediaGlobal() {
        return ResponseEntity.ok(aprendizService.buscarRankingPorMediaGlobal());
    }
}