package com.example.WEG_Selection.indicacao.dto;

import java.util.List;

public record DashboardResponseDTO(
        MetricasGeraisDTO metricasGerais,
        List<SituacaoAprendizDTO> situacaoAprendizes,
        List<ComparativoTurmaDTO> comparativoTurmas,
        OportunidadesResumoDTO oportunidadesEmAberto
) {}