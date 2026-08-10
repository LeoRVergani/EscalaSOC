#!/usr/bin/env bash
set -euo pipefail

# Gera um APK release de TESTE contra o Firebase de staging (ou qualquer
# EXPECTED_FIREBASE_PROJECT explícito), sempre passando primeiro pelo guard
# de verify-firebase-target.sh. Nunca copia o APK para o sistema de
# atualização (Dropbox/version.json) nem altera versionCode/versionName —
# isso continua sendo uma ação manual explícita separada (ver
# docs/spec/09-RELEASE-E-VERSIONAMENTO.md).
#
# Uso:
#   ./scripts/build-release-staging.sh
#   EXPECTED_FIREBASE_PROJECT=escalaici ./scripts/build-release-staging.sh

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
cd "$REPO_ROOT"

EXPECTED_FIREBASE_PROJECT="${EXPECTED_FIREBASE_PROJECT:-escala-ici-staging}" \
  "$SCRIPT_DIR/verify-firebase-target.sh"

./gradlew assembleRelease validateSigningRelease

APK_PATH="$REPO_ROOT/app/build/outputs/apk/release/app-release.apk"
if [[ ! -f "$APK_PATH" ]]; then
  echo "ERROR: APK não encontrado em $APK_PATH" >&2
  exit 1
fi

APK_SIZE_BYTES="$(stat -c%s "$APK_PATH" 2>/dev/null || stat -f%z "$APK_PATH")"

echo ""
echo "APK gerado: $APK_PATH"
# stat -c%s dá o tamanho real em bytes; `du -h` mede blocos de disco
# alocados, que neste ambiente relatou 209M para um arquivo de ~80MB
# (reflink/CoW ou outra particularidade do filesystem) — nunca confiável
# para reportar tamanho de arquivo aqui.
echo "Tamanho: $APK_SIZE_BYTES bytes ($(awk -v b="$APK_SIZE_BYTES" 'BEGIN { printf "%.1f MB", b/1024/1024 }'))"
echo "SHA-256: $(sha256sum "$APK_PATH" | cut -d' ' -f1)"
echo ""
echo "Este APK é só para teste local — NÃO foi copiado para o sistema de"
echo "atualização (Dropbox/version.json) nem versionCode/versionName foram alterados."
