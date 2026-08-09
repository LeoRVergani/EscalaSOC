#!/usr/bin/env bash
set -euo pipefail

# Falha explicitamente se app/google-services.json (usado por qualquer build
# `release`, já que só `debug` tem override de sourceSet) não apontar para o
# projeto Firebase esperado. Existe para nunca mais repetir o incidente
# documentado em docs/FIREBASE-AMBIENTES-ANDROID.md: um APK release
# compilado silenciosamente contra o projeto errado, fazendo "Entrar com
# Microsoft" falhar com "Não foi possível autenticar." sem nenhuma pista de
# causa raiz na tela.
#
# Uso:
#   ./scripts/verify-firebase-target.sh
#   EXPECTED_FIREBASE_PROJECT=escalaici ./scripts/verify-firebase-target.sh
#
# Default (fase atual de desenvolvimento/teste): escala-ici-staging.
# Quando a produção oficial for decidida, rodar com
# EXPECTED_FIREBASE_PROJECT=escalaici (ou o project_id de produção definitivo)
# em vez de mudar este script.

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
GOOGLE_SERVICES_FILE="$REPO_ROOT/app/google-services.json"
EXPECTED_FIREBASE_PROJECT="${EXPECTED_FIREBASE_PROJECT:-escala-ici-staging}"

if [[ ! -f "$GOOGLE_SERVICES_FILE" ]]; then
  echo "ERROR: $GOOGLE_SERVICES_FILE não encontrado." >&2
  echo "Esse arquivo é local/gitignored — copie o google-services.json do" >&2
  echo "projeto Firebase correto para lá antes de buildar release." >&2
  exit 1
fi

if command -v jq >/dev/null 2>&1; then
  ACTUAL_PROJECT="$(jq -r '.project_info.project_id // empty' "$GOOGLE_SERVICES_FILE")"
else
  ACTUAL_PROJECT="$(grep -o '"project_id"[[:space:]]*:[[:space:]]*"[^"]*"' "$GOOGLE_SERVICES_FILE" | head -1 | sed -E 's/.*"([^"]+)"$/\1/')"
fi

if [[ -z "$ACTUAL_PROJECT" ]]; then
  echo "ERROR: não foi possível extrair project_id de $GOOGLE_SERVICES_FILE." >&2
  exit 1
fi

if [[ "$ACTUAL_PROJECT" != "$EXPECTED_FIREBASE_PROJECT" ]]; then
  {
    echo "ERROR: Firebase target mismatch"
    echo ""
    echo "Expected:"
    echo "  $EXPECTED_FIREBASE_PROJECT"
    echo ""
    echo "Found:"
    echo "  $ACTUAL_PROJECT"
    echo ""
    echo "Release cancelado para evitar gerar um APK apontando para o Firebase errado."
    echo "Veja docs/FIREBASE-AMBIENTES-ANDROID.md para trocar o alvo corretamente."
  } >&2
  exit 1
fi

echo "Firebase target OK: $ACTUAL_PROJECT ($GOOGLE_SERVICES_FILE)"
