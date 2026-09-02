# Daily Bounty 版本兼容与维护策略

> 状态日期：2026-09-02
> 本文是维护策略，不代表尚未建立的分支或尚未完成的移植已经可用。发布证据以 Git 提交、CI、构建产物和实际测试记录为准。

## 1. 目标与原则

Daily Bounty 采用与大型多版本 Mod 类似的“稳定核心 + 薄版本适配层”策略，但不构建单一跨版本 JAR：

- 每个 Minecraft 小版本使用独立 Git 分支、Gradle 配置和精确版本 JAR。
- 服务端始终是任务进度、提交、领取、奖励和编辑器权限的权威端。
- 配置 schema、任务 ID、NBT 键和玩家可观察行为默认保持兼容；不以清空数据作为移植手段。
- 先让目标版本在现有架构下通过，再做可单独验证的小规模解耦；不把大重构和版本迁移混成一次提交。
- README、发布页或类名存在本身都不是实现或测试证据。

## 2. 支持层级

| 层级 | Minecraft | 维护承诺 | 当前事实 |
| --- | --- | --- | --- |
| Release Candidate / Pending Release | 26.2 | GitHub Release 完成前不宣称已发布 | `mc/26.2` 已完成构建/verify、专服、旧世界 migration、Cloud Client Smoke（run `33489619738`）、维护者客户端验收及双玩家 A/B 多人隔离验收；大型服性能 `NOT RUN` |
| Validated compatibility baseline | 1.21.11 | 已验证迁移基线，不作为公开下载线 | Mojang mappings 基线 `707452a` 已完成完整人工验收，是 26.2 的冻结迁移起点 |
| Previous released stable line | 1.21.7 | 上一代稳定发布，仅接受必要维护 | `mc/1.21.7`，1.0.2，提交 `7d77d45`，标签 `v1.0.2-mc1.21.7` |
| LTS | 1.21.1 | 严格回移错误修复、安全修复和数据兼容修复 | `mc/1.21.1`，现有 1.0.1 历史线 |
| Archived | 1.21.4 | 原则上只接受严重数据/安全修复 | `main` 与 `mc/1.21.4` 同指 `e8160ef` |
| Migration archive | 1.21.5 / 1.21.6 | 保留移植考古证据，不承诺发布支持 | `mc/1.21.5` 已推送；`mc/1.21.6` 仅本地存在 |
| Potential LTS | 1.20.1 | 只记录需求与可行性，不建分支、不承诺 | 未评估、未实现 |

“Active/Current”只有在目标分支完成本文测试门槛并发布后才转化为真实支持承诺。未完成前，发布矩阵必须明确写“planned”。

## 3. 分支、版本与产物

- 分支命名：`mc/<minecraft>`，例如 `mc/1.21.11`、`mc/26.2`。
- 一个分支只声明一个精确 Minecraft 版本，不用宽松 `fabric.mod.json` 范围冒充跨小版本兼容。
- 普通产物命名：`daily-bounty-<mod-version>-fabric-mc<minecraft>.jar`。
- 不发布 `*-sources.jar`、`*-dev.jar`，也不把不同 MC 版本打进同一 JAR。
- 发布标签建议：`v<mod-version>-mc<minecraft>`；标签必须落在完成构建、验证和手工测试记录的提交上。
- `main` 当前代表 1.21.4，不能把它当作“最新 Minecraft”或未来 Active 分支。

## 4. 代码分层现状与目标边界

### 4.1 相对稳定的核心

以下代码大部分不直接依赖 Minecraft/Fabric，可优先建立纯 Java 回归测试：

- 任务定义与选择：`TaskDefinition`、`TaskType`、`TaskCategory`、`SelectionSettings`、`TaskSelector`。
- 奖励配置 DTO：`RewardDefinition`、`RewardPoolDefinition`、`RewardProfileDefinition`。
- 声望规则：`ReputationService` 及相关等级/分类规则。
- 可恢复文件替换：`RecoverableConfigFile`。

### 4.2 混合层与高敏感适配层

| 区域 | 当前混合点 | 长期边界 |
| --- | --- | --- |
| `BountyConfig` | JSON、默认值、兼容加载和运行时注册表过滤混在一起 | 保留纯配置解析/规范化；把注册表目标检查放入 `RegistryView`/`TargetResolver` 适配器 |
| `PlayerBountyData` / `BountyStateManager` | 周期与任务状态、NBT 编解码、`PersistentState` 存储耦合 | 状态转换与 NBT codec 分离；由版本专用 SavedData/PersistentState 适配器负责文件接入 |
| `TaskService` | 领取/进度业务与玩家、世界、注册表、文本、物品栏耦合 | 逐步抽出 `RewardSink`、`InventoryView`、`BountyClock` 和纯状态转换；外层仍在服务器线程执行 |
| `RewardService` | 奖励解析、注册表查询、给予/掉落实现在一起 | 保持奖励解析顺序不变，通过版本适配器执行 `offerOrDrop` 等平台动作 |
| 网络 | payload codec、方向注册和业务调用相连 | payload DTO 保持稳定，版本层只负责 codec/注册；处理器继续调用统一服务并服务端校验 |
| GUI / 编辑器 | Screen、输入事件、渲染、注册表选择和保存流程 | Screen 明确属于版本层；编辑验证/保存用例可复用，渲染与输入不强求跨版本共享 |
| 事件/轮询 tracker | Fabric 事件、统计、世界/物品栏读取 | 转换为稳定的领域事件输入后调用 `TaskService`，不把异步访问引入服务器状态 |

建议的解耦顺序是“先测试纯逻辑，再切窄接口，最后替换平台适配器”。不建议为了形式上的 common/platform 目录一次性搬动所有包；每个抽取都必须在当前稳定分支上先证明行为等价。

## 5. 配置兼容承诺

- 当前写入格式保持 schema v3；v2 和无 `schemaVersion` 的 legacy 文件继续可读。
- 已存在的配置是服务器权威配置；加载时不得自动重写或静默迁移。
- 直接任务奖励继续优先于 profile/root 奖励池；profile 同名池继续优先于 root 池。
- 任务 ID 是持久主键；回移/移植不得为“整理命名”修改 ID。
- 未来 schema 只能在有迁移设计、旧版读取策略和往返测试时增加。`schemaVersion > 3` 不得被当前编辑器当作可安全覆写的 v3。
- 注册表名称变化应在平台目标解析器中处理；不能通过删除无法解析的任务来掩盖兼容问题。

## 6. 存档与状态兼容承诺

### 6.1 必须保留（PRESERVE）

- 日/周任务选择 ID 与数量、进度、完成/领取状态、周期 key、重抽 nonce 与计数。
- `selectionSalt`、玩家 UUID 映射、欢迎/手册标志、通知状态和冷却时间。
- 声望、总完成统计、分类统计和最多 50 条历史。
- 既有 NBT 键的含义和默认值；缺少新字段的旧存档必须安全加载。

### 6.2 允许重算（RECOMPUTE）

- 由当前配置/注册表派生的显示文本、可选候选集合、GUI 页数和客户端快照。
- 仅当既有任务在新配置中确实不再兼容时，按现有 reconcile 规则调整选择；reload 不能等价于 reroll。
- tracker 的进程内基线可以在玩家重新加入时重建，但不能倒扣或重复发奖。

### 6.3 只能显式重置（RESET）

- `/bounty reset` 明确把玩家 Daily Bounty 档案恢复到首次使用前状态。1.0.2 已修正旧语义：任务选择/进度/完成/领取、重抽 nonce、声望/统计/历史、通知状态/冷却、`welcomeShown` 与 `bountyManualGranted` 均重置；UUID、最近玩家名和世界 `selectionSalt` 保留，并以当前周期和 nonce 0 重新确定性选择。
- 管理员明确执行 reroll 时，仅清相应周期并增加该周期 nonce。
- 新周期仅清相应周期并重置其 nonce。

任何物理存储路径或 SavedData API 变化都需要“发现旧文件 → 备份 → 验证转换 → 原子安装 → 可恢复失败”的迁移流程。绝不允许在检测到旧数据但读取失败时静默生成空状态。

## 7. 功能开发与回移政策

- 新功能默认先进入 Active；适合旧 API 且不改变 schema/NBT 的功能可回移到 Current。
- LTS 只接受严重错误、安全、权限、崩溃、数据损坏和兼容性修复；不回移大 GUI/编辑器功能。
- 每个修复先定位最早受影响的受支持版本，再以独立提交逐线 cherry-pick；映射/API 差异在目标分支本地解决，不复制错误名称。
- 不跨版本复制编译产物或生成源码。相同行为必须由各分支自己的构建和测试证明。
- schema/NBT 变更必须先设计向后兼容，再按“最老需要读取的版本”评估；不能仅在新版本通过。

## 8. 映射与构建政策

- 1.21.11 是最后一个仍有 Yarn/Intermediary 的版本；26.1 起 Minecraft 发布物不再混淆，Fabric 不再为新版本发布 Yarn/Intermediary。[Fabric 1.21.11 说明](https://www.fabricmc.net/2025/12/05/12111.html)
- 1.21.11 应先完成依赖/API 升级，再在同一 MC 版本迁到 Mojang 官方映射，作为 26.2 的语义桥梁。官方 Loom 文档对 1.21.11 及更早版本使用 `net.fabricmc.fabric-loom-remap`，对 26.1+ 使用 `net.fabricmc.fabric-loom`。[Loom 文档](https://docs.fabricmc.net/develop/loom/)
- 26.2 使用 Java 25、Gradle 9.5.1/Loom 1.17 系列和非 remap 构建模型；具体依赖版本在创建目标分支时重新查官方 metadata 并固定。
- 映射迁移提交只做名称/包迁移；行为 API 迁移另做提交。这样才能区分“编译器换名”与“平台语义变化”。

## 9. 每条受支持分支的最低验证矩阵

1. `git status --short --branch`，确认分支、上游和无意外改动。
2. `clean build` 与 `verifyModJar`；检查唯一普通 JAR、主类、mod 版本和精确 MC 依赖。
3. 配置：v3、v2、legacy；daily/weekly；reload、reroll、restart、新周期和候选不足。
4. 存档：旧 NBT 缺字段、当前 NBT 往返、领取后重启、reset、时间前后移动；涉及存储 API 时使用真实旧世界副本。
5. 七类任务：kill、mine、harvest、submit/collect/craft、fish、trade、explore；验证目标过滤和重复计数边界。
6. 奖励：直接/profile/root 优先级、无效物品、XP、物品栏满时掉落、领取幂等。
7. 权限/网络：非 OP、非 creative、伪造 payload、过期 snapshot、重复领取和编辑器越权。
8. 入口：命令、自定义 Screen、legacy 9x6、聊天 fallback；小窗口和不同 GUI scale。
9. 编辑器：未来 schema 只读、有效/无效保存、备份/恢复、同秒备份、tag/钓鱼目标警告、缺池行为。
10. 客户端 + 专用服务器匹配版本的实际多人冒烟；记录版本、提交、日期、测试者与结果。

自动测试优先覆盖 `TaskSelector`、配置兼容解析、历史分页、reconcile、claim 幂等和 NBT codec。没有自动测试时，不能把 `test NO-SOURCE` 写成“测试通过”。

## 10. 发布门槛

- 目标分支有可追溯 Git 根、CI 文件和强化版 `verifyModJar`；不得从 Git-less 导出目录发布。
- 构建从干净 checkout 可复现；产物 SHA-256 被记录。
- `MANUAL_TEST.md` 中相关场景有本次版本的实际记录，不沿用旧版本结论。
- README、changelog、release notes、平台页面和 `fabric.mod.json` 的版本矩阵一致。
- 已知数据风险必须阻断发布；纯展示缺陷可在 release notes 中明确降级，但不能夸大稳定性。

## 11. 停止支持标准

一个版本可以从 Current/LTS 降为 Archived，但必须同时满足并记录：

- 上游 Fabric Loader/API、JDK 或安全环境已无法合理维护，或用户规模与维护成本严重失衡；
- 至少提前一个维护周期公告，并给出最后安全版本、世界/配置迁移路径和可回退备份说明；
- 不删除历史分支、标签、校验和、迁移文档或旧 schema/NBT 读取证据；
- 严重数据损坏/权限漏洞如能低风险修复，仍应评估一次最终修复版。

1.20.1 只有在需求、Fabric 依赖、Java 17/构建链、API 缺口和功能降级范围完成书面评估后，才可从 Potential LTS 升格；目前不得建立“看似受支持”的空分支。

## 12. 当前仓库考古基线

2026-08-30 的原始考古基线是 `main/mc/1.21.4 → mc/1.21.5 → local mc/1.21.6 → mc/1.21.7 → local mc/1.21.11`，而 `mc/1.21.1` 是单独旧版本分支。此后 `mc/26.2` 已从 Mojang-mapped `707452a` 建立并推送；截至 2026-09-02，它是 multiplayer-validated release candidate。规范 Git 根仍须由每次 `git status` 重新确认，不能把本机路径或本次审计结果永久当作真值。
