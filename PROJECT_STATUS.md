# Daily Bounty Project Status

> 调查日期：2026-08-28；1.0.2 发布准备更新：2026-08-29；26.2 正式发布准备更新：2026-09-02（Asia/Hong_Kong）
> 调查原则：当前工作区源码优先，其次为相邻 Git 克隆、构建配置、测试记录和外部发布页。  
> 本文包含历史状态与后续增量证据。以下“当前状态”优先于后文保留的 2026-08-28 至 2026-09-01 历史快照。

## 0. Current Status — 2026-09-02

- Current active release target: Minecraft 26.2 / Daily Bounty 1.0.2 / branch `mc/26.2`.
- 26.2 已完成 Java 25、non-obfuscated/non-remap 构建迁移、Fabric 26.2 API 迁移、GUI render/input 迁移及 namespaced SavedData 存储迁移。
- 已完成本地 compile/build/`verifyModJar`、全新 dedicated server、旧世界 persistence migration/restart、GitHub Actions Cloud Client Smoke（run `33489619738`）、维护者人工客户端验收，以及双玩家 A/B 任务/进度/领取隔离与远程 dedicated server 连接验收。
- 当前准确发布状态：**ACTIVE / RELEASED**。正式 tag `v1.0.2-mc26.2` 指向 release commit `45f014b61c811fcbe425571688653803ffd224d1`；GitHub Release 已发布并完成下载回验。大型服务器 20+/50+ 性能测试为 `NOT RUN`，不属于本次稳定性声明。
- 1.21.11 是已验证兼容性基线；1.21.7 是上一代已发布稳定线；1.21.1 为 LTS；1.21.4 为 archived maintenance；1.21.5/1.21.6 为 migration archive。
- 正式 ordinary JAR 为 `daily-bounty-1.0.2-fabric-mc26.2.jar`，422,186 bytes，SHA-256 `64A3CE5FC8EBD280D846024E0AD09CA7EFAF7BC98C4611489B59C955D6EAC802`。本地 final、归档、CI artifact 与 GitHub Release 下载件四方 hash/size 相同，下载件 `fc /b` 无差异。
- CurseForge 与 MC 百科仍为 `PENDING`，不在本轮 GitHub 发布范围内。

## 1. Project Overview

Daily Bounty / 每日悬赏（Mod ID `daily_bounty`）是一个 Fabric 客户端 + 服务端 Mod。它提供玩家独立的每日/每周任务、进度、手动领取、物品/XP 奖励、声望等级、统计、历史、提醒、自定义玩家 GUI、箱子式 fallback、聊天栏命令，以及管理员专用的游戏内配置编辑器。

当前代码不是原型壳：配置加载、抽取、事件推进、完成、领取、奖励、历史和世界保存均存在完整服务端调用链。1.0.2 已在 Minecraft 1.21.7 发布；26.2 又补齐平台迁移、旧世界迁移、Cloud Client Smoke、维护者客户端和双玩家 A/B 验收。仍缺的是大型服务器性能基准，而不是基础多人隔离证据。

2026-08-31 已在 canonical Git 仓库从 `707452a` 创建 `mc/26.2`，完成 Java 25/non-remap 构建迁移、平台 API 迁移、全新专服和 1.21.11 世界副本的 SavedData 迁移/重启验证；随后已推送并完成 Cloud Client Smoke、维护者人工客户端及双玩家 A/B 验收。

## 2. Current Version

- 当前分支版本：`1.0.2`（`gradle.properties`），目标 Minecraft 26.2；当前为 Active / Released。
- 正式发布使用 canonical Git 克隆 `E:\minecraft mod\daily-bounty` 的 `mc/26.2`，没有从无 Git 的 1.21.4 导出副本构建发布物。
- 该导出副本仍仅作为历史考古样本：缺少 canonical CI 文件，且 `verifyModJar` 弱于 canonical branch。
- `main` 与 `mc/1.21.4` 同指 `e8160ef`；因此 `main` 仍代表 Minecraft 1.21.4，而不是最新迁移分支。
- 最高完成构建、专服、旧世界迁移、维护者客户端与双玩家验收的版本：Minecraft 26.2。
- GitHub 当前已发布 Minecraft 26.2；Minecraft 1.21.7 为上一代稳定线；CurseForge 主文件仍为 Minecraft 1.21.4。
- MC 百科主页面仍只列 Minecraft 1.21.1。

## 3. Supported Minecraft Versions

1.21.x 分支使用 Java 21；26.2 使用 Java 25、非 remap Loom 构建。Fabric Loader 为 `0.19.3`、Fabric Loom 为 `1.17.13`、Gradle Wrapper 为 `9.5.1`。

| MC Version | Branch | Fabric API | Yarn | Build Status | Release Status |
| --- | --- | --- | --- | --- | --- |
| 26.2 | `mc/26.2` | `0.158.0+26.2` | 无（非混淆） | build/verify、专服、旧世界 migration、Cloud Smoke、维护者客户端、双玩家 A/B、final CI 与下载回验均通过 | Active / Released；tag `v1.0.2-mc26.2` |
| 1.21.1 | `mc/1.21.1` (`6811c3e`) | `0.116.13+1.21.1` | `1.21.1+build.3` | GitHub Actions success；本地发布 JAR 元数据/主类已核验；本轮未重跑编译 | GitHub Release 1.0.1；CurseForge 仍展示 1.0.0 文件 |
| 1.21.4 | `main`, `mc/1.21.4` (`e8160ef`) | `0.119.4+1.21.4` | `1.21.4+build.8` | 本轮 `build` success、`verifyModJar` success；GitHub Actions success | 正式 GitHub Release 与 CurseForge 主文件 |
| 1.21.5 | `mc/1.21.5` (`e2c1362`) | `0.128.2+1.21.5` | `1.21.5+build.1` | GitHub Actions success；本地存在可读 1.0.1 JAR | 迁移分支/本地产物，未进入 v1.0.1 Release |
| 1.21.6 | 本地 `mc/1.21.6` (`8639b73`) | `0.128.2+1.21.6` | `1.21.6+build.1` | 本轮未构建；无保留 JAR/远端 CI 证据 | 仅本地分支，未推送、未发布 |
| 1.21.7 | `mc/1.21.7` | `0.129.0+1.21.7` | `1.21.7+build.8` | 1.0.2 final clean build/verify/smoke 均通过 | 上一代已发布稳定线；tag `v1.0.2-mc1.21.7` |

每个 `fabric.mod.json` 都把 Minecraft 依赖限制在对应的单一小版本，例如 1.21.7 为 `>=1.21.7 <1.21.8`；不同版本 JAR 不可混用。

## 4. Architecture

### 主要包结构

```text
com.example.dailybounty
├─ DailyBountyMod                 common 初始化
├─ client
│  ├─ DailyBountyClient           客户端网络接收与 Screen 打开
│  └─ gui                         自定义玩家面板、管理员编辑器
├─ command                        Brigadier 命令树
├─ config                         schema、任务、奖励池、加载/校验/默认值
├─ data                           PersistentState、玩家数据、进度、历史
├─ editor                         编辑器只读快照及注册表选择项
├─ event                          击杀/方块事件和统计/位置轮询 tracker
├─ gui                            服务端 GUI 快照与 9x6 fallback handler
├─ item                           手册、编辑器和物品注册
├─ network                        玩家 GUI / 编辑器 C2S、S2C payload
├─ reputation                     声望、分类统计、等级
├─ reward                         奖励校验与发放
├─ task                           类型、分类、选择器、业务服务
└─ util                           背包事务式扣除、文本工具
```

### 完整数据流

1. `DailyBountyMod.onInitialize` 注册物品、网络、命令、事件/tracker，并调用 `BountyConfig.load()`。
2. `BountyConfig` 从 Fabric config 目录的 `daily_bounty/tasks.json` 读取；文件不存在时用 Java 内建默认值生成 schema v3；已有文件不会自动迁移。
3. 玩家登录、打开界面、执行命令或发生进度事件时，`BountyStateManager.getOrCreatePlayer` 从主世界 `PersistentState` 取得玩家数据并执行 `refreshAndReconcile`。
4. 新周期或首次初始化时，`TaskSelector` 使用世界 `selectionSalt`、玩家 UUID、周期 key、mode、周期名和 reroll nonce 生成确定性 seed，再按 v2 类型配额或 v3 分类槽位选任务。
5. `BountyEventHandler`、`FishingProgressTracker`、`TradeProgressTracker`、`BiomeExploreTracker`、`InventoryProgressTracker` 把玩家行为送入 `TaskService`。
6. `TaskService.advance` 只遍历该玩家当前已选任务，匹配 type/target，并更新 `TaskProgress`；达到 amount 后标为 completed，仍不自动发奖。
7. 玩家通过命令、GUI 或 fallback 请求 claim/submit；服务端重新查当前任务和进度，不信任客户端展示状态。
8. `RewardService` 先验证奖励，再给予 item/XP；随后 `TaskProgress` 标 claimed，`ReputationService` 计算声望，玩家统计与 `ClaimHistoryEntry` 更新。
9. 领取与物品上交调用 `saveNow` 立即保存；普通行为至少 `markDirty`。1.21.x 写入 `world/data/daily_bounty.dat`；26.2 写入 overworld 维度的 namespaced SavedData 目录，并兼容迁移旧文件。

## 5. Implemented Features

### ✅ 已完成并从源码确认

- server/client initializer、物品/命令/事件/网络注册。
- schema v3、v2、legacy fixed 配置读取与校验。
- 玩家独立的 daily/weekly 确定性抽取、reroll、周期刷新与持久化。
- 击杀、挖掘、成熟作物、主动上交、钓鱼统计、群系位置、交易统计的真实进度入口。
- item、XP 发放；背包满时 `offerOrDrop` 掉在玩家位置。
- claim/claimall 防重复、声望、等级、分类统计、排行榜、50 条领取历史。
- 自定义玩家 Screen、9x6 fallback、聊天栏命令 fallback。
- 悬赏手册的注册、配方、自动首发和右键打开。
- schema v3 管理员编辑器和服务端权限复核。
- 主世界 `PersistentState` 保存与旧 NBT 缺字段默认值。

### 🟡 已实现但未充分测试

- 双玩家 A/B 数据、任务、进度、领取及目标管理员 reset/reroll 已验收；20+/50+ 玩家规模下 polling tracker 和大注册表 Editor selector 的性能尚未基准。
- 其它 Mod/数据包注册项组合仍依赖具体整合包环境；原版 1.21.7 selector 与客户端矩阵已人工通过。
- 1.21.5、1.21.6 不属于本轮 RC 验收范围。

### ⚠️ 部分实现 / 存在风险

- 自定义 GUI 历史分页步长错误、Editor 可恢复保存和完整 `/bounty reset` 语义均已随 1.0.2 的 1.21.7 版本发布，并存在于 26.2 release candidate。
- `collect_item`、`craft_item` 有真实入口但明确为 experimental，存在轮询/可利用语义限制。
- 当前开发运行目录仍是 schema v2，只包含 kill/mine，不能代表新安装的 v3 默认体验。

### ❌ 未实现

- 随机奖励抽取、bonus/streak 奖励、声望消费或声望型 `RewardDefinition`。
- villager profession / 交易物品 / 村民类型选择器与过滤。
- biome tag、多群系集合、结构/距离/维度探索目标。
- `submit_item` 的 item tag 或组件/NBT 区分。
- 自动化单元测试、集成测试或 GameTest 源码。

## 6. Task Types

| Type | Status | Entry / implementation | Target and progress | Limits |
| --- | --- | --- | --- | --- |
| `kill_entity` | ✅ 实现；核心人工记录通过 | `ServerLivingEntityEvents.AFTER_DEATH` → `TaskService.onEntityKilled` | 精确 entity ID、entity tag、虚拟 `#minecraft:hostile`；每次 +1 | attacker 必须解析为玩家；默认不追踪宠物等间接归属 |
| `mine_block` | ✅ 实现；核心人工记录通过 | `PlayerBlockBreakEvents.AFTER` → `onBlockMined` | 精确 block ID 或 block tag；每次成功破坏 +1 | 不区分工具/掉落/游戏模式 |
| `harvest_crop` | ✅ 维护者 1.21.7 RC 人工通过 | 同一 block break 事件 → `onCropHarvested` | 8 个精确原版目标；成熟四类作物、瓜果、非根部甘蔗/竹子；每块 +1 | 不支持 tag/Mod 作物；不记录是否玩家刚种下 |
| `submit_item` | ✅ 维护者 1.21.7 RC 人工通过 | 命令/GUI → `TaskService.submit/submitAll` | 精确 item ID；按背包实际扣除量增加，可部分提交 | 不支持 tag；同 ID 不区分组件/NBT；不监听拾取 |
| `fishing` | ✅ 维护者 1.21.7 RC 人工通过 | 每 20 tick 采样 `Stats.FISH_CAUGHT` | 仅 `#minecraft:fishes`；统计增量 | 不区分鱼种，不统计宝藏/垃圾；登录/reload/reset/reroll 建 baseline |
| `explore_biome` | ✅ 维护者 1.21.7 RC 人工通过 | 每 100 tick 采样玩家当前 biome | 精确动态 biome ID；匹配时 +1 | 无 tag/集合/结构/距离；amount > 1 会因继续停留重复累加 |
| `villager_trade` | ✅ 维护者 1.21.7 RC 人工通过 | 每 20 tick 采样 `Stats.TRADED_WITH_VILLAGER` | 仅 `target: "any"`；按统计增量 | 无 profession、物品、价格、等级过滤；baseline 不补历史 |
| `collect_item` | ⚠️ Experimental | 每秒比较背包各 item 总数 | 精确 item ID 或 item tag；正增量推进 | 丢弃后捡回可再次计数；不在默认配置 |
| `craft_item` | ⚠️ Experimental | 每秒采样 `Stats.CRAFTED` | 精确 item ID 或 item tag | 依赖原版统计；不在默认配置、无端到端验收 |

源码没有 `TODO/FIXME/HACK/XXX` 标记，也没有空 catch；“稳定”标签来自实现意图/文档，不能替代未完成的人工测试。

## 7. Daily / Weekly Selection System

### 内建 schema v3 默认

- 45 个 daily 候选，抽 6 个：combat、mining、farming、fishing、exploration 各 1，加 flex 1。
- 21 个 weekly 候选，抽 3 个：long_term 1，加 flex 2。
- daily 类型构成：kill 11、harvest 8、submit 6、fishing 3、explore 4、mine 13。
- weekly 类型构成：kill 8（其中 challenge 2）、mine 6、harvest 2、fishing 1、explore 2、trade 2。
- 分类候选不足时从所有未选、运行时有效候选 flex 补位；总候选仍不足时少显示并记录 warning。

### 当前 `run/config` 的实际开发世界

- `schemaVersion: 2`，`dailyCount: 5`、`weeklyCount: 2`。
- dailyPool 22（kill 11、mine 11），weeklyPool 12（kill 6、mine 6）。
- daily 尽量至少 2 kill + 2 mine；weekly 至少 1 kill + 1 mine；剩余为 flex。
- 10 个根 rewardPool；没有 v3 category slots/rewardProfiles。
- 该文件是开发运行数据，不打入 JAR；新安装无配置时仍生成源码内建 v3。

### 选择性质

- taskId 在配置清洗时跨 daily/weekly 去重，选择阶段也用 Set 防重复。
- 随机是确定性的：seed 混合 `selectionSalt + player UUID + periodKey + mode + periodName + rerollCount`。
- `selectionSalt` 不在 `tasks.json` schema；它是世界级 NBT 字段。
- reroll nonce 是每玩家、每周期的 NBT 字段；显式 reroll 自增并保存。
- reload 保留仍有效的 selected ID 与进度；移除失效任务后按该周期已持久化的 selection count 补位。修改 count 通常到新周期生效。
- 退出重进、同一世界时间的重启和 reload 不重抽。
- 新周期只清对应周期的 selection/progress/completed/claimed 和 nonce；另一周期、声望、统计、历史不清。
- 新周期/reroll 若结果集合完全相同，会尝试用相同 category（v3）或 type（v2）的未选候选替换至少一项；没有兼容替代时可能仍相同。
- daily/weekly key 使用主世界 `timeOfDay`：默认每 24,000 tick 和每 7 个世界日刷新，不使用现实日期/时区。
- 管理员把 world time 向前或向后大幅修改都会改变 key 并触发周期清理；代码没有单调时间保护。

## 8. Reward System

- `RewardDefinition` 只支持 `item` 和 `xp`。
- “reputation”不是 reward JSON 类型；它在成功 claim 后由 `ReputationService` 计算。任务可用非负 `reputation` 字段覆盖默认值。
- 默认声望：daily +10、普通 weekly +35、long_term weekly +45、challenge weekly +75。
- 奖励解析优先级：任务 direct `rewards` → 当前 v3 `rewardProfiles[active].rewardPools[name]` → 根 `rewardPools[name]`。
- 内建根池 14 个；内建 profile 为 `vanilla_balanced`、`vanilla_plus`、`modpack_support`，每个 profile 有各自的 14 个固定 bundle。不存在随机池抽选。
- 无效/不存在的目标或奖励物品会使 pool 模式任务退出可选候选。
- claim 时先检查任务为当前任务、completed、未 claimed、奖励可发；发放后才标 claimed、累计声望/统计并写历史。
- 物品按最大堆叠拆分，`offerOrDrop` 确保背包满时掉落；XP 用 `addExperience`。
- claimall 在服务端先复制可领取 ID，再逐项走同一 `claimInternal`；只统计成功项，最后一次性保存并汇总 item/XP/声望。
- 重复 packet/命令会在服务端因 claimed 被拒绝。没有发现仅依赖客户端状态的重复领取路径。
- 低概率异常风险：发奖过程不是事务；如果 `grant` 在部分发放后抛出运行时异常，claimed 尚未设置，理论上可重试获得部分重复奖励。内建 item/XP 路径通常不抛异常。

## 9. Reputation / Rank / Statistics

- 声望只在成功领取后增加，不能消费，不参与抽取和奖励 profile。
- 等级阈值：0 新手、100 铁牌、300 银牌、700 金牌、1500 钻石牌、3000 传奇。
- 持久化累计：daily、weekly、总完成、challenge 完成、11 个分类计数。
- `rank` 是由声望实时推导，不单独保存。
- `top` 只排序本世界已保存玩家，显示 `lastKnownPlayerName`，不查询离线 profile。
- 分类来自显式 category；v2/legacy 缺失时按 type 推断。

## 10. Persistent Player Data

保存位置：1.21.x 为主世界 `world/data/daily_bounty.dat`；26.2 为 `world/dimensions/minecraft/overworld/data/daily_bounty/daily_bounty.dat`。26.2 首次加载会验证并保留旧文件，再安全复制到新位置。

世界级数据：

- `SelectionSalt`
- `Players`（UUID → player data）

玩家级数据：

- daily/weekly selected task IDs 和持久化 selection count
- daily/weekly `TaskProgress`：progress、completed、claimed、last notified milestone
- daily/weekly cycle key
- daily/weekly reroll count
- reputation、daily/weekly/total/challenge 统计、分类统计
- 最近 50 条 claim history（时间、任务、周期、类型、分类、声望、奖励摘要、profile、claim mode、cycle key）
- notify 开关、上次通知周期、可领取提醒时间
- `welcomeShown`、`bountyManualGranted`、最近玩家名

生命周期：

- restart：以上 NBT 保留；钓鱼/交易/实验 tracker 的内存 baseline 在登录后重建。
- reload：不清声望/历史/nonce；保留兼容选择与进度，清除配置中已消失/失效任务；重建 fishing/trade baseline。
- reroll：只清指定周期选择和进度并增加对应 nonce；另一周期与长期统计不动。
- new daily/weekly cycle：只清对应周期，nonce 归零。
- reset：恢复到首次使用前的玩家悬赏档案；先清空全部任务/成长/onboarding/通知状态及 daily/weekly nonce，再以 nonce 0、当前世界周期和当前 config 立即重建任务选择与零进度。UUID 和最近玩家名作为身份 bookkeeping 保留。

Reset 字段规则（2026-08-29，canonical `mc/1.21.7`）：

| Persistent field | Semantics | Reset 后状态 |
| --- | --- | --- |
| `PlayerId`、`LastKnownPlayerName` | PRESERVE | UUID 与现有最近玩家名不变 |
| daily/weekly cycle key | RECOMPUTE | 按当前主世界 `timeOfDay` 与 config refresh settings 计算 |
| selected count、selected task IDs | RECOMPUTE | pool 模式使用当前 config count，以 nonce 0 确定性抽取；legacy count 为 0、任务来自固定列表 |
| daily/weekly progress map | RESET + RECOMPUTE | 旧 `TaskId/Progress/Completed/Claimed/LastNotifiedMilestone` 全部删除，为重建后的当前任务生成零进度 |
| daily/weekly reroll count | RESET | `0`；不修改世界 `SelectionSalt`，因此同 UUID/周期可能重新得到原默认选择 |
| reputation、daily/weekly/total/challenge completion totals | RESET | `0` |
| 11 个 category completion counts | RESET | 全部 `0`/空 map |
| claim history 及其 display snapshot 字段 | RESET | 空列表 |
| `BountyNotifyEnabled` | RESET | 产品默认 `true` |
| notified daily/weekly cycle keys | RESET → lifecycle RECOMPUTE | 先为空；notification JOIN/periodic lifecycle 同步到当前周期，不制造伪刷新 |
| claimable reminder timestamp | RESET | `0`，旧 cooldown 不再影响新档案 |
| `WelcomeShown` | RESET | `false`；当前 tick 不强弹，下一次 JOIN 按原 onboarding 流程显示一次 |
| `BountyManualGranted` | RESET | `false`；下一次 JOIN 有手册则只重新标记，无手册才 `offerOrDrop` |

旧世界兼容通过“缺字段默认 0/false/空值”、缺 `SelectionSalt` 时生成新 salt、逐玩家 catch 并跳过坏记录实现；没有显式数据版本号或 DataFixer。

## 11. GUI

### 玩家自定义 Screen

`/bounty gui` 与手册调用 `BountyGuiService.open`：客户端声明能接收 payload 时发送服务端快照，否则打开 legacy menu。

真实页面：总览、每日、每周、详情、可领取、未完成、统计、历史、提醒、帮助。daily/weekly/claimable/todo 支持鼠标滚动和 scrollbar；任务卡显示中文目标、状态、进度、声望和奖励摘要。claim、claimall、submit、notify 和 refresh 都发 C2S 请求，业务逻辑仍在服务端。

已修复（2026-08-29，canonical `mc/1.21.7`）：自定义历史页现在用同一个 5 条页容量常量计算页数、offset 和 end，不再跳记录或产生空尾页。命令历史（8 条/页）和 legacy 历史（8 条/页）不存在此错误，本轮未修改。

1.21.7 RC 人工验收：项目维护者确认全部需要客户端的功能无问题；Codex 另在匹配客户端连接 dedicated server 时实际打开全部十个页面，在约 685×415 小窗口检查滚动/空状态/详情/刷新/notify，右键 Manual 打开 GUI，并回归 legacy menu 与 board。history 0/1/5/6/10+、GUI scale、长标题和完整交互矩阵以维护者人工结论为证。

### 9x6 fallback

- `/bounty menu` 直接打开 `GENERIC_9X6` 服务端 Container。
- `/bounty gui` 只在客户端不支持自定义 payload 时自动 fallback。
- 54 个展示槽不能插入、shift-click、拖动物品；因此“物品槽只读”。
- 菜单本身不是纯只读：服务端虚拟按钮可打开页面、claim、claimall、submit 和切 notify。

### 聊天栏

`/bounty board` 是无 GUI 依赖的聊天快照与可点击命令按钮；`daily/weekly/progress/info/claim/...` 保留为最终 fallback。

## 12. Bounty Manual

- ID：`daily_bounty:bounty_manual`；注册成功，最大堆叠 1。
- 1.21.4 当前分支加入 `ItemGroups.TOOLS`；1.21.1 分支也保留此注册。
- 右键服务端调用 `BountyGuiService.open`，物品不消耗。
- 首次玩家 JOIN 时，如果 `bountyManualGranted` 为 false：背包没有则 `offerOrDrop` 一本，然后标记已发；已有则只标记，避免自动重复。
- `reset` 把 granted 和 welcome 标记清 false，但不会在当前 tick 立即补发/弹 welcome；下一次 JOIN 会检查。若原手册仍在，只重新标记而不会重复给；不存在时恢复首次 `offerOrDrop`。
- `/bounty givebook` 要求 permission level 2，只给执行命令的玩家；它不受首次发放标记限制。
- 有工作台配方：纸 3、皮革 2、铁锭 2、绿宝石 1。
- item definition、model、texture、双语 lang 均存在。

## 13. Bounty Editor

- ID：`daily_bounty:bounty_editor`；最大堆叠 1。
- 不加入 creative tab、无 recipe、不自动发放；model 当前复用 `bounty_manual` texture，不构成 missing texture。
- `/bounty giveeditor [player]` 要求 permission level 2；玩家执行者和目标都必须 creative。控制台可给 creative 目标。
- 非 creative 或非 OP 2 持有时，服务端 `inventoryTick` 自动删除；右键和每个 refresh/save C2S 入口也重新校验 creative + OP 2。
- 只有 schema v3 可编辑；v2/legacy 以只读 snapshot 打开。
- 支持 daily/weekly 查看、滚动、新建、修改、删除确认、清空任务池确认。
- 稳定 type selector：七种稳定类型；category selector：10 类。
- target selector：entity registry、block registry、item registry、dynamic biome registry、8 个稳定 crop（也能查看全部方块并警告）、固定 fishes、固定 trade any。
- 不存在 villager/profession selector；交易目前只有 `any`。
- item/实体/方块注册表可包含其它 Mod 内容；奖励 item 由服务端再次查 `Registries.ITEM`。
- 支持 root rewardPools 和当前 active profile pools 的新建/修改/删除、批量清理、item/XP 奖励编辑；其它 profile 原样保留。
- task direct rewards 只读保留，不能在任务编辑页直接修改。
- 保存先把 candidate 序列化到内存，再写入与 `tasks.json` 同目录的唯一 temp；服务端复读并复用 `BountyConfig` 的 parse/normalize/validation，确认 schema、任务 ID 和 root/active-profile 奖励池没有被过滤，同时绑定运行时注册表复核任务。
- candidate 通过后创建 `backups/tasks_yyyyMMdd_HHmmss_SSS_<unique>.json`。优先以 `ATOMIC_MOVE + REPLACE_EXISTING` 安装；文件系统不支持时明确记录 warning，并使用保留旧备份的非原子 move fallback。
- 安装后使用不回退内建默认的 strict reload，再 reconcile 所有玩家、同步通知周期并重建 fishing/trade baseline。replace 或后续 reload/reconcile 失败会从备份恢复正式文件，并再次 strict reload 旧配置；rollback 本身失败会记录 ERROR、向管理员显示备份绝对路径并要求人工恢复。
- 小窗口尺寸、多个独立滚动区、输入框布局都有代码，但发布清单中的 GUI scale/小窗口验收未勾选。

1.21.7 RC 人工验收：维护者确认 Editor 权限、daily/weekly CRUD/clear、七种 target selector、root/active-profile reward pools、item/XP、invalid candidate、快速连续唯一备份、保存后 restart 和普通玩家回归均无问题；既有六组故障注入 harness 继续作为事务失败路径证据。

编辑器风险：

- 正常原子移动路径仍无法在进程/系统硬崩溃后自动执行 rollback；重启会读取已完成移动的 validated candidate，备份保留供人工恢复。
- 不支持 `ATOMIC_MOVE` 的文件系统存在 fallback move 开始到完成之间的 crash window；该窗口内 live 文件可能处于不确定状态，但唯一备份已经完成且不会被覆盖。
- 不存在 rewardPool 仍会先出现在 Editor warning 中，但 strict candidate 复读会发现任务被 loader 拒绝，并在替换 live 文件前终止保存。
- editor 的 target warning 对 `kill_entity`/`mine_block` tag 会误报“不存在或不稳定”，而 loader/runtime 实际支持有效 tag。
- editor 的 server-side warning 把 fishing `any` 当作可接受，但 `BountyConfig` 只接受 `#minecraft:fishes`；strict candidate 复读会在替换 live 文件前拒绝该保存，warning 文案仍存在漂移。
- schemaVersion 使用 `>= 3` 判断可编辑；未来 schema v4 若含未知字段，当前 editor 可能在保存时丢失未知结构。

## 14. Commands

`PLAYER` 表示仅要求命令来源能解析为玩家；`ADMIN` 表示 permission level 2。控制台可执行不需要 `withPlayer` 的管理查询，但多数玩家操作会友好拒绝控制台。

```text
/bounty                                      PLAYER: help
├─ gui                                      PLAYER
├─ menu                                     PLAYER
├─ board                                    PLAYER
├─ list                                     PLAYER
├─ daily                                    PLAYER
├─ weekly                                   PLAYER
├─ progress                                 PLAYER
├─ info <taskId>                            PLAYER
├─ submit <taskId> [amount>=1]              PLAYER
├─ submitall                                PLAYER
├─ claim <taskId>                           PLAYER
├─ claimall                                 PLAYER
├─ stats                                    PLAYER
│  └─ <player>                              ADMIN + PLAYER viewer
├─ rank                                     PLAYER
├─ top                                      PLAYER
├─ history                                  PLAYER
│  ├─ <page>=1                              PLAYER
│  └─ <player> [page>=1]                    ADMIN + PLAYER viewer
├─ notify                                   PLAYER
│  ├─ on                                    PLAYER
│  ├─ off                                   PLAYER
│  └─ status                                PLAYER
├─ mode                                     PLAYER/CONSOLE
├─ reload                                   ADMIN
├─ givebook                                 ADMIN + PLAYER
├─ giveeditor [player]                      ADMIN（目标需 creative）
├─ reroll                                   ADMIN + PLAYER
│  ├─ daily
│  ├─ weekly
│  └─ all
├─ reset <player>                           ADMIN
└─ debug                                    ADMIN
```

没有 `mode set`；`mode` 只显示状态。

## 15. Configuration Schema

运行配置路径由 Fabric Loader 决定：`config/daily_bounty/tasks.json`；开发 run 目录对应 `run/config/daily_bounty/tasks.json`。仓库没有默认 JSON resource，默认配置由 `BountyConfig.createDefault()` 生成。

### Schema v3

- `schemaVersion: 3`
- `mode`
- `rewardProfile`
- `selection.dailyCount`, `weeklyCount`, `dailySlots`, `weeklySlots`
- `rewardProfiles`
- root `rewardPools`
- `dailyPool`, `weeklyPool`
- `settings.dailyRefreshHour`, `weeklyRefreshDay`, `weeklyRefreshHour`
- task：id/title/description/type/category/target/amount/rewardPool/reputation/rewards

### Compatibility

- v3：分类槽位 + profile，完整支持。
- v2：task pools + count，使用 kill/mine 类型配额；不自动迁移。
- legacy：无 schemaVersion 时读取固定 `daily` / `weekly`；direct rewards/root pools 可用。
- 同时出现 pool 和 legacy 数组时 pool 优先并 warning。
- direct rewards 优先于 rewardPool。
- v2/legacy 缺 category 在内存推断，不写回。
- `selectionSalt` 与 reroll nonce 不属于 JSON schema，存于世界 NBT。
- 加载已有配置不会自动重写；JSON 根损坏/严重异常时仅内存回退内建 v3，保留原文件。

## 16. Networking

### 玩家 GUI

- S2C `daily_bounty:open_bounty_gui`：完整显示 snapshot。
- C2S `daily_bounty:bounty_gui_action`：`claim`、`claim_all`、`submit`、`notify_on/off`、`refresh/open`。
- 服务端收到后调用 `TaskService`，再发送新 snapshot。
- action/taskId 有长度上限；未知 action 记录 warning。

### 编辑器

- S2C `daily_bounty:bounty_editor_data`。
- C2S `daily_bounty:bounty_editor_refresh`。
- C2S `daily_bounty:bounty_editor_save`。
- save payload 最多 512 tasks、256 pools、每池 32 rewards、字符串 4096。

### Authority / abuse review

- 客户端不决定完成/claimed/奖励/权限。
- claim、submit、notify 都在服务端按当前玩家和当前任务重新验证。
- editor open/refresh/save 都在服务端验证 creative + OP 2，save 还校验 schema、ID、type、category、数量和奖励池内容。
- 未发现可通过伪造普通 GUI packet 绕过 claimed 的明显路径。
- 可伪造/高频发送合法请求造成日志和重复 snapshot；没有显式 rate limit，但业务状态仍受验证。

## 17. Minecraft Version Branches

本地完整 Git 克隆状态（2026-09-02 发布审计）：

- 当前：`mc/26.2`，发布准备开始时 clean，跟踪 `origin/mc/26.2`。
- 本地：`main`, `mc/1.21.1`, `mc/1.21.4`, `mc/1.21.5`, `mc/1.21.6`, `mc/1.21.7`, `mc/1.21.11`, `mc/26.2` 及 client-smoke 辅助分支。
- 远端跟踪至少包含 `main`, `mc/1.21.1`, `mc/1.21.4`, `mc/1.21.5`, `mc/1.21.7`, `mc/26.2` 及 client-smoke 辅助分支；正式发布前仍须重新 fetch 核验。
- 本地未推送：`mc/1.21.6`。
- 远端但本地没有：无。
- tags：`v1.0.2-mc26.2`、`v1.0.2-mc1.21.7`、`v1.0.1`（1.21.4/main）和 `v1.0.1-mc1.21.1`；26.2 tag 指向 `45f014b`。
- `mc/1.21.7` 比 main 线性领先 3 个迁移提交；`mc/1.21.6` 是其祖先。

重要提交：

- `3ecd508`：导入已测试的 1.21.4 完整项目。
- `8d59f52`：增加 GitHub Actions 与更严格 `verifyModJar`。
- `6811c3e`：1.21.1 API/mapping 兼容导入。
- `e2c1362`：1.21.5 NBT/item API 兼容。
- `8639b73`：1.21.6 GUI render/biome API 兼容；仅本地。
- `acdb43e`：1.21.7 依赖和 metadata 迁移。

没有多版本 Gradle matrix；策略是“一条 Minecraft 分支对应一套依赖和一个精确版本 JAR”。

## 18. Build / Test Status

### 2026-08-29 Daily Bounty 1.0.2 发布准备

- canonical `mc/1.21.7` 在发布准备开始时工作树干净，领先 `origin/mc/1.21.7` 6 commits；版本只在 `gradle.properties` 由 1.0.1 更新为 1.0.2，`fabric.mod.json` 和 JAR 名通过 Gradle expansion 使用同一来源。
- `gradlew.bat clean build --stacktrace`：`BUILD SUCCESSFUL`；`compileTestJava/test NO-SOURCE`，仅两个既有 `appendTooltip` deprecation warnings。
- `gradlew.bat verifyModJar --stacktrace`：`BUILD SUCCESSFUL`，`build/libs` 中恰好一个 ordinary JAR；sources JAR 未作为发布物。
- 最终普通 JAR：`build/libs/daily-bounty-1.0.2-fabric-mc1.21.7.jar`，419,818 bytes，SHA-256 `97D147B28616EE9A71650D781609A9F2115AB2997F01231A88ACDF65FDCAB625`。
- JAR metadata：Mod `1.0.2`、Minecraft `>=1.21.7 <1.21.8`、main `com.example.dailybounty.DailyBountyMod`、client `com.example.dailybounty.client.DailyBountyClient`；Manual/Editor item/model/texture、custom GUI textures/`.mcmeta`、lang 与 recipe 均存在。
- dedicated server smoke：明确加载 `daily_bounty 1.0.2`，读取 schema v3 45/21 candidates，加载 1408 recipes，无 ERROR 或 `bounty_manual` recipe parse error，进入 `Done (2.043s)` 后正常 `stop` 并保存所有维度。
- 本次版本 bump 后未重复执行客户端 JOIN/board/GUI smoke；同日 1.21.7 RC 已有匹配客户端 JOIN、board、custom GUI、legacy menu 和 Manual 右键验收证据，本轮没有 gameplay Java 或客户端资源变更。
- 发布 metadata 现为 author `chiwa050206`；contact 为空、Java package / Maven group 仍为 `com.example`。package rename 不属于 1.0.2 临发布范围。

### 2026-08-29 Minecraft 1.21.7 Release Candidate 系统验收

- 执行者：Codex（canonical 基线、构建、dedicated server、配置/日志/持久化）与项目维护者（全部客户端依赖功能）；日期：2026-08-29（Asia/Hong_Kong）。
- baseline `clean build` 与 `verifyModJar` 均 success；首次 artifact 为 419,834 bytes，SHA-256 `AC6B628DD7352E928AD8BE6C60CB323520EFBEB8B48896D04C3023D107C57F93`。
- 新安装真实生成 schema v3：45 daily、21 weekly、6/3、3 rewardProfiles、14 root pools、七种稳定 task type。
- dedicated server 真实进入 `Done`，匹配客户端 Player474 JOIN；服务端 NBT inventory 证实首次一本 Manual，custom GUI 十页、notify、Manual 右键、legacy menu 和 board 有实际交互证据。维护者随后确认全部需要客户端的验收项无问题。
- 发现 P1：1.21.7 不再接受旧 recipe ingredient object。最小修复为 ingredient 字符串格式，提交 `46e0dc0`；修复前 1407 recipes + parse ERROR，修复后 1408 recipes 且无该 ERROR。
- v2 隔离 fixture 以 `task-pool mode: 2 daily candidates, 1 weekly candidates` 进入 `Done`；legacy fixture 以 `legacy fixed-task mode: 1/1` 进入 `Done`，两者均未被自动改写。一次错误 v2 fixture 的 weekday 数字被 loader 正确拒绝并安全回退，修正为 `MONDAY` 后通过。
- v3 世界 `run/world/data/daily_bounty.dat` 为 744 bytes、SHA-256 `8C075AF7473A765E7AC72E34A4C7904935B72ECF581FD924B43C19CBFE4C04A6`；正常停服、恢复隔离目录、重启、再停服后哈希不变且无读取错误。
- 最终 `clean build`：`BUILD SUCCESSFUL`（`test NO-SOURCE`，仅两个既有 tooltip deprecation warnings）；`verifyModJar`：`BUILD SUCCESSFUL`。RC JAR 为 `build/libs/daily-bounty-1.0.1-fabric-mc1.21.7.jar`，419,818 bytes，SHA-256 `FF1E450E2479D25F45C7F2BC9F6E4448DA97A519B225CB9D1AE79108D6310932`，metadata 为 Mod 1.0.1、Minecraft `>=1.21.7 <1.21.8`、main `com.example.dailybounty.DailyBountyMod`。
- 验收文档统计：`MANUAL_TEST.md` 46/58 checked；`RELEASE_CHECKLIST.md` 36/126 checked。
- post-fix v3、有效 v2、legacy 最终日志无新的 Daily Bounty ERROR。offline mode、JDK 25 native/Unsafe、首次无 EULA/properties 和并发 Loom 共享日志锁均为本地验收环境 warning/error，不是 gameplay failure。
- integrated server 未单独建立；双客户端同时在线的数据隔离、leaderboard 和目标 admin reset/reroll 仍为 `UNVERIFIED`，不得据单玩家结果宣称多人性能全部通过。

### 2026-08-29 Reset 语义修复（canonical `mc/1.21.7`）

- 执行者：Codex；日期：2026-08-29（Asia/Hong_Kong）。
- 一次性 Gradle runtime harness 从包含 selection/progress/completed/claimed/milestone、nonce、成长统计、category、history、notify、welcome/manual 和 identity 的完整玩家 NBT 开始，直接验证纯 profile reset、重启 NBT round-trip 与全新玩家重复 reset；六组断言 PASS，harness 未纳入仓库。
- welcome/manual 的下一次 JOIN 行为与防重复手册由现有 `InventoryProgressTracker` 分支逐项复核；reset 命令现在同时调用 fishing、trade、inventory/craft 三个 baseline reset。未接受 EULA、未进行真实在线管理员命令/多人交互测试。
- `gradlew.bat clean build --stacktrace`：`BUILD SUCCESSFUL`；`compileTestJava/test NO-SOURCE`。仅有 `BountyEditorItem`、`BountyManualItem` 的两个既有 `appendTooltip` deprecation warning。
- `gradlew.bat verifyModJar --stacktrace`：`BUILD SUCCESSFUL`。产物 `build/libs/daily-bounty-1.0.1-fabric-mc1.21.7.jar`，419,834 bytes，SHA-256 `AC6B628DD7352E928AD8BE6C60CB323520EFBEB8B48896D04C3023D107C57F93`；metadata 为 Mod `1.0.1`、Minecraft `>=1.21.7 <1.21.8`、main `com.example.dailybounty.DailyBountyMod`。

### 2026-08-29 Editor 保存可靠性修复（canonical `mc/1.21.7`）

- 执行者：Codex；日期：2026-08-29（Asia/Hong_Kong）。
- `gradlew.bat clean build --stacktrace`：`BUILD SUCCESSFUL`；`compileTestJava/test NO-SOURCE`，没有引入测试框架。编译仅有 `BountyEditorItem`、`BountyManualItem` 的既有 `appendTooltip` deprecation warning。
- 一次性标准 Java harness 直接覆盖 `RecoverableConfigFile`：正常安装、同秒 8 次唯一备份、backup 失败 live 不变、replace 异常恢复、reload 注入失败后恢复并再次 reload、rollback 注入失败携带 backup path，六组均 PASS；harness 未纳入仓库。
- 两次未接受 EULA 的 Fabric 开发服务器短启动：第一次生成 schema v3，第二次成功读取 45 daily / 21 weekly candidates；重启前后 `tasks.json` SHA-256 均为 `D57E1B367ADFE2B9B39E0E3B6D9301235660FD37B8E0FF124BBF6CDAC315EA17`。未进入世界或多人 Editor 交互测试。
- `gradlew.bat verifyModJar --stacktrace`：`BUILD SUCCESSFUL`。产物 `build/libs/daily-bounty-1.0.1-fabric-mc1.21.7.jar`，419,695 bytes，SHA-256 `1832A22305764A1B16FD30AE3C6E267A64002E42BC47367939579B10E24C920A`；metadata 为 Mod `1.0.1`、Minecraft `>=1.21.7 <1.21.8`、main `com.example.dailybounty.DailyBountyMod`，并包含 `RecoverableConfigFile.class`。

### 本轮构建

当前 1.21.4 导出副本：

- `gradlew.bat build --warning-mode all --stacktrace`：`BUILD SUCCESSFUL in 6m 23s`；7 tasks up-to-date。
- `compileTestJava NO-SOURCE`、`test NO-SOURCE`、`validateAccessWidener NO-SOURCE`。
- 没有输出 Java deprecation/compiler warning。
- `gradlew.bat verifyModJar`：`BUILD SUCCESSFUL`，确认发布 JAR 存在、包含 `fabric.mod.json` 和主类、版本占位符已展开为 1.0.1。
- 产物：`build/libs/daily-bounty-1.0.1-fabric-mc1.21.4.jar`，412,357 bytes。
- SHA-256：`C92F3F09589B55BFB68E9FAB4D507094C86A51556D999000F73CC80106E5F399`，与保留 release-jars 副本一致。

相邻 `mc/1.21.7`：

- `build`：`BUILD SUCCESSFUL in 3m 8s`，7 tasks up-to-date，无测试源码。
- `verifyModJar`：success。
- 产物：`build/libs/daily-bounty-1.0.1-fabric-mc1.21.7.jar`，412,731 bytes。

本机实际 Launcher/Daemon JVM 是 Microsoft OpenJDK 25.0.3；Gradle 用 `options.release = 21` 生成 Java 21 目标。GitHub Actions 使用 Temurin 21，执行 `clean build`、`verifyModJar` 并排除 sources/dev JAR 上传。

### 历史测试证据

- `MANUAL_TEST.md`：14 checked、58 unchecked。明确 checked 的是启动、基础命令、kill/mine、item/XP、重复领取、重进持久化、world-time 周期、reload 不重抽、周期保留统计及基础界面状态。
- `RELEASE_CHECKLIST.md`：25 checked、88 unchecked。双版本构建/人工测试被概括勾选，但大部分细分 GUI、编辑器、schema、任务类型和多人项未勾选。
- `COMPATIBILITY_TESTING.md` 宣称 1.21.1/1.21.4 clean build、verify 和人工测试通过，但没有命令日志或测试者/日期明细。
- GitHub Actions 当前可见 run：main、1.21.1、1.21.4、1.21.5、1.21.7 均 success；没有 1.21.6 run。

结论：构建完整性证据强；行为测试证据集中在核心路径，不能把概括性“人工测试通过”扩张为所有高级功能都已验收。

## 19. Known Issues

1. **Custom GUI history pagination（已修复并随 1.21.7 发布）**：原因为每页显示 5 条、offset 却按 6 条推进；2026-08-29 已统一使用 `HISTORY_PAGE_SIZE = 5`。修复存在于 26.2 release candidate。
2. **Editor write safety（已修复并随 1.21.7 发布）**：使用 validated temp、唯一备份、atomic replace/fallback 与失败回滚。硬崩溃无法触发自动 rollback，非原子 fallback 的 move 窗口仍需依赖保留备份人工恢复。
3. **Reset semantics（已修复并随 1.21.7 发布）**：已统一为“恢复首次使用前档案”，修复存在于 26.2 release candidate。
4. **Manual recipe（已修复并随 1.21.7 发布）**：提交 `46e0dc0` 更新 ingredient 格式，维护者确认工作台制作正常。
5. **Editor validation drift**：tag target 被误警告；fishing warning 接受 `any` 而 loader 会在 candidate 阶段拒绝；未来 schema `>=3` 有未知字段丢失风险。
6. **Workspace provenance**：无 Git 导出副本仍存在；发布必须使用 canonical `E:\minecraft mod\daily-bounty`，本轮已遵守。
7. **World-time discontinuity**：`/time set` 回拨/快进可触发周期 key 改变和任务清理。
8. **多人规模风险**：双玩家 A/B 隔离及目标 admin 操作已验收；leaderboard 专项边界和 20+/50+ 玩家性能仍没有独立基准。

## 20. Technical Debt

- 无自动化测试；selection、NBT round-trip、claim idempotency、schema compatibility 仍缺 regression test；GUI history pagination 本轮完成了指定边界的计算验证，但未引入新测试框架。
- `BountyEditorScreen` 约 3,100 行、`BountyPanelScreen` 约 1,360 行、`TaskService` 约 1,270 行、`BountyConfig` 约 1,130 行，职责和 UI 状态高度集中。
- TaskService、snapshot builder、custom GUI、legacy menu 之间存在目标/奖励/历史格式化重复实现。
- 许多服务端/legacy 文案硬编码中文，只有编辑器/物品部分使用 lang keys。
- `com.example` 包名和空 contact 是发布元数据遗留；author 已更新为 `chiwa050206`。
- `InventoryProgressTracker` 每秒扫描所有在线玩家背包，并为每名玩家重复扫描配置 craft targets；多人性能没有基准。
- 轮询 tracker 使用进程内 Map，无 NBT baseline；设计上防止补算，但需依赖登录/reload/reset/reroll 路径都正确调用。
- 世界 NBT 没有显式 data schema/version 或迁移测试。
- 当前 Wrapper 使用华为云 Gradle 镜像，虽有 SHA-256 固定，但 CI/海外网络可用性应持续观察。
- 没有发现空 catch、显式 TODO/FIXME、明显并发访问（tracker 在服务端线程运行）或直接客户端信任领取漏洞。

## 21. Documentation Drift

| Topic | Source A | Source B / actual source | Decision |
| --- | --- | --- | --- |
| 正式最高版本 | 旧 GitHub README/Release：1.21.1、1.21.4 | 26.2 已发布并完成 Release asset 下载回验 | “26.2 Active / Released；1.21.7 previous released stable line” |
| main 含义 | 默认分支可能被理解为最新 | `main == mc/1.21.4` (`e8160ef`)；26.2 仍在独立分支 | 以 Git ref 为准，main 当前不是最新迁移 |
| MC 百科版本 | 主页面：当前 1.0.0、仅 MC 1.21.1 | 本地/Release：1.0.1，正式含 1.21.4 | MC 百科主页面 `OUTDATED DOC` |
| CurseForge 版本 | 主文件：1.0.1 / 1.21.4；版本标签含 1.21.1 | 描述/安装仍写 1.0.0、只面向 1.21.1；1.21.1 文件仍是 1.0.0 | CurseForge 文案与文件矩阵 `PARTIAL/OUTDATED` |
| 任务类型 | MC 教程/README 称七种稳定 | 26.2 维护者人工验收已确认七种稳定任务 | `IMPLEMENTED / VALIDATED`；experimental collect/craft 仍不在稳定承诺内 |
| 默认配置 | README：v3 45/21 候选、6/3 抽取 | 当前 `run/config`：v2 22/12、5/2，只 kill/mine | 两者都真实：前者是新安装内建默认，后者是当前开发世界现状 |
| 人工测试 | 旧 MANUAL/RELEASE 记录曾有大量 unchecked | 26.2 维护者客户端与双玩家 A/B 验收已完成 | 只把维护者明确确认的 26.2 主路径标 PASS；大规模性能仍 NOT RUN |
| Editor 保存失败 | README 称失败不会覆盖原文件 | canonical `mc/1.21.7` 已使用 validated temp、唯一备份、atomic move/fallback 和 rollback；非原子 fallback 的硬崩溃窗口仍不能绝对保证 | 当前分支已修复，README 的绝对保证仍应按 crash window 理解 |
| GUI 历史 | README/教程称历史分页 | 1.0.2 已修复并在 1.21.7 发布，26.2 也包含该修复 | `FIXED / VALIDATED` |
| License | 本地 `LICENSE` 与 `fabric.mod.json`：MIT | CurseForge 页面显示 All Rights Reserved | 代码仓库是高优先级事实；外部元数据需修正 |
| Environment | 本地 metadata `*`，README/MC 百科称客户端+服务端 | CurseForge 页面标 Client | 以 Mod metadata/代码为准；CurseForge 环境标签不完整 |
| Editor profession selector | 外部/README只泛称 villager trade target selector | 源码固定 `any`，没有 profession selector | `NOT IMPLEMENTED`，当前描述若暗示职业选择则过宽 |

外部参考：

- GitHub：<https://github.com/chiwa050206/daily-bounty>
- GitHub Release：<https://github.com/chiwa050206/daily-bounty/releases/tag/v1.0.1>
- CurseForge：<https://www.curseforge.com/minecraft/mc-mods/daily-bounty>
- MC 百科主页面：<https://www.mcmod.cn/class/28558.html>
- MC 百科教程：<https://www.mcmod.cn/post/6482.html>

## 22. Release State

历史发布状态：Minecraft 1.21.7 / Daily Bounty 1.0.2 已发布，tag `v1.0.2-mc1.21.7`。

当前 `mc/26.2` 状态：**ACTIVE / RELEASED**。构建/JAR、专服、旧世界迁移/restart、Cloud Client Smoke、维护者客户端、双玩家 A/B、final CI 与 Release 下载回验均已通过。Release：<https://github.com/chiwa050206/daily-bounty/releases/tag/v1.0.2-mc26.2>。

理由：

- 七种稳定任务、完整客户端 GUI/Manual/Editor、生命周期、reward resolution 与 v3/v2/legacy 已由维护者人工确认；Codex 补充了 canonical 构建、单玩家 dedicated JOIN、真实 v3 新安装、隔离兼容启动、日志和持久化证据。
- RC 中发现的唯一 P1（1.21.7 Manual recipe 格式）已最小修复、独立提交并通过 build/verify/数据包加载与维护者实际制作回归。
- 服务端权威边界、recoverable editor save、comprehensive reset、history pagination 和 1.21.7 recipe 修复均在本 RC 分支；最终 artifact 的 SHA-256 已记录在 Build / Test Status。
- 限制：没有普通自动化 test sources（`test NO-SOURCE`）；20+/50+ 玩家性能与大型注册表负载仍为 NOT RUN。发布状态不是对所有多人规模的无限保证。

## 23. Recommended Next Steps

### P0：阻塞发布 / 严重 Bug

- 本轮未发现可直接伪造奖励、重复领取或导致所有世界数据必然丢失的 P0。
- 若下一次发布目标包含“独立多人稳定”或“编辑器生产可用”，应把相应人工矩阵通过设为发布门槛，而不是沿用概括性勾选。

### P1：应优先完成

1. 已于 2026-08-29 在 canonical `mc/1.21.7` 修正 custom GUI 历史分页；由于工程无测试源和测试依赖，本轮保持最小实现修改，并完成 0、1、5、6、10、11、49、50 条计算回归。
2. 已于 2026-08-29 将 editor 保存改为同目录唯一临时文件 + loader 校验 + 唯一备份 + 原子替换/fallback + 失败回滚；缺失 pool 会在 candidate 复读后因任务被 loader 拒绝而阻止替换 live 配置。
3. 七种稳定任务、GUI/Editor、v3/v2/legacy 与双玩家 dedicated multiplayer 验收已完成；后续如声明大型服稳定，需另做 20+/50+ 玩家可复现基准。
4. 已于 2026-08-29 统一 reset 为完整玩家悬赏档案重置，清 nonce/welcome/manual/通知与成长状态，保留身份 bookkeeping，并补齐 inventory/craft baseline。
5. 恢复单一 canonical Git 工作区：决定 1.21.6 的推送/删除策略，决定是否将 1.21.7 合入 main 或继续以 1.21.4 为发布线，并禁止从无 Git 导出副本发布。
6. 同步 MC 百科、CurseForge、GitHub 文档/文件矩阵、环境与 license metadata。

### P2：功能完善

- 给 selector、schema sanitize、NBT round-trip、claim idempotency、reward resolution 写自动化测试。
- 修正 editor tag warning、未来 schema 的精确版本门槛和 direct reward 服务端校验。
- 抽取共享的 task/reward/history 展示模型，减少三套 UI/命令格式化漂移。
- 将硬编码玩家文案迁入 lang，补齐 author/contact/package 元数据。
- 对 tracker 在 20+ 玩家和大 Mod 注册表下做性能基准，缓存 craft targets。

### P3：以后考虑

- 决定 experimental collect/craft 是正式化、重做为事件驱动，还是移除公开入口。
- profession/交易物品过滤、biome tag/集合等新功能应另开版本规划，不与状态恢复混做。
- 为世界数据引入显式 data version 与迁移测试。
