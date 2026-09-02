# Daily Bounty 1.0.2 — Minecraft 26.2

Daily Bounty 1.0.2 is now available for Minecraft 26.2. This is a platform compatibility release: the bounty gameplay and server-authoritative reward rules remain unchanged.

## Compatibility

- Minecraft 26.2 only
- Fabric Loader 0.19.3 or newer compatible release
- Fabric API for Minecraft 26.2 (validated with `0.158.0+26.2`)
- Java 25
- Daily Bounty must be installed on both the server and every joining client

Use `daily-bounty-1.0.2-fabric-mc26.2.jar`. Do not use a Daily Bounty JAR built for another Minecraft version.

## Highlights

- Independent daily and weekly bounties for every player
- Seven stable task types: combat, mining, farming, item submission, fishing, biome exploration and villager trading
- Custom player GUI, legacy 9×6 menu and chat-board fallback
- Bounty Manual and administrator-only in-game Editor
- Item/XP rewards, reputation, statistics, history and reminders
- schema v3 configuration with v2 and legacy read compatibility

## Minecraft 26.2 Migration

- Updated to Java 25 and the Fabric 26.2 non-obfuscated, non-remap build model
- Migrated custom GUI rendering/input, networking and other Fabric integration points for 26.2
- Migrated world state to Minecraft 26.2's namespaced overworld SavedData location
- Added safe migration support for an existing legacy `data/daily_bounty.dat`; failed validation blocks empty-state replacement and preserves the legacy file

## Upgrade Notes

1. Stop the server or close the world, then back up the entire world and `config/daily_bounty/`.
2. Install Fabric Loader and the matching Fabric API separately—Fabric Loader is not Fabric API.
3. Remove the old Daily Bounty JAR and install only `daily-bounty-1.0.2-fabric-mc26.2.jar`.
4. Keep Minecraft, Fabric API and Daily Bounty versions aligned on the server and all clients.
5. Do not manually move `daily_bounty.dat`; let the validated migration path handle it.

Downgrading an upgraded 26.2 world to 1.21.x is not claimed to be lossless.

## Validation

- Clean build and `verifyModJar`
- Fresh dedicated-server startup, recipe/config load and clean shutdown
- Legacy world-data migration, load, save and restart
- GitHub Actions Cloud Client Smoke: startup, world, render, screenshot and clean exit
- Maintainer manual client validation
- Two-player A/B multiplayer isolation and remote dedicated-server validation

Large-server 20+/50+ player performance testing was not run and is not claimed by this release.
