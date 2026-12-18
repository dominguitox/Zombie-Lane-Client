# Zombie Lane Client (Alpha)

Unofficial, non-commercial source release of the offline Zombie Lane client and its launcher.

This repository contains the sanitized client source and the release build script. It does not include game assets, game data, a Java runtime, the port JARs, LWJGL binaries, a server, server data, or generated release artifacts. The release is assembled locally from user-supplied assets.

Since `0.1.4` the public client is offline only: it has no server/online mode, no online accounts, no connection UI and no diagnostic reports. The launcher only offers the language selector (first run and in the launcher screen), the local profile picker (create or switch LOCAL account), launch/game options and cheats.

## Source modules

- Client game sources: `src/game-ios`, `src/compat-ios`, `src/runtime-ios`
- Launcher sources: `src/launcher`, `src/launcher-ios`
- Desktop and platform sources: `src/platform-1001`, `src/j2me-desktop`, `src/gles-desktop`, `src/audio-desktop`, `src/compat-android`, `src/stub-runtime`
- Release stubs: `src-release` (the no-op player-edition `DevMode` and `LauncherDevOptions`)
- Build tooling: `tools`

The public tree does not contain `src-dev`, server code, server data, or development launcher hooks.

## Requirements

- Windows with PowerShell 5.1 or newer.
- A JDK 21 or newer with `javac` on `PATH`, or pass `-JavacPath`. The build was verified with Temurin 25.0.4.1.
- Git, for source provenance and the `-Release` check.
- An external assets root containing:
  - `runtime\bin\java.exe` (Java 21 or newer runtime; this runtime is copied into the release)
  - `lib\` (the port JARs and LWJGL 3.4.3)
  - `game-assets-ios\` (the game asset bundle)

The build does not require `runtime\bin\javac.exe` in the assets root. The compiler comes from the JDK on `PATH` or from `-JavacPath`.

## Build

From the repository root:

```powershell
powershell -ExecutionPolicy Bypass -File tools\build-client.ps1 `
    -AssetsRoot "C:\path\to\Zombie-Lane-Assets" `
    -Version 0.1.5 `
    -Release
```

The default output is a sibling of this repository:

- Release folder: `..\Zombie-Lane-Alpha-0.1.5`
- Release zip: `..\Zombie-Lane-Alpha-0.1.5.zip`

Options:

- `-AssetsRoot`: external assets root (required). It must contain `runtime\`, `lib\` and `game-assets-ios\`.
- `-OutputRoot`: override the release folder. The default is `..\Zombie-Lane-Alpha-<version>`.
- `-Version`: release version. The default is `0.1.5`.
- `-JavacPath`: explicit JDK compiler path.
- `-Release`: require clean, committed sources. Use this for a public release.
- `-SkipZip`: assemble the folder but do not create the zip.
- `-SkipSmoke`: skip the headless launcher smoke test.

Without `-Release`, uncommitted sources are allowed and `VERSION.txt` records the build as dirty. A public release must be built with `-Release`.

The build:

1. Compiles `tools/client-classes.txt` against `src` and `src-release` with `--release 21` and UTF-8.
2. Verifies the no-op release `DevMode` and `LauncherDevOptions` bytecode with `javap`.
3. Copies `runtime`, `lib`, and `game-assets-ios` from the assets root, excluding backup directories.
4. Copies the compiled classes into `client-overrides` and adds the launcher, `VERSION.txt`, and `RELEASE-NOTES.txt`.
5. Rejects server code and data, sources, tools, tests, docs, build scripts, dev classes, smoke/probe classes, removed online/report classes, project-host references, archives, and other unexpected entries.
6. Runs a headless `zlport.launcher.IosMain --help` smoke test and checks that the `[dev]` banner is absent and that the help text has no removed online flags.
7. Creates and verifies the zip, then prints its size and SHA-256.

### Version 0.1.5

`0.1.5` is the final public offline release:

- The launcher has a language selector; changing it updates the launcher texts immediately, saves the preference and applies the chosen language to the game profile on Play.
- `-AssetsRoot` is required and has no default path in the build script.

### Version 0.1.4

`0.1.4` turns the public client into an offline, self-contained game client:

- Removed online play: no server/online mode, host/port/user/password fields, account registration, server save sync, launch gate, connection check button, `--mode`, `--server` or `--user` flags. The game always runs with the network guard installed.
- Removed diagnostic reports: no consent dialog, report token, pending/sent report queue or crash-report upload. Local crash logs are still written next to the game logs.
- Removed all stable project-host references from launcher text, release notes, build output and documentation.
- On startup the client removes leftovers from older builds (report token, consent file, pending/sent reports, staged report sessions and the in-progress session marker) and drops legacy connection keys from `launcher.properties`.
- The launcher keeps the first-run language selector, the local profile picker (create or switch LOCAL account), the game options (window size, fullscreen, maximized, pause on focus loss, sound, zombie spawn multiplier), the cheats (infinite energy, reversible infinite cash), the safe-defaults button and the advanced diagnostics section.
- The build rejects removed online/report classes and project-host references in the assembled package.

See [0.1.4 notes](docs/release-0.1.4.md) and [0.1.5 notes](docs/release-0.1.5.md). Earlier releases are documented in `docs/release-0.1.1.md`, `docs/release-0.1.2.md` and `CHANGELOG.md`; `docs/language.md` describes the language flow.

## Run

Extract the zip and run:

```text
Run Zombie Lane Alpha.bat
```

A Java runtime is bundled in `runtime\`; no system Java installation is required. The client runs offline and never opens network connections.

## Sanitization

The public source tree and the generated release are checked for development and server artifacts:

- No `src-dev`, server code, server data, or user credential files.
- `src-release` contains only the no-op release stubs.
- `client-overrides` is generated and ignored by Git.
- `runtime`, `lib`, and `game-assets-ios` are ignored by Git and supplied externally.
- The release contains only `runtime`, `lib`, `game-assets-ios`, `client-overrides`, `Run Zombie Lane Alpha.bat`, `VERSION.txt`, and `RELEASE-NOTES.txt`.
- The release contains no project-host references in its text files.

## Status

Alpha. Expect incomplete behavior, bugs, missing assets, and changes to internal interfaces.

## License

No license file is included. The license must be chosen by the maintainer before redistribution.
