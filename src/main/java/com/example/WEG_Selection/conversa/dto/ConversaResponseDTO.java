package com.example.WEG_Selection.conversa.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Resposta de uma conversa registrada ou consultada.
 *
 * <p>Devolve o conteúdo da conversa — dado que só pode ser lido por quem tem
 * {@code CONVERSA_VISUALIZAR} (constituição, regra 4) —, o autor, as
 * competências marcadas e os instantes de conversa e de registro.</p>
 *
 * <p>Atende RF05-A1 e RF06-A1 (specs/002-conversas-e-interesses).</p>
 */
@Schema(name = "Conversa", description = "Conversa registrada com o aprendiz, com autor, competências marcadas e instantes.")
public record ConversaResponseDTO(

        @Schema(description = "Identificador da conversa", example = "10")
        Long id,

        @Schema(description = "Identificador do aprendiz da conversa", example = "7")
        Long aprendizId,

        @Schema(description = "Autor da conversa: o usuário logado que a registrou")
        Autor autor,

        @Schema(description = "Instante da conversa", example = "2026-02-18T14:30:00Z")
        OffsetDateTime dataConversa,

        @Schema(description = "Assunto da conversa, quando informado", example = "Acompanhamento da semana")
        String assunto,

        @Schema(description = "Texto da conversa", example = "Apresentou boa comunicação no feedback do grupo.")
        String conteudo,

        @Schema(description = "Competências marcadas na conversa")
        List<CompetenciaResponseDTO> competencias,

        @Schema(description = "Instante de registro da conversa", example = "2026-02-18T14:30:00Z")
        OffsetDateTime criadoEm
) {

    /**
     * Autor da conversa (usuário logado que a registrou).
     *
     * @param id   id do usuário autor
     * @param nome nome do usuário autor
     */
    @Schema(name = "AutorConversa", description = "Usuário autor da conversa.")
    public record Autor(

            @Schema(description = "Identificador do usuário autor", example = "3")
            Long id,

            @Schema(description = "Nome do usuário autor", example = "Maria Souza")
            String nome
    ) {
    }
}
