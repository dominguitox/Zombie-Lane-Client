# Release 0.1.4

**Applies to:** the public `0.1.4` client tree.

`0.1.4` is the offline, self-contained public client. It is based on the
public `0.1.3` source tree and is independent from any later private
development line.

## Summary

- Offline only: the client has no online/server mode, no online accounts, no
  connection fields and no connection check button.
- No diagnostic reports: no consent dialog, no report token, no report queue
  and no report uploads.
- No stable project-host references remain in launcher text, release notes,
  build output, source documentation or tests.

## Launcher after 0.1.4

On first run the launcher asks for the language (English, French, Italian,
German or Spanish), stores it in `launcher.properties` and applies it to the
selected profile. The single launcher screen then offers only:

- **Local profile**: choose an existing LOCAL account or create a new one.
- **Game options**: fullscreen, maximized, window size in pixels, pause on
  focus loss, sound, zombie spawn multiplier.
- **Cheats**: infinite energy and reversible infinite cash.
- **Restore safe defaults**.
- **Advanced**: log level, GL debug, show CMD on next launch.
- **Play** and **Cancel**.

## Removed modules

The following launcher-only modules were deleted together with their tests:

- `SessionReport.java` (session report builder, queue and uploader)
- `AlphaConsent.java` (report consent dialog and storage)
- `ConnectivityChecks.java` (connection checks against project hosts)
- `ServerConnection.java` (online account and server connection)
- `ServerSaveSync.java` (server save download/upload)

`PendingCredentials.java` stays because the game's own session bootstrap
still consumes it; the launcher never stages a password in this offline
client.

## Startup cleanup

`IosMain.scrubLegacyData` removes leftovers from older builds in the profile
root: `report-token.txt`, `alpha.properties`, `logs/informes`,
`logs/sesiones`, `logs/sesion-en-curso.properties` and
`logs/session-in-progress.properties`. `PreLauncherState.load` ignores the
legacy connection keys (`mode`, `server.host`, `server.port`, `server.user`,
`server.remember-user`) and rewrites `launcher.properties` without them.

## Command line

Only these flags remain: `--data-dir DIR`, `--no-profile-picker`,
`--no-launcher`, `--gl-debug`, `--no-audio` and `--help`. `--mode`, `--server`
and `--user` were removed.

## Build and verification

The release is built with `-Release` from the tagged commit. The build
script compiles the explicit class list, verifies the no-op release stubs,
rejects removed online/report classes and project-host references in the
assembled package, and runs the headless `--help` smoke test.
