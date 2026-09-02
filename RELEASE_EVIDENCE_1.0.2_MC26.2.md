# Daily Bounty 1.0.2 / Minecraft 26.2 Release Evidence

Release date: 2026-09-02 (Asia/Hong_Kong)

## Source and Git

- Branch: `mc/26.2`
- Starting HEAD: `8a91fe83d6a8e1945998c54677b5229984e41d80`
- Final release commit: `45f014b61c811fcbe425571688653803ffd224d1`
- Final release commit message: `docs: prepare Minecraft 26.2 release`
- Annotated tag: `v1.0.2-mc26.2`
- Local and remote peeled tag target: `45f014b61c811fcbe425571688653803ffd224d1`
- Post-release documentation: this evidence file and the Active / Released status updates are intentionally after the immutable release tag.

## Final Build

- Java: 25
- `compileJava`: PASS
- `gametestClasses`: PASS
- `clean build`: PASS
- `verifyModJar`: PASS
- `test`: NO-SOURCE
- Known compile output: two existing tooltip deprecation warnings; no build failure

## Final JAR

- Filename: `daily-bounty-1.0.2-fabric-mc26.2.jar`
- Size: 422,186 bytes
- SHA-256: `64A3CE5FC8EBD280D846024E0AD09CA7EFAF7BC98C4611489B59C955D6EAC802`
- Ordinary release JAR count: 1
- Candidate comparison: MATCH / reproducible and unchanged
- Archive comparison: MATCH
- CI artifact comparison: MATCH
- GameTest classes/resources in ordinary release JAR: 0

Verified `fabric.mod.json`:

- ID: `daily_bounty`
- Version: `1.0.2`
- Minecraft: `>=26.2 <26.3`
- Java: `>=25`
- Fabric Loader: `>=0.19.3`
- Fabric API dependency: present (`*`)
- Main entrypoint: `com.example.dailybounty.DailyBountyMod`
- Client entrypoint: `com.example.dailybounty.client.DailyBountyClient`

## GitHub Actions

- Historical Cloud Client Smoke run: `33489619738` / success
- Final workflow: `Build`
- Final run: `33623385394`
- Final run commit: `45f014b61c811fcbe425571688653803ffd224d1`
- `build` job: success, including clean build, `verifyModJar` and release JAR upload
- `client-smoke-test` job: success, including Client GameTest compile/run, world/render/screenshot and clean exit
- Final CI release JAR: 422,186 bytes, SHA-256 matches the local final JAR

## GitHub Release

- Status: PUBLISHED
- Title: `Daily Bounty 1.0.2 — Minecraft 26.2`
- Tag: `v1.0.2-mc26.2`
- URL: <https://github.com/chiwa050206/daily-bounty/releases/tag/v1.0.2-mc26.2>
- Draft: no
- Prerelease: no
- Assets: exactly one, `daily-bounty-1.0.2-fabric-mc26.2.jar`

## Download Verification

- The Release asset was downloaded into a new independent verification directory; the local final JAR was not overwritten.
- Downloaded filename: `daily-bounty-1.0.2-fabric-mc26.2.jar`
- Downloaded size: 422,186 bytes
- Downloaded SHA-256: `64A3CE5FC8EBD280D846024E0AD09CA7EFAF7BC98C4611489B59C955D6EAC802`
- Local final / archive / CI artifact / Release download size and SHA-256: MATCH
- Direct binary comparison (`fc /b`) between local final and Release download: no differences
- Downloaded JAR metadata, entrypoints and GameTest exclusion recheck: PASS

## Validation Summary

- Local build/static verification: PASS
- Dedicated server: PASS
- Legacy persistence migration/restart: PASS
- Cloud Client Smoke: PASS
- Maintainer client manual validation: PASS
- Two-player A/B multiplayer isolation and remote dedicated-server validation: PASS
- Large-scale 20+/50+ server performance: NOT RUN

## Publication Status

- Minecraft 26.2: ACTIVE / RELEASED
- Minecraft 1.21.11: VALIDATED COMPATIBILITY BASELINE
- Minecraft 1.21.7: PREVIOUS RELEASED STABLE LINE
- Minecraft 1.21.1: LTS
- CurseForge: PENDING
- MC 百科: PENDING

No known release-blocking issues were found in the completed checks.
