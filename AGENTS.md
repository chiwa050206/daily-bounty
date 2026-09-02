# Project

Daily Bounty / 每日悬赏  
Mod ID: `daily_bounty`

这是 Fabric 客户端 + 服务端 Mod。玩家拥有独立 daily/weekly 任务、进度、领取、声望、统计、历史和提醒；管理员可用 schema v3 游戏内编辑器维护任务与奖励池。

先读 `PROJECT_STATUS.md` 顶部的 2026-09 current status，再按需查阅 2026-08-28 的完整考古结果。不要把 README、外部发布页或类名存在本身当作实现/测试证据。

# Tech Stack

- Java source/target/release: 25 on `mc/26.2`; 21 on the 1.21.x branches
- Gradle Wrapper: 9.5.1（wrapper URL 为华为云镜像，SHA 已固定）
- Fabric Loom: 1.17.13
- Fabric Loader compile dependency: 0.19.3
- Gson（经 Fabric/Minecraft 依赖）用于 config
- mappings + Fabric API 按 Minecraft 分支变化：

| Branch | Minecraft | Mappings/build model | Fabric API |
| --- | --- | --- | --- |
| `mc/1.21.1` | 1.21.1 | Yarn `1.21.1+build.3` | `0.116.13+1.21.1` |
| `main`, `mc/1.21.4` | 1.21.4 | Yarn `1.21.4+build.8` | `0.119.4+1.21.4` |
| `mc/1.21.5` | 1.21.5 | Yarn `1.21.5+build.1` | `0.128.2+1.21.5` |
| local-only `mc/1.21.6` | 1.21.6 | Yarn `1.21.6+build.1` | `0.128.2+1.21.6` |
| `mc/1.21.7` | 1.21.7 | Yarn `1.21.7+build.8` | `0.129.0+1.21.7` |
| local `mc/1.21.11` | 1.21.11 | Mojang mappings bridge | `0.141.6+1.21.11` |
| `mc/26.2` | 26.2 | non-obfuscated, non-remap JAR | `0.158.0+26.2` |

Current release-preparation target is Daily Bounty 1.0.2 on `mc/26.2`, Java 25. JAR name is `daily-bounty-<mod>-fabric-mc<minecraft>.jar`.

# Repository Structure

```text
src/main/java/com/example/dailybounty/
├─ DailyBountyMod.java            common entrypoint
├─ client/                        client entrypoint and custom Screens
├─ command/                       /bounty Brigadier tree
├─ config/                        config DTOs, default config, validation
├─ data/                          PersistentState/player NBT/progress/history
├─ editor/                        editor snapshots and registry choices
├─ event/                         Fabric events and polling trackers
├─ gui/                           server snapshot and legacy 9x6 menu
├─ item/                          manual/editor registration and behavior
├─ network/                       C2S/S2C payloads
├─ reputation/                    reputation/rank/category rules
├─ reward/                        reward validation/grant
├─ task/                          type/category/selection/business service
└─ util/                          inventory and text helpers
src/main/resources/
├─ fabric.mod.json
├─ assets/daily_bounty/           lang, item definitions, models, textures
└─ data/daily_bounty/recipe/      bounty_manual recipe
run/                              local dev world/config/logs; never release it
build/                            generated artifacts
```

Important forensic fact: the directory in which this file was created (`E:\minecraft mod\daily mod`) has no `.git`. Its Java/resources/docs match Git `mc/1.21.4`, but it lacks canonical CI files and has a weaker `verifyModJar`. A sibling clone (`E:\minecraft mod\daily-bounty`) held the Git history during the audit. Future agents must locate the actual Git root with `git status` before changing/releasing; do not assume this machine-specific sibling path will always exist.

# Architecture

Core flow:

```text
BountyConfig.load
  → BountyStateManager.getOrCreatePlayer
  → PlayerBountyData.refreshAndReconcile
  → TaskSelector (deterministic per player/cycle/nonce)
  → Fabric event or polling tracker
  → TaskService.advance / submit
  → TaskProgress completed
  → TaskService.claim / claimAll
  → RewardService.grant
  → reputation/statistics/history
  → BountyStateManager.saveNow / world save
```

The server is authoritative. Custom Screen and editor clients exchange display/edit snapshots and requests only. Commands and the legacy menu must continue to call the same `TaskService` paths.

# Important Components

- `DailyBountyMod`: registers items, networking, config, commands, events and trackers.
- `DailyBountyClient`: receives player/editor S2C payloads and opens/updates Screens.
- `BountyConfig`: schema v3/v2/legacy loader, validation, runtime registry filtering, Java-built defaults (45 daily, 21 weekly, 14 root pools, 3 profiles).
- `TaskSelector`: deterministic shuffle and v2 type/v3 category quotas.
- `TaskService`: all display, submit, claim, statistics and progress event logic.
- `BountyStateManager`: overworld `PersistentState`, global selection salt and player map.
- `PlayerBountyData`: cycle lifecycle, selection reconciliation, rerolls, reset and NBT.
- `RewardService`: item/XP validation and `offerOrDrop` grant.
- `ReputationService`: default/override reputation, rank thresholds and category keys.
- `BountyGuiService` / `BountyGuiNetworking`: custom snapshot when supported, legacy fallback otherwise; server action validation.
- `BountyMenuScreenHandler`: server-driven `GENERIC_9X6` fallback. Slots are item-read-only, but virtual buttons are interactive.
- `BountyEditorNetworking`: OP/creative enforcement, payload validation, backup/write/reload.
- `InventoryProgressTracker`: also grants the manual on first join; experimental collect/craft polling.
- `FishingProgressTracker`, `TradeProgressTracker`, `BiomeExploreTracker`: stat/position polling.

# Configuration

Runtime path: `config/daily_bounty/tasks.json`; under Gradle run this is `run/config/daily_bounty/tasks.json`.

There is no bundled default JSON. `BountyConfig.createDefault()` writes schema v3 when the file is absent.

Schema v3 fields:

- root: `schemaVersion`, `mode`, `rewardProfile`, `selection`, `rewardProfiles`, `rewardPools`, `dailyPool`, `weeklyPool`, `settings`
- selection: `dailyCount`, `weeklyCount`, `dailySlots`, `weeklySlots`
- settings: `dailyRefreshHour`, `weeklyRefreshDay`, `weeklyRefreshHour`
- task: `id`, `title`, `description`, `type`, `category`, `target`, `amount`, `rewardPool`, optional `reputation`, optional direct `rewards`

Compatibility:

- v3: category slots and reward profiles.
- v2: task pools with kill/mine quota selector.
- no schemaVersion: legacy fixed `daily`/`weekly`.
- Existing files are not auto-migrated or rewritten during load.
- direct rewards override profile/root pools.
- profile pool overrides same-name root pool.
- Invalid runtime targets/reward items make pool tasks unselectable.
- `selectionSalt` and reroll nonce are NBT, not config fields.

Do not confuse the current dev `run/config` (schema v2, 5 daily/2 weekly, kill/mine only) with the built-in new-install schema v3 default (6/3, seven stable types).

# Persistent Data

File: 1.21.x uses overworld `data/daily_bounty.dat`; 26.2 uses `dimensions/minecraft/overworld/data/daily_bounty/daily_bounty.dat` and safely migrates a validated legacy file when the namespaced file is absent.

Global: selection salt, UUID-keyed players.

Per player: selected IDs/counts, daily/weekly progress/completed/claimed, cycle keys, reroll counts, welcome/manual flags, player name, reputation and completion statistics, category counts, up to 50 history entries, notify state and cooldown timestamps.

Lifecycle rules:

- reload reconciles config without rerolling compatible current selections.
- reroll clears only requested period and increments its persistent nonce.
- new cycle clears only that period and resets its nonce.
- restart preserves NBT; in-memory tracker baselines restart on join.
- reset restores the player's bounty profile to its pre-onboarding state, preserves identity bookkeeping, and immediately rebuilds current-cycle tasks with reroll nonce 0.

Daily/weekly are Minecraft overworld `timeOfDay` periods, not real dates. Time commands can move cycle keys in either direction.

# Commands

Player: `/bounty`, `gui`, `menu`, `board`, `list`, `daily`, `weekly`, `progress`, `info`, `submit`, `submitall`, `claim`, `claimall`, `stats`, `rank`, `top`, `history`, `notify`, `mode`.

Permission level 2: `reload`, `reroll daily|weekly|all`, `reset <player>`, `givebook`, `giveeditor [player]`, `debug`, plus other-player `stats/history`.

Most actions require a player source even if their literal is not separately permission-gated. Preserve Brigadier suggestions and command fallbacks.

# GUI

Custom player `BountyPanelScreen` pages: overview, daily, weekly, detail, claimable, todo, stats, history, notify, help. C2S actions are claim/claim_all/submit/notify/refresh; server revalidates.

Resolved for the 1.0.2 stability phase on canonical `mc/1.21.7`: custom history now uses one five-entry page-size constant for page count, offset and end. Command and legacy history remain unchanged at eight entries per page.

`/bounty gui`: custom snapshot if client can receive it, otherwise legacy.

`/bounty menu`: always legacy 9x6.

`/bounty board`: chat fallback.

The custom GUI is presentation only. Never move authoritative task/reward logic into a Screen.

# Bounty Manual and Editor

Manual `daily_bounty:bounty_manual`: maxCount 1, tools tab, recipe, first-join auto grant, right-click player GUI, `/bounty givebook`.

Editor `daily_bounty:bounty_editor`: maxCount 1, no recipe/tab/auto grant, OP 2 + creative required to get/hold/open/save. It currently reuses manual texture.

Editor only writes schema v3. It supports task CRUD/clear, seven stable types, ten categories, exact registry target selectors, fixed fishing/trade targets, root/current-profile reward pool CRUD, Mod items and XP. It has no profession selector. Direct task rewards are preserved read-only.

Known editor limitations after the 1.0.2 recoverable-save fix:

- validated same-directory temp, unique backup, atomic replace and rollback are implemented; a hard process/filesystem crash during the non-atomic fallback can still require manual recovery from the retained backup;
- missing pool can be saved with a warning and task may disappear after reload filtering;
- valid kill/mine tags receive a misleading target warning;
- editor warning logic accepts fishing `any`, while the config loader only accepts `#minecraft:fishes`;
- `schemaVersion >= 3` is treated editable, which is unsafe for unknown future schema fields.

# Networking

- S2C player snapshot: `daily_bounty:open_bounty_gui`
- C2S player action: `daily_bounty:bounty_gui_action`
- S2C editor snapshot: `daily_bounty:bounty_editor_data`
- C2S editor refresh: `daily_bounty:bounty_editor_refresh`
- C2S editor save: `daily_bounty:bounty_editor_save`

All reward claims and editor permissions must remain server-validated. Packet input is untrusted even when the normal Screen only sends known values.

# Version Strategy

One Minecraft minor version per branch and per exact JAR. There is no multi-version Gradle source set.

- Never copy mapping/API names blindly across Minecraft versions.
- `main` currently means 1.21.4, not latest.
- 1.21.7 is the previous released stable line; 1.21.5/1.21.6 are migration archives and 1.21.11 is a validated compatibility baseline, not a published release line.
- `mc/26.2` is the current 1.0.2 release-candidate line. It has passed build/verify, dedicated server, legacy SavedData migration, Cloud Client Smoke, maintainer client validation and two-player A/B isolation validation.
- local `mc/1.21.6` was not pushed and had no audit build evidence.
- Functional changes should be made deliberately on the chosen canonical branch, tested there, then ported with mapping-specific changes and separate builds.
- Do not broaden `fabric.mod.json` ranges to claim cross-minor compatibility.

# Development Rules

- Do not cross-copy Yarn mapping names between MC versions without checking that branch's mappings.
- Any task-system change must consider both daily and weekly selection/progress.
- Any selection change must consider v3 category slots, v2 quotas, legacy fixed mode, deterministic seed, nonce and candidate shortages.
- Modifying PersistentState/NBT requires old-world compatibility, missing fields and a migration/round-trip test.
- `/bounty reset` represents a full reset of the player's bounty profile; every new persistent player field must explicitly define RESET, PRESERVE, or RECOMPUTE semantics.
- `reload` is not `reroll`; it must retain compatible selection/progress in the same cycle.
- All claims, submissions, editor writes and permissions must be checked on the server.
- GUI must not be the sole business implementation; commands and legacy fallback stay usable.
- Editor save must validate the candidate before replacing the live configuration and preserve a recoverable previous configuration.
- Do not change config schema or interpret a future schema as current without a migration design.
- Do not remove v2/legacy or old NBT compatibility without an explicit migration plan.
- Task IDs are persistent primary keys; renaming resets effective progress.
- Direct rewards precede profile/root pools; do not accidentally change this resolution order.
- Built-in default lives in Java, while an existing server config is authoritative for that server.
- Preserve item overflow dropping and claim idempotency.
- Polling trackers run on the server thread; cache carefully and never introduce async access to Minecraft registries/player inventory without a safe design.
- Do not publish from a directory that lacks `.git`/CI provenance.

# Build

Windows:

```powershell
.\gradlew.bat build --stacktrace
.\gradlew.bat verifyModJar --stacktrace
```

Release/CI validation:

```powershell
.\gradlew.bat clean build --stacktrace
.\gradlew.bat verifyModJar --stacktrace
```

Expected ordinary JAR on the current release-preparation branch: `build/libs/daily-bounty-1.0.2-fabric-mc26.2.jar`. Do not publish `*-sources.jar`, `*-dev.jar` or GameTest artifacts.

Canonical Git `build.gradle` verifies exactly one ordinary release JAR. The no-Git 1.21.4 export had a weaker local copy; use the canonical branch for releases.

# Validation

Minimum after ordinary code changes:

1. `git status --short --branch`; confirm correct MC branch and preserve unrelated changes.
2. Build + `verifyModJar` on every affected MC branch.
3. Confirm JAR `fabric.mod.json` version/range and main class.
4. Run relevant `MANUAL_TEST.md` scenarios and record actual version/tester/date, not only a summary claim.
5. For selection/config: v3 + v2 + legacy, daily + weekly, reload + reroll + restart + new cycle.
6. For persistence: old NBT missing new fields, claim/restart, reset lifecycle.
7. For GUI: commands, custom Screen and legacy fallback; small window/GUI scales; stale snapshot after reload/reroll/reset.
8. For editor: unauthorized packet, schema read-only, valid/invalid save, backup/recovery, Mod registry targets.
9. For release: dedicated server with matching clients if multiplayer stability is claimed.

There are currently no automated test sources (`test NO-SOURCE`). Add regression tests for pure selector/config/history calculations where possible.

# Known Risks

- Custom GUI history pagination skip/empty-tail bug was fixed in 1.0.2 and is present on the 26.2 release-candidate line.
- Editor save reliability was fixed for the 1.0.2 stability phase on canonical `mc/1.21.7`: validated same-directory temp, unique backup, atomic move with recoverable fallback, and rollback/reload on failure. A hard process/filesystem crash during the non-atomic fallback still requires manual recovery from the retained backup.
- Comprehensive reset semantics were fixed in 1.0.2 and are present on the 26.2 release-candidate line.
- A Git-less 1.21.4 export still exists beside the canonical clone; never publish from it. The current 26.2 release work uses the canonical Git repository.
- Documentation/release matrix drifts across GitHub, CurseForge and MC 百科.
- Maintainer client validation and two-player A/B isolation validation are complete for 26.2; large-server (20+/50+) performance remains untested and is not a release claim.
- Experimental collect/craft behavior is exploitable/ambiguous and should not be promoted as stable.
- Polling trackers may scale poorly with many players/large registries.
- `fabric.mod.json` author is `chiwa050206`; contact remains empty and Java package/Maven group still use `com.example`.
