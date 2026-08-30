# Daily Bounty 移植计划：Minecraft 1.21.11

> 计划日期：2026-08-30
> 状态：Yarn 源码迁移、自动构建、JAR 校验和专用服务器启动已完成；完整人工回归由维护者执行，Mojang mappings 尚未开始。

## 1. 结论

1.21.11 适合作为新的 Current 节点，并且是进入 26.x 前最有价值的桥接版本。它是最后一个混淆发布版本，也是最后一个 Yarn/Intermediary 节点；Fabric 明确建议在进入 26.x 前改用 Mojang 官方映射。[Fabric 1.21.11 开发说明](https://www.fabricmc.net/2025/12/05/12111.html)

评估难度：**中等**。现有 1.21.7 代码结构和 typed payload 已经较新，但自定义 GUI/编辑器、权限、玩家/世界访问 API 发生了实质变化。正式迁移分支的首次干净编译出现 75 个错误；这些错误现已用 1.21.11 的类型化 API 解决，没有通过反射、原始类型或异常吞噬绕过。

## 2. 建议基线与分支

- 当前本地分支：`mc/1.21.11`。
- 实际起点：`mc/1.21.7` 的已发布 1.0.2 提交 `7d77d45f0aea5c439a1a56f06aa1f16296b822dd`。
- 理由：该提交包含历史分页、编辑器可恢复保存、reset 语义修正、配方和元数据等 1.0.2 稳定性修复；从较早的 `main`/1.21.4 起步会重新引入已解决问题。
- 分支已按用户授权在本地创建。未 push、merge、rebase、tag 或发布。

## 3. 依赖基线

以下固定值已在 2026-08-30 通过 Fabric/Mojang 官方资料复核并用于构建：

| 项目 | 候选值 | 说明 |
| --- | --- | --- |
| Minecraft | `1.21.11` | 精确版本 |
| Java | `21` | 1.21.11 仍使用 Java 21 |
| Fabric Loader | `0.19.3` | 官方 meta 当前稳定版 |
| Fabric API | `0.141.6+1.21.11` | Fabric Maven 中当前最新 1.21.11 构建 |
| Yarn（第一阶段） | `1.21.11+build.6` | 仅用于先隔离版本 API 改动 |
| Loom | 现有 `1.17.13` 可解析 | 实际探测已成功进入 Java 编译；最终映射阶段应采用官方推荐 plugin ID |
| Gradle Wrapper | `9.5.1` | 现有 wrapper，可保留 |

官方版本来源：[Fabric Loader metadata](https://meta.fabricmc.net/v2/versions/loader/1.21.11)、[Fabric API Maven metadata](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/maven-metadata.xml)、[Yarn Maven metadata](https://maven.fabricmc.net/net/fabricmc/yarn/maven-metadata.xml)。

## 4. 推荐的两阶段映射策略

### 阶段 A：仍用 Yarn 完成 1.21.7 → 1.21.11 API 迁移

先固定 `1.21.11+build.6`，只处理编译和行为 API 变化。这样错误仍以团队熟悉的 Yarn 名称出现，可与 1.21.7 源码直接比较。

### 阶段 B：在同一个 1.21.11 上改用 Mojang 官方映射

- plugin 使用 `net.fabricmc.fabric-loom-remap`。
- mappings 使用 `loom.officialMojangMappings()`。
- 先运行 Loom `migrateMappings` 生成对照树，再审阅变更；映射改名与行为修复分开提交。
- 官方 Loom 说明：1.21.11 及更早版本使用 remap plugin，26.1+ 使用非 remap plugin。[Loom 文档](https://docs.fabricmc.net/develop/loom/)

本次已在 1.21.7 源码上生成过一次忽略目录中的 Mojang 映射对照树：32 个 Java 文件、约 1,100 行名称变化。这说明映射转换覆盖广，但主要是机械改名；它不能替代运行测试，也不应与 1.21.11 行为修复混在一个提交里。

## 5. 编译探测证据

在正式 `mc/1.21.11` 分支完成 dependency commit 后，第一次 `clean compileJava` 的结果为：

- 总计 75 个 Java 错误，涉及 15 个源文件。
- `TaskService` 约 24 个；`BountyEditorScreen` 约 12 个；`BountyCommand` 约 10 个。
- `BountyNotificationTracker`、`BountyEditorNetworking` 各约 6 个。
- 其余分布在 `BountyPanelScreen`、状态/GUI builder、menu、item、events、reward 等。
- 主要模式：Screen 输入 callback 改为输入事件对象；`hasPermissionLevel`、`GameProfile.getName()`、`ServerPlayerEntity.getServer()`、`getWorld()`/客户端判断等 API 变化。
- 最终 `compileJava`、`clean build`、`verifyModJar` 均通过；`test` 为 `NO-SOURCE`，不能视为自动测试通过。

## 6. 预计代码改动

### 高关注

- `BountyEditorScreen` 与 `BountyPanelScreen`：鼠标、键盘、字符输入签名变化；逐项核对点击坐标、键位、焦点、滚动和分页，不能只让 override 编译通过。
- `TaskService`：玩家/世界访问、权限/服务器引用和若干运行时 API；保持 claim/submit/advance 的服务端权威与幂等。
- `BountyCommand`、编辑器 item/networking：用 1.21.11 的权限 API 表达原有 OP level 2 语义；不能放宽 editor 的 creative + OP 双重检查。

### 中关注

- 状态与 snapshot builder：玩家 profile、world/server 访问 API。
- tracker/event：服务端世界、玩家位置、统计读取和生命周期事件。
- GUI networking/menu：确认过期 snapshot 和伪造 action 仍由服务端重验证。

### 预期相对稳定，但必须验证

- schema v3/v2/legacy 的 JSON 结构和选择算法。
- 1.21.x 的 `PersistentState` 物理文件与 NBT 键；探测编译没有显示 NBT API 大面积破坏，但仍需旧世界往返测试。
- typed payload 的领域字段。codec/注册 API 即使能编译，也要验证客户端与专用服务器。
- `bounty_manual` 配方、item definition/model/texture 资源格式；1.21.11 官方版本同时变更了数据包和资源包版本，必须让游戏实际加载验证。[Minecraft Java 1.21.11 发布说明](https://www.minecraft.net/en-us/article/minecraft-java-edition-1-21-11)

## 7. 实施顺序

1. 已从 `7d77d45` 建立本地 `mc/1.21.11`。
2. 已独立提交 MC/Yarn/API 元数据并记录 75 个首次编译错误。
3. 已按“服务端 → 网络 → player GUI → Editor GUI”的顺序完成 Yarn API 迁移。
4. 已通过专用服务器启停；完整任务、命令、GUI、编辑器和多人回归由维护者执行并反馈。
5. 等待维护者确认后，在相同 MC 版本迁移 Mojang 官方映射；纯改名独立提交。
6. 映射迁移后重新完整构建和人工回归，确认序列化名、任务 ID、NBT 键与 payload ID 不变。
7. 完成测试记录后再更新发布矩阵、changelog；只有用户明确授权才讨论标签/发布。

## 8. 兼容与测试门槛

- 配置：内置 v3 新安装、已有 v3、v2 dev 配置和 legacy；reload 保留兼容任务/进度。
- 选择：daily/weekly、类别配额、v2 kill/mine 配额、确定性 seed、nonce、候选不足。
- 存档：复制真实 1.21.7 世界启动 1.21.11；核对所有 PRESERVE 字段、领取后重启、reset、周期切换。
- 任务：七类逐一完成；collect/craft 继续标注 experimental，不能因“能编译”升级稳定性声明。
- GUI：不同 GUI scale、小窗口、历史五条分页、过期 snapshot、custom/legacy/chat 三条路径。
- 编辑器：越权 payload、future schema 只读、无效/有效保存、备份恢复、registry/tag 目标。
- 联机：1.21.11 client + dedicated server；测试断线重连、两个玩家独立选择/进度和重复领取。
- 构建：`clean build`、强化 `verifyModJar`、JAR 内 `fabric.mod.json`、主类与唯一普通产物。

## 9. 完成定义

只有当上述门槛有提交级证据、实际测试记录和可复现 JAR 后，1.21.11 才能从 planned 变为 Current。现在的准确状态是：**Yarn port 已完成编译、构建、JAR 元数据和专服启动验证；完整人工回归尚未执行，因此仍不是发布完成状态**。
