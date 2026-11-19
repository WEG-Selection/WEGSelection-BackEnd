#!/bin/sh
# Roda só na primeira subida do container (volume do banco vazio): restaura o backup
# database/backup/weg_selection.backup no banco local. Dono e permissões do banco de
# origem (Neon) são ignorados.
set -e

echo "[initdb] Restaurando database/backup/weg_selection.backup em $POSTGRES_DB..."
if pg_restore --no-owner --no-privileges -U "$POSTGRES_USER" -d "$POSTGRES_DB" /backup/weg_selection.backup; then
  echo "[initdb] Backup restaurado."
else
  echo "[initdb] pg_restore terminou com avisos (veja acima); o banco segue com o que foi restaurado."
fi
