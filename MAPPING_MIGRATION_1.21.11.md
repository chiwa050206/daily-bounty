# Daily Bounty 1.21.11：Yarn → Mojang mappings 迁移计划

> 状态日期：2026-08-30
> 状态：仅形成计划；尚未修改 mappings、Gradle plugin 或 Java 名称。必须等待维护者明确确认后才能开始。

## 1. 当前 Yarn 状态

- 分支：本地 `mc/1.21.11`，起点为 1.21.7 发布提交 `7d77d45f0aea5c439a1a56f06aa1f16296b822dd`。
- Minecraft `1.21.11`、Yarn `1.21.11+build.6`、Fabric Loader `0.19.3`、Fabric API `0.141.6+1.21.11`、Loom `1.17.13`、Gradle `9.5.1`、Java release `21`。
- `compileJava`、`clean build`、`verifyModJar` 已通过；测试任务为 `NO-SOURCE`。
- 普通产物：`daily-bounty-1.0.2-fabric-mc1.21.11.jar`。
- 专用服务器已启动到可接受连接状态并正常停止，配置和 `daily_bounty.dat` 校验和未变化。
- 完整任务、命令、GUI、Editor、旧世界往返和多人回归尚未执行，由维护者人工测试。

因此，当前阶段只能说明 Yarn port 具备可构建、可装载和专服启动证据；不能据此宣称已完成发布级行为验证。

## 2. 迁移边界

迁移只改变源码使用的映射名称及其直接构建配置，不改变：

- mod 版本、Mod ID、entrypoint、payload ID；
- schema v3/v2/legacy 解释、任务 ID 与任务类型序列化值；
- NBT 键、`selectionSalt`、周期 key、reroll nonce 和确定性选择算法；
- claim/submit/reward/reputation 的服务器权威语义；
- history page size 5、reset 1.0.2 语义和 Editor 可恢复保存流程；
- 七类 stable 与 collect/craft experimental 的产品定位。

不得在 mappings commit 中夹带功能修复、schema 迁移、包结构重构或版本 26.2 工作。

## 3. Gradle 变更

预期在一个独立 build commit 中：

1. 保持 Minecraft `1.21.11` 与 Java 21 不变。
2. 1.21.11 使用 remap 变体 plugin：`net.fabricmc.fabric-loom-remap`。
3. 把 `mappings "net.fabricmc:yarn:...:v2"` 替换为 `loom.officialMojangMappings()`。
4. 保持 Loader/API、archive 命名、`verifyModJar` 和精确 Minecraft range 不变，除非官方工具链给出可复现的必要调整。
5. 先运行 Loom `migrateMappings` 到独立临时输出目录；不直接覆盖工作树，先比较生成树与当前源码。

若现有 Loom 版本不能可靠完成转换，应先查 Fabric 官方 Loom 文档和 Maven metadata，再以单独 commit 更新 Loom；不得为了消除错误同时开始 26.x 非 remap 构建迁移。

## 4. 名称迁移风险

预期差异主要来自下列机械名称变化：

- Minecraft 类、方法、字段和嵌套类型由 Yarn 命名切到 Mojang 命名；
- GUI 的 Screen、输入事件、Widget、绘制和 tooltip 方法；
- server/player/world/profile、权限、命令、统计、物品栏与文本 API；
- NBT、PersistentState/SavedData、registry/tag、Identifier/ResourceLocation；
- typed payload、packet codec 和 client/server networking context；
- recipe、item、biome、entity 与 block 的注册表类型引用。

高风险点并非改名本身，而是生成工具可能无法无歧义转换：

- overload 或参数类型已变的 GUI callback；
- Yarn helper 与 Mojang 原名没有一一对应的成员；
- Fabric API 公开签名中混入 Minecraft 类型，导致 import 与方法名同时变化；
- synthetic/bridge、匿名类、record accessor 和嵌套类型；
- 注释、日志和自定义字段碰巧与目标命名重名。

所有无法由编译器直接证明的转换都必须查 1.21.11 目标源码或官方 API，禁止用 reflection、raw cast、`catch Exception` 或 warning suppression 绕过。

## 5. 预期差异与提交结构

前期只读探测曾生成约 32 个 Java 文件、约 1,100 行名称差异，实际数量以正式迁移时的干净 diff 为准。建议提交顺序：

1. `build: use Mojang mappings for Minecraft 1.21.11`
2. `refactor: migrate server names to Mojang mappings`
3. `refactor: migrate networking names to Mojang mappings`
4. `refactor: migrate player GUI names to Mojang mappings`
5. `refactor: migrate bounty editor names to Mojang mappings`
6. 只有确有独立行为缺陷时，另建 `fix:` commit，并解释为什么不是纯映射改名。

每个 commit 都应可编译或明确记录该阶段的错误分类；最终做 `git diff` 审计，确认字符串序列化值和资源完全没有被映射工具改写。

## 6. 回归计划

### 自动与静态门槛

- `clean compileJava`、`clean build`、`verifyModJar`；记录 `test NO-SOURCE`，不得写成测试通过。
- 检查唯一普通 JAR、SHA-256、JAR 内 `fabric.mod.json`、main/client entrypoint、recipe 和 item definition。
- 对比迁移前后配置 schema 字段、NBT key 集合、任务/类别序列化值、payload ID 和资源路径。
- 审计 claim/claimall/duplicate guard、submit、reload、reroll、reset、新日/新周、奖励解析优先级和 Editor rollback。
- 重新验证 history 0/1/5/6/10/11/49/50 条的页数、offset 与 end。
- 专用服务器启动、正常停止；使用旧状态副本时比较选择、进度、领取和 nonce。

### 维护者人工门槛

- `/bounty board`、custom GUI、legacy menu、Manual 和 Editor。
- 七类 stable 任务逐项完成；collect/craft 继续只按 experimental 验证。
- reload 不重抽、对应周期 reroll、新周期、reset、重复领取和背包满掉落。
- schema v3/v2/legacy、有效/无效 Editor 保存、rollback、非 OP/非 creative 与伪造 payload。
- 1.21.11 client + dedicated server 的 join/reconnect/restart；多人独立状态矩阵。

## 7. 启动条件与停止条件

启动条件：维护者明确批准在当前 `mc/1.21.11` 上开始 Yarn → Mojang mappings，并确认是否先等待本轮人工回归结果。

以下情况应停止局部实现并记录：

- mappings 转换要求改变 schema、NBT、任务 ID 或网络协议；
- Gradle/Loom 只能通过引入 26.x 构建模型才能继续；
- 目标源码语义不能与当前服务端权威行为等价表达；
- 发现与 mappings 无关的业务缺陷，需要单独决策和修复。

完成 mappings 迁移后仍停留在 Minecraft 1.21.11；不得自动创建 26.2 分支、push、tag 或发布。
