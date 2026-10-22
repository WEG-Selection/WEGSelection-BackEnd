
package com.example.WEG_Selection.notificacao.service;

import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificacaoAprovacaoService {

    private final IndicacaoRepository indicacaoRepository;
    private final EmailService emailService;

    @Transactional(readOnly = true)
    public void notificarAprendizAprovado(Long indicacaoId) {
        var indicacao = indicacaoRepository.findById(indicacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Indicação não encontrada: " + indicacaoId
                ));

        var aprendiz = indicacao.getAprendiz();
        var turma = aprendiz.getTurma();
        var coordenador = turma.getCoordenador();

        String emailAprendiz = aprendiz.getEmail();
        String emailCoordenador = coordenador.getEmail();

        if (emailAprendiz == null || emailAprendiz.isBlank()) {
            log.warn("Aprendiz {} sem e-mail cadastrado.", aprendiz.getId());
            return;
        }

        Map<String, ?> variaveis = Map.of(
                "nomeAprendiz", aprendiz.getNomeCompleto()
        );

        try {
            emailService.enviarEmailHtml(
                    List.of(emailAprendiz),
                    List.of(emailCoordenador),
                    "Sua indicação foi aprovada - WEG Selection",
                    "aprendiz-aprovado.html",
                    variaveis
            );
        } catch (Exception exception) {
            log.error(
                    "Falha ao enviar notificação de aprovação da indicação {}.",
                    indicacaoId,
                    exception
            );
        }
    }
}
