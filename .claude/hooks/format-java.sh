#!/usr/bin/env bash
# Stop hook: run Spotless once per turn, only if Java files changed, so `./mvnw verify` never
# fails on formatting. Once per turn rather than per edit, because each Maven run costs seconds.
cd "$CLAUDE_PROJECT_DIR" || exit 0

if git status --porcelain -- api/src | grep -q '\.java$'; then
  (cd api && ./mvnw -q spotless:apply >/dev/null 2>&1)
fi
exit 0
