# Release 0.1.5

**Applies to:** the public `0.1.5` client tree.

`0.1.5` is the final public offline release. It builds on `0.1.4` and closes
the remaining launcher gaps.

## Changes

- **Language selector in the launcher**: the launcher screen now has a
  language section with the five supported languages (English, French,
  Italian, German, Spanish). Changing it updates every launcher text
  immediately, saves the preference to `launcher.properties`, keeps the
  edited option values and the selected local profile, and applies the chosen
  language to the game profile on Play. The first-run language dialog still
  appears when no preference exists yet.
- **Build script without machine-specific defaults**: `-AssetsRoot` is
  required and has no default path; `tools/build-client.ps1` fails with a
  clear message when it is omitted. The external assets root must contain
  `runtime\`, `lib\` and `game-assets-ios\`.

## Launcher

The launcher offers only: language selector, local profile picker (create or
switch LOCAL account), game options (window size, fullscreen, maximized, pause
on focus loss, sound, zombie spawn multiplier), cheats (infinite energy,
reversible infinite cash), safe defaults, advanced diagnostics, Play and
Cancel. The client is offline only and never opens network connections; no
diagnostic reports are sent and no project-host or personal paths are
referenced.

## Build and verification

The release is built with `-Release -AssetsRoot <path> -Version 0.1.5` from
the tagged commit. The build script compiles the explicit class list, verifies
the no-op release stubs, rejects removed online/report classes and
project-host references in the assembled package, and runs the headless
`--help` smoke test.
