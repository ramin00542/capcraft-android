# Guide for AI assistants (and people) editing CapCraft

## Where things live
- `src/crates/concat-*`: the Rust engine, one crate per job (project model, media decode/encode,
  render, export, effects, text, speech, vision). `src/crates/capcraft-android/src`: the bridge
  the app calls through UniFFI.
- `src/crates/concat-effects/packages/<id>/`: one filter, effect or transition each
  (`effect.toml` + `effect.wgsl` + `fixtures.toml`). A new effect is a new folder.
- `src/crates/capcraft-android/android/app/src/main/java/.../capcraft/`: the Kotlin app.
  - `ui/home/`: HomeScreen (tabs and navigation), EditTab, ProjectsTab, SettingsTab,
    LanguageScreen, AboutScreens, HomeSheets, HomeTheme, HomeData.
  - `ui/editor/`: EditorScreen, EditorViewModel, Timeline, Dock, PreviewOverlay.
  - `ui/editor/panels/`: one tool per file. PanelHost routes to them; PanelControls holds the
    shared sliders, tabs and tiles; the Text tool is split into TextPanels, TextFonts,
    TextTemplates, TextWordArt, TextBubbles, TextStyles and TextColours.
- `assets/lang/{en,fa,ar,ja}.json`: every UI string. Add a key to all four.

## Rules
- Keep a file under about 600 lines. When one grows past it, move a self-contained part to its
  own file in the same package (top-level `private` becomes `internal`).
- Strings go through `tr("key")` / `trf("key", …)`, imported from `ui.i18n`.
- Every change goes through a pull request; CI builds the APK and must pass before merge.
- Run `python3 scripts/check-kotlin-syntax.py origin/main` before pushing.
- Add a dated line to `CHANGELOG.md` (the AGPL asks for dated changes).
