# Zombie Lane Client — Releases

This repository hosts the public source snapshot of the Zombie Lane client and the binary releases for alpha testers.

- `main` contains the public source snapshot up to `v0.1.3`. It does not include game assets, game data, the Java runtime, the port JARs, or generated release artifacts.
- Active `0.2.x` development is private. Alpha builds of the `0.2.x` line are published under Releases as binaries only, without source code.
- The `releases` branch contains only this file. Tags for binary releases point here, not at `main`.

## Verifying a download

Each release includes `SHA256SUMS.txt`. On Windows:

```powershell
Get-FileHash -Algorithm SHA256 -LiteralPath .\Zombie-Lane-Alpha-0.2.0.zip
```

Compare the result with the hash in `SHA256SUMS.txt`.

No license is included. Nothing in this repository grants redistribution rights.
