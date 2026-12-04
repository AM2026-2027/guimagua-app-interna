#!/usr/bin/env bash
# Verifica as fronteiras entre camadas (AGENTS.md, secção 6).
# - Só data/ e core/di/ podem importar o Firebase.
# - A ui/ não pode importar a camada data/.
# - O domain/ é Kotlin puro: sem Android nem Firebase.
set -euo pipefail

ROOT="app/src/main/java/pt/guimagua/interna"
status=0

report() {
  echo "❌ $1"
  echo "$2" | sed 's/^/   /'
  status=1
}

firebase_outside=$(grep -rlE '^import com\.google\.firebase' --include='*.kt' "$ROOT" | grep -vE "^$ROOT/(data|core/di)/" || true)
[ -n "$firebase_outside" ] && report "Imports do Firebase fora de data/ e core/di/:" "$firebase_outside"

data_in_ui=$(grep -rlE '^import pt\.guimagua\.interna\.data\.' --include='*.kt' "$ROOT/ui" || true)
[ -n "$data_in_ui" ] && report "A ui/ importa a camada data/ (usar as interfaces do domain/):" "$data_in_ui"

android_in_domain=$(grep -rlE '^import (android|androidx|com\.google)\.' --include='*.kt' "$ROOT/domain" || true)
[ -n "$android_in_domain" ] && report "O domain/ importa Android ou Firebase (tem de ser Kotlin puro):" "$android_in_domain"

if [ "$status" -eq 0 ]; then
  echo "✅ Fronteiras entre camadas respeitadas."
fi
exit "$status"
