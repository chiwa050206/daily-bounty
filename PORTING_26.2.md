# Daily Bounty 移植计划：Minecraft 26.2

> 计划日期：2026-08-30；实际迁移记录：2026-08-31；Cloud 验收：2026-09-01；正式发布准备更新：2026-09-02
> 状态：`mc/26.2` 已通过构建/JAR、全新专服、旧世界副本迁移、GitHub Actions Cloud Client Smoke、维护者客户端验收及双玩家 A/B 多人隔离验收，当前为 **multiplayer-validated release candidate / Pending GitHub Release**。大型服务器性能为 `NOT RUN`。

## 0. 2026-08-31 实际迁移结果

### 实际基线与依赖

- 基线：经完整人工验收的 `mc/1.21.11` Mojang mappings 提交 `707452a0b6747c206ce85b07b04846137fec0cd9`。
- 分支：`mc/26.2`，跟踪 `origin/mc/26.2`；Cloud 验收提交为 `61dd4c7eb22cf7bdc6c9a89ac18a8d58df9a4ef4`。没有 merge、rebase 或 tag。
- Minecraft `26.2`，Java `25.0.3`，Gradle Wrapper `9.5.1`。
- Fabric Loader `0.19.3`，Fabric API `0.158.0+26.2`，Fabric Loom `1.17.13`。
- 构建改用 `net.fabricmc.fabric-loom`、普通 `implementation` 和普通 `jar`；移除 Yarn mappings 与 remap JAR 依赖。
- Mod 版本保持 `1.0.2`；JAR 的 Minecraft 范围为 `>=26.2 <26.3`，Java 为 `>=25`。

### 实际首轮编译错误

首次 `compileJava` 得到 214 个错误、2 个 warning。错误集中在：

- `GuiGraphics`/`Screen.render` 改为 `GuiGraphicsExtractor`/`extractRenderState`，EditBox 改为提取 widget render state。
- `Minecraft.setScreen`/`screen` 移到 `minecraft.gui`。
- payload 方向注册改为 `clientboundPlay`/`serverboundPlay`。
- `displayClientMessage` 改为等价的 `sendSystemMessage`。
- `SavedDataType` 使用 `Identifier`，主世界时间改由 `ServerClockManager` 与 `WorldClocks.OVERWORLD` 读取。
- creative tab、container input、颜色物品集合、玩家实体常量和 Item 显示名 API 变化。

完成迁移后 `compileJava` PASS；仍有两条 Minecraft 26.2 对既有 tooltip override 的 deprecation warning，没有改变 tooltip 行为。

### 实际源码触点与保持不变的边界

- 构建/元数据：`build.gradle`、`gradle.properties`、`fabric.mod.json`、GitHub Actions Java 版本。
- 服务端平台层：命令消息、网络方向、creative tab、legacy menu input、注册表显示项和世界时钟。
- 客户端平台层：两个 Screen 的 render-state 提取、文字与 EditBox 提取、`minecraft.gui` screen 访问。
- 持久化平台层：namespaced `SavedDataType`、26.2 overworld 维度目录和 legacy 文件迁移。
- 未修改 schema v3/v2/legacy 业务格式、任务 ID、奖励解析顺序、选择 seed/nonce、reload/reroll/reset 语义、payload ID/字段或服务端权威检查。

### 实际 SavedData 与旧世界升级行为

- 1.21.11 legacy 文件：`world/data/daily_bounty.dat`。
- 26.2 实际 overworld SavedData：`world/dimensions/minecraft/overworld/data/daily_bounty/daily_bounty.dat`。
- 迁移器只在 canonical 文件不存在且 legacy 文件存在时运行；先用 NBT parser 和现有业务 decoder 验证，再复制到同目录临时文件并原子移动。失败会抛出异常，保留旧文件并阻止静默创建空状态。
- 第一次隔离实验揭示把文件复制到顶层 `world/data/daily_bounty/` 会导致 0 名玩家；该结果判为 P0 失败，没有接受为通过。
- 修正为 Mojang `DimensionType.getStorageFolder(Level.OVERWORLD, worldRoot)` 后，从未启动过 26.x 的 1.21.11 世界副本升级成功。迁移前后文件 SHA-256 均为 `8C075AF7473A765E7AC72E34A4C7904935B72ECF581FD924B43C19CBFE4C04A6`，`/bounty debug` 读到 1 名历史玩家。
- 正常停服并第二次启动同一副本后仍读到 1 名玩家，且没有重复执行迁移。原世界没有被启动或修改。

### 实际构建与运行结果

| Gate | 结果 |
| --- | --- |
| `compileJava` | PASS |
| `gametestClasses` | PASS |
| `clean build` | PASS；`test NO-SOURCE` |
| `verifyModJar` | PASS；恰好一个 ordinary JAR |
| JAR metadata/main class | PASS |
| 全新 26.2 dedicated server | PASS；45 daily / 21 weekly candidates，正常停止 |
| 1.21.11 世界副本 upgrade/load/restart | PASS |
| Cloud Client Smoke | PASS；GitHub Actions run `33489619738` |
| Client manual validation | PASS；Maintainer，2026-09-02 记录 |
| Two-player A/B isolation / remote dedicated server | PASS；Maintainer，2026-09-02 记录 |
| Large-scale 20+/50+ performance | NOT RUN |

已从历史中复用 Client GameTest workflow，并移植到 Java 25/26.2。本地只执行了 `gametestClasses`，没有执行 `runClient` 或 `runClientGameTest`；客户端自动化在 GitHub Actions runner 上执行。

### 2026-09-01 Cloud Client Smoke 证据

- Workflow：`Build`；run ID `33489619738`；[run URL](https://github.com/chiwa050206/daily-bounty/actions/runs/33489619738)。
- Branch：`mc/26.2`；commit：`61dd4c7eb22cf7bdc6c9a89ac18a8d58df9a4ef4`。
- Started：`2026-09-01T08:56:31Z`；completed：`2026-09-01T08:58:56Z`；workflow conclusion：`success`。
- Build 与 `verifyModJar`：PASS；云端 release JAR `daily-bounty-1.0.2-fabric-mc26.2.jar` 的 SHA-256 为 `64A3CE5FC8EBD280D846024E0AD09CA7EFAF7BC98C4611489B59C955D6EAC802`，与本地及归档候选一致。
- Client Start：PASS；Java 25.0.4、Minecraft 26.2、Fabric Loader 0.19.3、Fabric API 0.158.0+26.2，`daily_bounty 1.0.2` 与 GameTest mod 均加载，Daily Bounty 完成初始化。
- World：PASS；创建 `New World`、启动 integrated server、完成 spawn、玩家加入。
- Render：PASS；日志到达 `ClientLevel screen: null`，截图显示已渲染草地、天空、HUD、手持悬赏手册与 Daily Bounty 欢迎消息。
- Screenshot：PASS；artifact `daily-bounty-client-smoke-screenshots-33489619738-1`（artifact ID `9793269041`），文件 `0000_daily-bounty-client-smoke.png`，271,183 bytes，854×480，有效且非黑屏/透明图/崩溃或加载页。
- Clean Exit：PASS；玩家退出后 integrated server 正常停止，保存玩家、世界与全部维度，客户端记录 `Stopping!`；`runClientGameTest` 在 31 秒内 `BUILD SUCCESSFUL`，不是 15 分钟 timeout 后被终止。
- Diagnostics：artifact `daily-bounty-client-smoke-diagnostics-33489619738-1`（artifact ID `9793269393`）；无 Daily Bounty ERROR、无 FATAL、无 crash report。Mojang/Realms 离线凭证 401、runner 缺少 flite/OpenAL、Xvfb cursor、anisotropic 默认值日志属于非阻塞 runner 环境噪声。
- 下载证据保存在 `E:\minecraft mod\daily-bounty-cloud-smoke-evidence\run-33489619738`；GitHub artifacts 保留至 `2026-09-08T08:58:54Z` 左右。

## 1. 结论

26.2 已达到正式 GitHub 发布门槛，但这仍是一次**高难度平台迁移**，不是普通的 Yarn 小版本移植。26.1 起 Minecraft 发布物不再混淆，Java 升到 25，Fabric Loom 构建模型变化；26.2 又重组 GUI/渲染和注册 API。[Fabric 26.1 说明](https://www.fabricmc.net/2026/03/14/261.html)、[Fabric 26.2 说明](https://fabricmc.net/2026/06/15/262.html)

最重要的数据风险是 SavedData/PersistentState 的物理路径命名空间化。即使 Daily Bounty 自己的 NBT 键完全不变，旧的 `world/data/daily_bounty.dat` 也不能被假定会自动出现在 26.2 所查找的位置。移植必须把真实 1.21.7 世界升级作为发布阻断测试。

## 2. 建议基线与分支

- 建议新分支：`mc/26.2`。
- 建议起点：**完成、验证并改用 Mojang 官方映射后的 `mc/1.21.11` 发布候选提交**，而不是直接从 1.21.7 跳转。
- 理由：1.21.11 先隔离 1.21.x API 变化，再用官方映射建立语义桥；26.2 提交可以集中处理非混淆构建、Java 25 和真实平台行为变化。
- 如果 1.21.11 最终不实施，才制定单独的 1.21.7 → Mojang mappings → 26.2 临时桥接计划，不能直接机械替换所有类名。
- 本文不创建分支，也不执行 push、merge、rebase、tag、release 或世界原地升级。

## 3. 候选工具链

以下值来自 2026-08-30 官方资料；创建分支时重新核验并固定校验：

| 项目 | 候选值 | 迁移意义 |
| --- | --- | --- |
| Minecraft | `26.2` | 精确目标版本 |
| Java | `25` | 编译、运行和 CI 均升级；官方版本 metadata 要求 Java 25 |
| Gradle Wrapper | `9.5.1` | Fabric 26.2 指南所用版本，仓库当前已是 9.5.1 |
| Fabric Loader | `0.19.3` | 当前稳定版 |
| Fabric API | `0.158.0+26.2` | Maven metadata 当前最新 26.2 构建 |
| Loom | `1.17` 系列；优先验证现有 `1.17.13` | Fabric 26.2 指南基线；最终选择稳定、可复现版本 |
| mappings | 无 Yarn 行 | 26.x 直接使用非混淆游戏名称 |

构建脚本应使用 `id 'net.fabricmc.fabric-loom'`，依赖采用普通 Gradle configuration，普通 `jar` 是发布产物，不再依赖旧的 `remapJar` 工作流。以官方 [Fabric example mod 26.2 分支](https://github.com/FabricMC/fabric-example-mod/tree/26.2) 和 [Loom 文档](https://docs.fabricmc.net/develop/loom/) 为基准更新 `verifyModJar`，不能照搬 1.21.x task 名称。

版本来源：[Fabric Loader 26.2 metadata](https://meta.fabricmc.net/v2/versions/loader/26.2)、[Fabric API Maven metadata](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/maven-metadata.xml)、[Minecraft Java 26.2 发布说明](https://www.minecraft.net/en-us/article/minecraft-java-edition-26-2)。

## 4. “映射改名”与“真实 API 变化”必须分开

### 4.1 1.21.11 官方映射桥中的主要机械改名

例如 Yarn 的 `ServerPlayerEntity`、`NbtCompound`、`Text`、`Screen`/`DrawContext`、`PacketCodec`/`CustomPayload` 会先对应到 Mojang 语义名。这个阶段原则上不改行为、ID、NBT 键或 payload 内容。

### 4.2 26.2 的真实平台变化

| 变化 | 对项目的影响 |
| --- | --- |
| Java 25 与非混淆 JAR | CI/JDK、Loom plugin、dependency configuration、JAR 验证全部调整 |
| 标识符/注册表 API | 实际 26.2 使用 `net.minecraft.resources.Identifier` 等新名称；目标解析、item 注册、editor choice 要逐项核对，不可假定 1.21 Mojang 名称永久稳定 |
| Fabric payload 方向 API | `PayloadTypeRegistry.playC2S/playS2C` 迁为 serverbound/clientbound 语义；所有 C2S/S2C 注册和线程/权限检查重验 |
| GUI 访问 | 设置 Screen 移至 `Minecraft.getInstance().gui.setScreen(...)`；不能只替换方法名 |
| GUI 渲染/输入 | `Screen` 使用 render-state 提取流程，键鼠参数为事件对象；两个自定义 Screen 尤其是 3,000+ 行编辑器需要结构性适配 |
| 物品/创造栏 | 26.1 引入 `ItemStackTemplate`，Fabric `ItemGroupEvents` 改为 `CreativeModeTabEvents`；审计任何过早创建的静态 ItemStack |
| 权限 | 数字 `hasPermissionLevel(2)` 迁为 `PermissionSet`/`Permissions.COMMANDS_GAMEMASTER` 等语义权限；必须保持 OP2 + creative，不得放宽 |
| villager trade 数据化 | trade tracker 目前依赖统计/轮询，不直接编辑交易表，但必须验证真实交易是否仍产生同样统计增量 |
| SavedData 类型和路径 | type ID 使用 `Identifier`，文件按命名空间解析；这是存档迁移，不是简单类名替换 |

Fabric API 的官方重命名清单见 [26.1 Fabric API 移植指南](https://github.com/FabricMC/fabric-docs/blob/main/versions/26.1.2/develop/porting/fabric-api.md)，26.2 总体步骤见 [Fabric porting 指南](https://docs.fabricmc.net/develop/porting/index)。

## 5. 存档迁移专项

### 5.1 已确认事实

- 1.21.7 当前状态文件是 overworld 的 `data/daily_bounty.dat`。
- 对官方 26.2 client JAR 的接口审计显示，`SavedDataType` 接受 `Identifier`，`SavedDataStorage` 通过该 ID 解析文件；命名空间会进入路径。
- Minecraft 26.1 同时重构世界数据布局，顶层数据命名空间化并调整维度数据位置。[Minecraft Java 26.1 发布说明](https://www.minecraft.net/nb-no/article/minecraft-java-edition-26-1)
- 26.2 `CompoundTag` 仍能表达现有字段，因此首选保持内部 NBT schema 原样，只迁移容器/API/物理位置。

### 5.2 必须先用夹具确认的路径

不能仅凭类签名猜测 Mojang world upgrader 会把旧文件移动到哪里。测试矩阵至少包括：

1. 未经 26.x 启动的 1.21.7 世界副本，内含两个玩家、已完成未领取任务、历史、声望、重抽 nonce 和通知设置。
2. 让原版/带 Mod 26.2 world upgrade 在副本上运行，记录升级前后所有候选路径。
3. 检查 `data/daily_bounty.dat`、可能的 `data/minecraft/daily_bounty.dat` 与最终 `data/daily_bounty/daily_bounty.dat`；这里列出的是待验证候选，不是既成结论。
4. 对最终 26.2 canonical ID/path 做加载、保存、重启和回滚验证。

### 5.3 迁移器要求

- 启动时先找 canonical 文件；只有不存在时才检查明确列出的 legacy 候选。
- 发现多个候选必须拒绝猜测并记录可操作错误，避免覆盖更新的数据。
- 读取旧数据并完成完整校验后，先备份原文件，再在同一文件系统临时写入、fsync/close、原子移动到 canonical 路径。
- 任何一步失败都保留旧文件并阻断空状态保存；日志不得泄露无关玩家数据。
- 写入后按 UUID、选择、进度、claim、声望、统计、历史、通知、nonce 做字段级比较，再允许服务器继续。
- 正式测试只在世界副本上进行；发布说明必须要求服务器管理员做离线备份，并声明降级回 1.21.x 不是无损受支持操作，除非实际证明。

## 6. 七类任务的影响评估

| 类型 | 风险 | 必测点 |
| --- | --- | --- |
| kill | 中 | 实体/tag 注册表、击杀归属、服务器事件签名、重复计数 |
| mine | 中 | 方块/tag 匹配、正确工具/事件语义、方块状态 ID |
| harvest | 中 | 作物成熟状态属性、重植/破坏边界、Fabric block event |
| submit / collect / craft | 中高 | `ItemStack`/component、物品栏扫描与扣除原子性；experimental 行为不得扩大声明 |
| fish | 中 | 统计 key、钓鱼结果和 `#minecraft:fishes` 唯一有效特殊目标；修正 editor/loader 警告不一致 |
| trade | 中 | 数据驱动交易后统计是否仍按玩家递增，重登 baseline 和多次交易 |
| explore | 中 | biome registry key、玩家 level/position、跨维度与服务器 tick |

每类同时测试 daily 和 weekly；配置过滤无候选时不得生成损坏选择。

## 7. GUI、网络与编辑器

### GUI

风险为高。`BountyPanelScreen` 和 `BountyEditorScreen` 不能采用“删掉 override 直到编译”的方式。先建立页面导航、点击命中、滚动、文本输入、焦点、Esc、resize 和 GUI scale 行为清单，再适配 render-state 提取。legacy 9x6 与聊天 fallback 必须保持可用，作为 custom Screen 失效时的功能保底，但不能代替修复。

### 网络

保持五个现有 payload ID 和字段语义；仅适配新 codec/方向注册 API。所有 claim、submit、editor save、refresh 继续在服务端线程处理并重查玩家、权限、snapshot 与当前 config。客户端能构造 payload 从来不代表获权。

### 编辑器

风险为高。注册表选择 UI、未来 schema 只读、直接奖励只读保留、备份/原子写入都要逐项验证。26.2 端不得先移植 Screen、后继续调用旧的不原子覆盖路径；现有 1.0.2 可恢复保存是最低基线，不可回退。

## 8. 推荐实施序列

1. 完成并冻结 1.21.11 Mojang-mapped 行为基线和测试夹具。
2. 用户确认起点后创建 `mc/26.2`；只升级 Java/Gradle/Loom/metadata，保留初始失败清单。
3. 修通非混淆构建和资源处理，重写 `verifyModJar`，此时不改任务行为。
4. 迁移标识符/注册表/item/network/权限平台层。
5. 迁移状态 API，但在世界副本验证路径之前禁止写入生产风格存档；完成迁移器和字段级测试。
6. 迁移 tracker 与七类任务，先命令/聊天路径验证核心服务。
7. 迁移 legacy menu、自定义玩家 GUI，最后迁移编辑器；每一层都调用同一 `TaskService`。
8. dedicated server + 多客户端长时冒烟，验证保存/重启/升级/断线和多人隔离。
9. 更新文档、测试记录、校验和；用户另行授权后才讨论发布。

## 9. 发布阻断条件

以下任一项未解决，都不得把 26.2 标记为 Active 或 stable：

- 旧世界状态文件路径/升级行为没有真实夹具证据，或检测旧数据失败时仍可能创建空状态。
- OP2 + creative、伪造 payload、重复领取或奖励溢出行为与 1.21.7 不等价。
- 七类任务、daily/weekly、v3/v2/legacy 任一主路径没有实际测试。
- custom GUI 只是能打开但输入/分页/resize 未验证，或 editor 保存回退为直接覆盖。
- 专用服务器、匹配客户端、重启和多人隔离没有记录。
- 构建依赖 snapshot 且没有锁定/缓存/可复现策略，或 `verifyModJar` 仍检查旧 remap 产物。

## 10. 完成定义

26.2 的完成不是“compileJava 成功”，而是：构建模型、权限、注册表、七类任务、三种玩家入口、编辑器、配置兼容与真实旧世界迁移全部有版本/提交/测试者/日期证据。当前准确状态是：**迁移、构建、专服、旧世界持久化、Cloud Client Smoke、维护者客户端验收及双玩家 A/B 多人隔离门槛均已完成，当前为 multiplayer-validated release candidate；大型服务器性能仍为 NOT RUN**。
