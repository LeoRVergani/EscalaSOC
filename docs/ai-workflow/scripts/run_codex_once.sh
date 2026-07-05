#!/usr/bin/env bash
set -euo pipefail

cd /home/lvergani/AndroidStudioProjects/EscalaSOC

PROMPT_FILE="docs/ai-workflow/NEXT_CODEX_PROMPT.md"
RESULT_FILE="docs/ai-workflow/CODEX_RESULT.md"

if [ ! -f "$PROMPT_FILE" ]; then
  echo "ERRO: $PROMPT_FILE não existe."
  exit 1
fi

echo "== Iniciando Codex =="
date

codex exec "$(cat "$PROMPT_FILE")" | tee "$RESULT_FILE"

echo
echo "== Git status após Codex =="
git status

echo
echo "== Diff stat =="
git diff --stat

echo
echo "== Diff check =="
git diff --check || true

echo
echo "== Build =="
./gradlew clean assembleDebug
