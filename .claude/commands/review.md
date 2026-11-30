---
description: Independent review of everything built since the shell
argument-hint: [optional focus]
---

Use the `reviewer` subagent to review every change since the `shell` tag (`git diff shell`, plus untracked files). Focus: $ARGUMENTS

Show its findings most severe first, each with file:line, how it fails, and the fix. Mark any you think are wrong, and why. Change no code until I pick which to fix.
