# Daily Bounty 发布检查清单

## Minecraft 26.2 / 1.0.2 formal GitHub release gate（2026-09-02）

- [x] `mc/26.2` 从精确基线 `707452a0b6747c206ce85b07b04846137fec0cd9` 创建并以普通 push 跟踪 `origin/mc/26.2`；无 merge/rebase/force push/tag。
- [x] Java 25、Minecraft 26.2、Loader 0.19.3、Fabric API `0.158.0+26.2`、Loom 1.17.13 和非 remap `jar` 构建已核验。
- [x] `compileJava`、`gametestClasses`、clean build、`verifyModJar` 通过；普通 `test` 为 `NO-SOURCE`。
- [x] ordinary JAR 唯一，文件名、主类和 `fabric.mod.json` 元数据通过。
- [x] 全新隔离 dedicated server 初始化、45/21 candidates、recipe load 与 clean shutdown 通过。
- [x] 1.21.11 世界副本完成 26.2 upgrade、legacy SavedData hash 保持、1 名玩家加载和 restart 保持。
- [x] 旧数据存在但无法验证/迁移时会阻断，不静默创建空状态；legacy 原文件保留。
- [x] 26.2 Client GameTest workflow 已准备，`gametestClasses` 本地通过。
- [x] Cloud Client Smoke：GitHub Actions `Build` run `33489619738` 在提交 `61dd4c7eb22cf7bdc6c9a89ac18a8d58df9a4ef4` 上 `success`；Build/JAR Verify/Client Start/World/Render/Screenshot/Clean Exit 全部 PASS，截图 artifact 已人工核验为 VALID。
- [x] Maintainer Client Manual Validation：启动、世界、七种稳定任务、GUI/Menu/Chat/Manual、Editor、daily/weekly、reload/reroll/reset 与 claim 主路径 PASS。
- [x] 匹配客户端远程连接 dedicated server 并完成实际交互。
- [x] 双玩家 A/B 同时在线的数据、任务、进度、完成与领取隔离 PASS；目标 admin reset/reroll 只影响预期玩家。
- [x] 公开 release metadata 与 26.2 release notes 已审查；发布操作已由维护者明确授权。
- [x] Final documentation commit `45f014b61c811fcbe425571688653803ffd224d1` 后的 clean build、`verifyModJar`、唯一 ordinary JAR、metadata 与 SHA-256 PASS。
- [x] Final GitHub Actions run `33623385394` 精确对应 final release commit，Build/JAR Verify/Client Smoke 均为 success。
- [x] annotated tag `v1.0.2-mc26.2` 指向 final release commit 并已普通 push；远端 peeled target 已核验。
- [x] 正式 GitHub Release 只包含 `daily-bounty-1.0.2-fabric-mc26.2.jar`，下载回验 size/SHA-256/metadata 及 `fc /b` 均 PASS。
- [ ] NOT RUN：20+/50+ 玩家规模、长时间压力及大型 Mod 注册表性能基准；不得写成 PASS。

当前结论为 **ACTIVE / RELEASED**。GitHub Release：<https://github.com/chiwa050206/daily-bounty/releases/tag/v1.0.2-mc26.2>。CurseForge 与 MC 百科仍为 `PENDING`。

## Minecraft 1.21.7 / 1.0.2 Release Candidate gate（2026-08-29）

- [x] canonical `mc/1.21.7` 基线、ahead 提交和 Git provenance 已确认。
- [x] Minecraft 1.21.7 clean build 与严格 `verifyModJar` 通过。
- [x] 全新 schema v3 为 45/21 candidates、6/3 selections、3 profiles、14 root pools。
- [x] 七种稳定任务端到端由项目维护者人工确认通过。
- [x] custom GUI、history regression、legacy menu、chat fallback 与 Manual 由项目维护者人工确认通过。
- [x] Editor CRUD、selectors、reward pools、recoverable save、rapid backup 与 restart 由项目维护者人工确认通过。
- [x] v3、v2、legacy 与 reward resolution 验收通过；v2/legacy 隔离启动未改写原配置。
- [x] dedicated server 单玩家 JOIN/reconnect、Manual/GUI、状态交互、正常停服与 restart 通过。
- [x] post-fix 日志无新的 Daily Bounty ERROR；recipe P1 已独立修复并回归。
- [x] `daily_bounty.dat` 存在且 v3 世界重启后可读取，未发生数据损坏。
- [ ] UNVERIFIED: 双客户端同时在线的数据隔离和 leaderboard 尚无本轮证据。
- [ ] UNVERIFIED: 双玩家条件下的目标 admin reset/reroll 尚无本轮证据。
- [x] RC 文档、最终 artifact、SHA-256、branch/ahead 和 GO/NO-GO 已要求在最终报告中给出。

以下条目保留 1.0.1 的旧双版本发布矩阵；统计 checked/total 时与上面的 1.21.7 RC gate 一并计算，但未勾选旧发布上传项不代表 1.21.7 RC 回归失败。

本轮更新后清单统计：**36 / 126 checked**。

## 双版本构建与验收

- [x] 使用 Java 21。
- [x] Minecraft 1.21.1 执行 `.\gradlew.bat clean build` 成功。
- [x] Minecraft 1.21.1 执行 `.\gradlew.bat verifyModJar` 成功。
- [x] Minecraft 1.21.1 人工测试通过。
- [x] Minecraft 1.21.4 执行 `.\gradlew.bat clean build` 成功。
- [x] Minecraft 1.21.4 执行 `.\gradlew.bat verifyModJar` 成功。
- [x] Minecraft 1.21.4 人工测试通过。
- [x] `release-jars` 目录只包含普通 JAR，不包含 `sources.jar`。
- [ ] 上传前确认 `release-jars` 目录同时包含两个受支持版本的普通 JAR。

## JAR 内容

- [x] JAR 内包含 `fabric.mod.json`。
- [x] JAR 内包含 `com/example/dailybounty/DailyBountyMod.class`。
- [x] JAR 内的 `fabric.mod.json` 不包含 `${version}`。
- [x] 两个发布 JAR 内的 Mod 版本均为 `1.0.1`。
- [x] Mod ID 为 `daily_bounty`。

## 版本与依赖

- [x] 正式支持范围仅包含 Minecraft 1.21.1 与 1.21.4。
- [x] 1.21.1 JAR 的 Minecraft 依赖仅限 1.21.1。
- [x] 1.21.4 JAR 的 Minecraft 依赖仅限 1.21.4。
- [x] 正式运行使用 Java 21。
- [x] Fabric Loader 版本说明正确。
- [x] 1.21.1 Fabric API 构建版本为 `0.116.13+1.21.1`。
- [x] 1.21.4 Fabric API 构建版本为 `0.119.4+1.21.4`。
- [x] 客户端与服务端均使用 Minecraft 版本对应的 Daily Bounty JAR 与 Fabric API。

## 文档与测试

- [x] `README.md` 已更新。
- [x] `MANUAL_TEST.md` 已更新。
- [x] `CHANGELOG.md` 已更新。
- [x] `COMPATIBILITY_TESTING.md` 已更新。
- [ ] 新生成配置的 `schemaVersion` 为 3。
- [ ] 默认 `dailyPool` 为 45 个、`weeklyPool` 为 21 个。
- [ ] 默认包含 3 个 `rewardProfiles` 和 14 个根回退 `rewardPools`。
- [ ] 默认任务只引用 `minecraft:` 奖励物品，没有禁用的跳阶段物品。
- [ ] 游戏内每日按分类显示 6 个、每周显示 3 个。
- [ ] daily 槽位为战斗、采集、农业、钓鱼、探索、flex。
- [ ] weekly 槽位为长期 1 个、flex 2 个，不强制探索或挑战。
- [ ] 默认池不包含监守者、凋灵和蘑菇岛任务，但手动配置仍支持。
- [ ] 被动动物狩猎仅为 flex，不能占用固定 combat 槽。
- [ ] `modpack_support` 只有 weekly_challenge 可以提供最多 1 个钻石。
- [ ] `villager_trade`、challenge 和 board 分类完成真人测试。
- [ ] 声望和分类完成统计写入世界数据，重启后保持。
- [ ] `/bounty stats`、`/bounty rank`、`/bounty top` 与 OP `/bounty stats <player>` 正常。
- [ ] 声望只在成功 claim 后增加，失败、未领取及重复 claim 不增加。
- [ ] claimall 对每个成功任务分别累计统计并正确汇总声望。
- [ ] schema v2 与 legacy fixed 领取任务时同样获得声望并推断分类。
- [ ] reload 与 reroll 不清除历史声望；reset 按既有全部重置语义清除统计。
- [ ] `/bounty history [page]` 和 OP `/bounty history <player> [page]` 可用。
- [ ] claim 与 claimall 仅为成功领取任务写入历史，重复领取不写入。
- [ ] 每名玩家历史始终限制为最新 50 条，分页每页 8 条。
- [ ] 历史随世界数据重启保存，reload 与 reroll 不清除，reset 会清空。
- [ ] schema v2 与 legacy fixed 的成功领取同样写入历史并正确推断分类。
- [ ] `/bounty notify`、`on`、`off`、`status` 均可用，旧存档默认开启。
- [ ] 登录摘要每次登录最多发送一次，关闭提醒后不发送。
- [ ] 可领取奖励提醒至少有 10 分钟玩家级冷却，claimall 后停止。
- [ ] daily / weekly 刷新提醒每名玩家每周期只发送一次，同时刷新会合并。
- [ ] reload 与 reroll 不会误触发周期刷新提醒或清除提醒开关。
- [ ] board 与 stats 显示提醒状态，reset 恢复默认开启并清除通知记录。
- [ ] `/bounty gui` 可打开新的轻量自定义悬赏面板。
- [ ] 悬赏手册右键默认打开新的自定义悬赏面板。
- [ ] `/bounty menu` 可打开旧 6 行箱子式菜单 fallback。
- [ ] 总览、daily、weekly、详情、可领取、未完成、stats、history、notify、help 页面均可用。
- [ ] 新 GUI 的 claim、claimall、submit_item、notify 开关复用现有逻辑且状态同步。
- [ ] 新 GUI 不是背包容器，点击、关闭、死亡、断线和切维度不会影响玩家物品。
- [ ] 自定义 GUI 在常见分辨率和 GUI scale 2/3/4 下无明显模糊。
- [ ] GUI 纹理 `.mcmeta` 已设置 `blur=false` 并打包进 JAR。
- [ ] 文字未被非整数缩放，任务标题、中文目标、导航和奖励摘要清晰。
- [ ] 旧箱子 fallback 的展示物品仍不能普通拿取、shift-click、数字键换位、拖拽、丢弃或克隆。
- [ ] reload、reroll、reset 后新 GUI 刷新或重新打开可读取最新状态，不崩溃或引用失效任务。
- [ ] schema v3、schema v2、legacy fixed、rewardProfile、rewardPool 和 direct rewards 均兼容 GUI。
- [ ] 客户端与服务端安装相同 Daily Bounty 版本后，自定义 GUI 纹理、旧箱子 fallback 与自定义物品均正常同步。
- [ ] `daily_bounty:bounty_manual` 已注册，最大堆叠为 1，并出现在工具物品栏。
- [ ] `bounty_manual.png` 与物品 model 已打包，游戏内无缺失贴图。
- [ ] 手册配方正确消耗纸 ×3、皮革 ×2、绿宝石 ×1、铁锭 ×2。
- [ ] 主手与副手右键均打开新的自定义悬赏面板，手册不消耗或复制。
- [ ] 首次发放每玩家每世界最多一次，已有物品不重复，背包满时安全掉落。
- [ ] `/bounty givebook` 权限与给予行为正常，reset 后可重新测试首发。
- [ ] `daily_bounty:bounty_editor` 已注册，最大堆叠为 1，不在创造物品栏、无配方、不自动发放。
- [ ] `/bounty giveeditor` 需要执行者为创造模式 + 权限等级 2，生存模式 OP 不会获得编辑器。
- [ ] `/bounty giveeditor <player>` 需要目标玩家处于创造模式；执行者为玩家时也必须处于创造模式，控制台只能给予创造模式目标。
- [ ] 非创造模式或非权限等级 2 玩家通过原版 `/give` 等方式获得 `daily_bounty:bounty_editor` 后会被自动移除，并收到友好提示。
- [ ] 悬赏编辑器只有创造模式 + 权限等级 2 可持有和右键打开，非授权玩家会收到友好提示。
- [ ] 编辑器 GUI 独立于普通 `/bounty gui`，schema v3 下可查看 dailyPool / weeklyPool。
- [ ] 悬赏编辑器所有页面在 GUI scale 2/3/4/Auto 和较小窗口下无文本/按钮重叠，内容不被底部按钮栏遮挡，滚动列表最后一项可见，输入框点击位置与显示位置一致。
- [ ] 编辑器界面字段已中文化，任务类型/分类列表显示中文；`type` / `category` 输入框和 `tasks.json` 仍保存英文机器 ID。
- [ ] 编辑器任务类型选择器可打开、滚动/选择并写回英文机器值，不把中文写入 `tasks.json`。
- [ ] 编辑器任务分类选择器可打开、滚动/选择并写回英文机器值，不把中文写入 `tasks.json`。
- [ ] 编辑器目标ID选择器会根据 `type` 自动打开实体、方块、物品、群系、作物、钓鱼或交易选择器，并只写回机器 ID。
- [ ] 实体、方块、物品选择器读取当前注册表并支持其它 Mod；群系选择器读取服务端动态 biome registry 并支持数据包/世界生成 Mod 群系。
- [ ] harvest_crop 默认显示稳定支持作物，切换全部方块时显示不稳定 warning；fishing 第一版只稳定支持 `#minecraft:fishes`，villager_trade 第一版只稳定支持 `any`。
- [ ] 手动输入未知 target 仍允许保存尝试，服务端只产生 warning；空 target 仍拒绝。
- [ ] 编辑器 rewardPool 选择器显示当前配置已有奖励池和奖励预览，选择后写回 rewardPool ID；不存在的 rewardPool 会显示警告且不崩溃。
- [ ] 新增或编辑 rewardPool 保存到临时状态后，奖励池管理页立刻显示最新摘要，任务编辑页“选择奖励池”立刻可选；保存配置前 `tasks.json` 不变化。
- [ ] 编辑器“奖励池管理”可显示 root rewardPools 与当前 active rewardProfile rewardPools，并清楚区分来源、当前生效和被当前档位覆盖。
- [ ] 编辑器可新建、编辑、删除 root rewardPool；保存配置后 `tasks.json` 的根 `rewardPools` 正确变化。
- [ ] 编辑器可新建、编辑、删除当前 active rewardProfile rewardPool；保存配置后只更新 `rewardProfiles[active].rewardPools`，其它 profile 原样保留。
- [ ] 编辑器物品选择器可搜索并选择当前注册表物品，包括其它 Mod 的物品；保存后只写物品 ID，不写显示名。
- [ ] 新建 rewardPool 可添加 item 和 xp 奖励；XP 数量输入框、快捷值和已有 XP 奖励编辑均正常，保存后 amount 为正整数。
- [ ] “删除未引用奖励池”“清空根奖励池”“清空当前档位奖励池”都有确认页，显示删除数量、引用数量和 ID 预览。
- [ ] 任务编辑页“选择奖励池”能选择新建 pool，完成领取后正常发放物品和经验。
- [ ] 编辑器可新增、修改、删除任务，删除前有确认页，保存前只是临时状态。
- [ ] 每日任务池和每周任务池均支持“清空任务池”，清空前有确认页，确认后只修改临时状态，保存前不写入文件。
- [ ] 清空 dailyPool 不影响 weeklyPool；清空 weeklyPool 不影响 dailyPool。
- [ ] 编辑器保存前校验 id、type、category、target、amount、reputation，并对缺失 rewardPool 给出 warning。
- [ ] 保存配置前会自动备份 `tasks.json` 到 `config/daily_bounty/backups/`。
- [ ] 保存成功后自动 reload，并执行 selected taskIds repair；被删除或被清空池移除的当前周期 progress/completed/claimed 状态被清理。
- [ ] 任务池为空时 `/bounty daily`、`/bounty weekly`、普通 `/bounty gui` 和悬赏手册安全显示无任务或少显示，不崩溃。
- [ ] 保存失败不会覆盖原文件。
- [ ] schema v2 与 legacy fixed 在编辑器中只读提示，不会自动迁移或破坏读取兼容。
- [ ] GUI 列表和详情优先显示中文目标、分类与任务类型，taskId 保留但降级显示。
- [ ] 退出重进、重启和 `/bounty reload` 不会重抽当前任务。
- [ ] `/bounty mode` 显示 schema、rewardProfile、槽位和候选统计，未提供 mode set。
- [ ] schema v2 配置仍使用旧 kill/mine 配额选择器。
- [ ] 无 `schemaVersion` 的旧 `daily` / `weekly` 配置仍可加载。
- [ ] 已有 `tasks.json` 不会自动升级或改写。
- [ ] 已完成单人核心测试记录。
- [ ] 已保留 Mojang/Microsoft 非官方产品免责声明。

## 发布文件

只发布：

```text
daily-bounty-1.0.1-fabric-mc1.21.1.jar
daily-bounty-1.0.1-fabric-mc1.21.4.jar
```

不要发布：

```text
daily-bounty-1.0.1-sources.jar
任何其它 *-sources.jar
```
