#!/usr/bin/env bash
# PreToolUse(Bash): bloquea `git push` si myexpenses-reviewer no ha dado APTO para el HEAD actual.
input="$(cat)"
# Solo cuando `git push` es un comando (tras comilla de inicio o separador ; & | ( ), no texto suelto.
echo "$input" | grep -Eq "([\"';&|(]|&&)[[:space:]]*git[[:space:]]+([^;&|\"']*[[:space:]])?push([[:space:]\"';&|)]|$)" || exit 0

root="$(git rev-parse --show-toplevel 2>/dev/null)" || exit 0
marker="$root/.claude/.review-passed"
head="$(git -C "$root" rev-parse HEAD 2>/dev/null)"

if [ -f "$marker" ] && [ "$(tr -d '[:space:]' < "$marker")" = "$head" ]; then
  exit 0
fi

echo "Push bloqueado: ejecuta primero el agente myexpenses-reviewer sobre HEAD ($head) y espera APTO PARA PUSH." >&2
exit 2
