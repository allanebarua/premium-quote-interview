#!/usr/bin/env bash
# PostToolUse hook: format the web file Claude just wrote, so AI output always matches Prettier.
file=$(jq -r '.tool_input.file_path // empty')

case "$file" in
  "$CLAUDE_PROJECT_DIR"/web/src/*.ts | "$CLAUDE_PROJECT_DIR"/web/src/*.vue | "$CLAUDE_PROJECT_DIR"/web/src/*.css)
    cd "$CLAUDE_PROJECT_DIR/web" && npx --no-install prettier --write "$file" >/dev/null 2>&1
    ;;
esac
exit 0
