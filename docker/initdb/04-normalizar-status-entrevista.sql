-- Roda depois da restauração do backup (01), no banco local do Docker. Mesmo script de docs/sql/normalizar_status_entrevista_enum.sql.
-- Normaliza entrevista.status para o enum fechado StatusEntrevista (RF16-A2, spec 005):
-- AGENDADA, APROVADO, REPROVADO ou CANCELADA (anulada porque o aprendiz foi selecionado em outra vaga, RF16-A7).
--
-- Dados antigos têm valores fora do enum (ex.: CONCLUIDA). Com eles, GET /api/v1/entrevistas
-- responde 500 ("No enum constant StatusEntrevista.CONCLUIDA") e a tela de entrevistas não abre.
--
-- Regra: se a entrevista tem resultado APROVADO ou REPROVADO registrado, o status vira esse
-- resultado; sem resultado final, volta a AGENDADA (o resultado ainda pode ser registrado).
-- Pode rodar mais de uma vez: só mexe em linhas com valor fora do enum.
--
-- Conferir antes:  SELECT status, COUNT(*) FROM weg_selection.entrevista GROUP BY status;

UPDATE weg_selection.entrevista e
SET status = COALESCE(
        (SELECT r.resultado
           FROM weg_selection.resultado_entrevista r
          WHERE r.entrevista_id = e.id
            AND r.resultado IN ('APROVADO', 'REPROVADO')
          LIMIT 1),
        'AGENDADA')
WHERE e.status IS NULL
   OR e.status NOT IN ('AGENDADA', 'APROVADO', 'REPROVADO', 'CANCELADA');
