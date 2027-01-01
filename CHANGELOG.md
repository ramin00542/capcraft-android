# Changes in this fork

Modified from CapCraft for Android (AGPL-3.0). Each change is dated, as the licence asks.

## 1 January 2027
- Removed three more `!!` null assertions in the animation and effect panels in favour of safe
  calls, with no change in behaviour.

## 28 December 2026
- Removed four `!!` null assertions in the editor (effect settings, undo/redo selection) in
  favour of safe calls, with no change in behaviour.
- Pull requests are built before they are merged (a new CI workflow), so a change that does not
  compile can no longer reach main.
- On Android 15 and later, an export in the background runs as a media-processing foreground
  service, the type Android made for transcoding, instead of data sync.
- Release drafts get notes generated from the merged pull requests.
- The README's download links and the app's source link point to this fork.
- The three largest UI files (Home, Text tool, panel host) are split into 22 smaller files, one
  screen or tool each, with no change in behaviour.
- Dependabot opens weekly dependency updates; patch and minor ones merge themselves once CI passes.
- AGENTS.md: a map of the code and the rules for editing it, for people and AI assistants.

## 27 December 2026
- Open a video or photo in CapCraft from another app: it's in "Open with" and in a gallery's
  "Edit in" list, and starts a new project with it, as sharing to CapCraft already did.
  From CapCraft Forge (android-forge/capcraft-forge, 6 December 2026).
- If CapCraft closes unexpectedly, the next launch shows what went wrong, with "Copy and report"
  (copies it and opens this project's GitHub issues) or "Dismiss". Nothing is sent unless you
  choose to. From CapCraft Forge (6 December 2026).
