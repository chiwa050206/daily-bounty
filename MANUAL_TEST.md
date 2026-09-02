# Daily Bounty 真人游戏内测试与验收记录

本清单验收服务端稳定功能：击杀、挖掘、成熟作物收获、主动上交物品、钓鱼、群系探索、奖励、领取、防重复领取、重启保存和配置重载。`collect_item`、`craft_item` 为 experimental，不是本轮必测项。

## 2026-08-29 Minecraft 1.21.7 Release Candidate 验收记录

测试人员：Codex（构建、dedicated server、配置、日志、持久化）与项目维护者（全部需要客户端的游戏内功能）。

环境：Minecraft 1.21.7，Fabric Loader 0.19.3，Fabric API 0.129.0+1.21.7，Daily Bounty 1.0.1，Microsoft OpenJDK 25.0.3 启动且 Java release 21 目标。

证据规则：维护者于 2026-08-29 明确确认“有关需要启动客户端实现的功能都无问题”；下列客户端项目据此记为人工通过。Codex 没有把源码存在或 harness 通过替代人工结果。

### 环境与七种稳定任务

- [x] 全新 dedicated server 自动生成 schema v3，45 daily / 21 weekly candidates，选择 6/3，3 个 rewardProfiles，14 个 root pools。
- [ ] UNVERIFIED: 本轮未单独建立 integrated-server 世界；客户端人工结论未说明使用 integrated server。
- [x] dedicated server 使用匹配 1.21.7 Fabric 客户端完成 JOIN、reconnect、Manual、GUI、board 与单玩家状态交互。
- [x] `kill_entity`：精确目标、玩家有效击杀、完成、claim、奖励、声望、历史和重启链路由维护者人工通过。
- [x] `mine_block`：目标/非目标、完成、claim、奖励与重启链路由维护者人工通过。
- [x] `harvest_crop`：成熟/未成熟小麦、其它根茎作物、瓜类或甘蔗/竹子边界由维护者人工通过。
- [x] `submit_item`：命令/GUI、partial/full、不足、扣除、submitall 和无凭空进度由维护者人工通过。
- [x] `fishing`：真实鱼获、Stats 增量、relogin/reset baseline 与非钓鱼不推进由维护者人工通过。
- [x] `explore_biome`：目标/非目标、amount > 1 当前语义与维度隔离由维护者人工通过。
- [x] `villager_trade`：`any`、有效交易、baseline 与非交易不推进由维护者人工通过。

### 生命周期、GUI、Manual 与 Editor

- [x] 同周期 relog、server restart 与 `/bounty reload` 保持选择和进度。
- [x] daily/weekly/all reroll 的周期隔离、nonce 和重启持久化由维护者人工通过。
- [x] `/bounty reset <player>` 的成长、历史、nonce、notify、welcome/manual 与当前任务重建由维护者人工通过。
- [x] daily refresh 与 weekly refresh 只清对应周期，长期状态保留。
- [x] custom GUI 的 Overview、Daily、Weekly、Detail、Claimable、Todo、Stats、History、Notify、Help 全页面及刷新通过。
- [x] custom GUI 的 claim、claim all、submit、notify on/off 和服务端状态同步通过。
- [x] history 0/1/5/6/10+ 条真实 GUI 分页回归由维护者人工通过。
- [x] 小窗口、GUI scale、滚动、长标题、中文和奖励摘要由维护者人工通过。
- [x] legacy 9x6 menu 展示/按钮及普通点击、数字键、拖拽、双击保护通过；维护者确认完整客户端矩阵无问题。
- [x] `/bounty board` 实际输出 6 daily + 3 weekly、分类、状态、详情、claimall 与 notify 状态。
- [x] Manual 首发一本、reconnect 防重复、已有一本防重复、右键 GUI、reset 后行为由维护者人工通过。
- [x] Manual 工作台配方在修复后加载为 1408 recipes，维护者确认实际制作正常。
- [x] Editor 权限矩阵、Task CRUD/clear、七类 selectors、root/profile reward pools、item/XP 与重启由维护者人工通过。
- [x] Editor 正常保存、invalid candidate 保持 live、rapid unique backups 与 restart 由维护者人工通过；服务端事务 harness 的六组故障注入证据继续有效。

### 兼容、持久化、多人和日志

- [x] schema v3 新安装、选择、任务链路、GUI/Editor 与 restart 通过。
- [x] schema v2 隔离 fixture 以 task-pool mode 加载 2 daily / 1 weekly，未自动改写；客户端链路由维护者人工通过。
- [x] legacy 无 schemaVersion fixture 以 fixed-task mode 加载 1 daily / 1 weekly，未自动改写；客户端链路由维护者人工通过。
- [x] direct rewards、active profile pool、root fallback 与 invalid reward 安全路径由维护者人工通过。
- [x] dedicated `world/data/daily_bounty.dat` 实际存在；正常停服/重启后仍可读取，744 bytes，SHA-256 `8C075AF7473A765E7AC72E34A4C7904935B72ECF581FD924B43C19CBFE4C04A6`。
- [x] dedicated 单玩家 JOIN、Manual、GUI、task/claim/submit、persistence、restart 与 reconnect 通过。
- [ ] UNVERIFIED: 未完成双客户端同时在线的数据隔离、leaderboard 与 A/B claim 互不影响。
- [ ] UNVERIFIED: 未以两名同时在线玩家验证 admin reset/reroll 只影响目标玩家。
- [x] 单玩家运行与多种 tracker 未见明显 TPS 卡顿或日志 spam；不宣称多人性能通过。
- [x] post-fix v3、有效 v2、legacy 最终日志无新增 Daily Bounty ERROR；offline-mode/JVM warning 为本地测试环境噪声。
- [x] 首轮发现的 1.21.7 Manual recipe P1 已以 `46e0dc0` 最小修复，clean build、verifyModJar 与数据包加载回归通过。

本轮更新后清单统计：**46 / 58 checked**。

## 已通过的单人测试项

当前 1.0.1 单人核心测试记录：

- [x] 游戏正常启动。
- [x] `/bounty` 基础指令可用。
- [x] 击杀进度正常。
- [x] 挖掘进度正常。
- [x] item / xp 奖励领取正常。
- [x] 重复领取被阻止。
- [x] 退出世界后重新进入，进度和领取状态保留。

## 1.0.1 双版本发布复测结果

| Minecraft | 测试 JAR | 结果 |
| --- | --- | --- |
| 1.21.1 | `daily-bounty-1.0.1-fabric-mc1.21.1.jar` | 人工测试通过 |
| 1.21.4 | `daily-bounty-1.0.1-fabric-mc1.21.4.jar` | 人工测试通过 |

- [x] daily 基于主世界 `timeOfDay` 在下一个世界日进入新周期。
- [x] weekly 基于主世界 `timeOfDay` 在默认 7 个世界日边界进入新周期。
- [x] 新周期只清理对应周期的 selected IDs、progress、completed、claimed 和 reroll nonce。
- [x] 新周期在存在合法替代任务时，任务列表至少变化一个 taskId。
- [x] `/bounty reload` 在同一周期内不重抽，显式 reroll 仍保持独立。
- [x] stats、rank、history 和 reputation 在周期刷新后保留。
- [x] `/bounty gui`、board、daily、weekly 和 progress 显示当前周期服务端状态。

后续复测可复制以下模板：

```text
测试日期：
测试人员：
Minecraft：
Java：
Fabric Loader：
Fabric API：
Daily Bounty：

[ ] 游戏启动
[ ] 基础指令
[ ] 聊天悬赏板
[ ] 击杀进度
[ ] 挖掘进度
[ ] harvest_crop 成熟判定
[ ] harvest_crop 甘蔗/竹子非根部判定
[ ] submit_item 单项与部分提交
[ ] submitall 批量提交
[ ] fishing 原版统计增量
[ ] fishing baseline / reload / reroll
[ ] explore_biome 五秒采样与精确匹配
[ ] villager_trade 统计与 baseline
[ ] schema v3 分类槽位
[ ] 三档 rewardProfile
[ ] weekly challenge
[ ] item 奖励
[ ] xp 奖励
[ ] 防重复领取
[ ] 重新进入世界后数据保留
[ ] 配置 reload
[ ] schema v3 默认配置
[ ] 每日 6 个、每周 3 个
[ ] 同周期任务选择保持不变
[ ] OP reroll daily / weekly / all
[ ] reroll 后选择与 nonce 持久化
[ ] rewardPool 多奖励
[ ] 旧固定配置兼容
[ ] info 显示任务详情和奖励
[ ] daily / weekly 显示任务状态
[ ] progress 显示可领取和已领取数量
[ ] claim 显示奖励明细
[ ] claimall 显示任务数和奖励汇总
[ ] 声望只在成功领取后增加
[ ] stats / rank / top
[ ] 声望与分类统计重启保存
[ ] history 单领、批量与分页
[ ] history 50 条上限与重启保存
[ ] notify 开关、登录摘要和刷新提醒
[ ] 可领取提醒 10 分钟冷却
[ ] 自定义面板 GUI 全页面与交互
[ ] 旧箱子式 GUI fallback 可用
[ ] bounty_manual 注册、贴图、配方与右键 GUI
[ ] bounty_manual 首次单次发放与 reset 重测
[ ] board 显示每日和每周分区
[ ] board 状态和点击按钮正确
[ ] 完成提示领取按钮
[ ] 旧固定配置下 board 可用
[ ] 首次进入提示只出现一次

备注：
```

## 测试环境

- Minecraft：1.21.1 与 1.21.4 独立测试
- Java：建议 Java 21
- Fabric Loader：项目验收版本为 0.19.3
- Fabric API：1.21.1 使用 `0.116.13+1.21.1`；1.21.4 使用 `0.119.4+1.21.4`
- Daily Bounty：1.0.1
- 独立服务器：服务端和加入的客户端都需要安装相同版本的 Daily Bounty 与 Fabric API，以同步自定义悬赏手册物品和贴图。
- 本项目开发测试：`runServer` 和 `runClient` 会使用当前 Gradle/Fabric 开发环境，不需要手动复制 JAR。

## 启动测试

1. 在项目目录打开两个 PowerShell 窗口。
2. 第一个窗口启动服务端：

```powershell
.\gradlew.bat runServer
```

3. 等待日志出现：

```text
Done (...)! For help, type "help"
```

4. 第二个窗口启动客户端：

```powershell
.\gradlew.bat runClient
```

5. 客户端进入“多人游戏”，连接 `localhost`。如果开发服务器没有自动出现在列表中，使用“直接连接”并输入：

```text
localhost:25565
```

6. 首次启动后确认文件存在：

```text
run/config/daily_bounty/tasks.json
```

新生成配置应满足：

- `schemaVersion` 为 3。
- `mode` 为 `vanilla_balanced`。
- `dailyPool` 有 45 个候选。
- `weeklyPool` 有 21 个候选。
- 默认稳定任务类型包含 `kill_entity`、`mine_block`、`harvest_crop`、`submit_item`、`fishing`、`explore_biome` 和 `villager_trade`。
- 默认包含 3 个 `rewardProfiles` 和 14 个根回退 `rewardPools`。

## OP 权限准备

在服务端控制台输入以下命令，命令本身不要带 `/`：

```text
op <你的玩家名>
```

以下 Daily Bounty 指令需要权限等级 2：

```text
/bounty reload
/bounty reroll daily
/bounty reroll weekly
/bounty reroll all
/bounty stats <player>
/bounty history <player> [page]
/bounty reset <player>
/bounty debug
/bounty givebook
/bounty giveeditor
```

普通查看、进度和领取指令不需要 OP。

## 整合包作者悬赏编辑器测试

1. 非 OP 玩家执行 `/bounty giveeditor`，确认无权限。
2. 生存模式 OP 执行 `/bounty giveeditor`，确认失败并提示“悬赏编辑器只能给予创造模式管理员。”，不获得物品。
3. 创造模式 OP 执行 `/bounty giveeditor`，确认获得 1 个 `daily_bounty:bounty_editor`，背包满时安全掉落。
4. OP 执行 `/bounty giveeditor <生存模式玩家>`，确认失败并提示“目标玩家必须处于创造模式才能获得悬赏编辑器。”，目标不获得物品。
5. OP 执行 `/bounty giveeditor <创造模式玩家>`，确认能给予目标玩家。
6. 生存模式 OP 执行原版 `/give @s daily_bounty:bounty_editor`，确认即使短暂获得也会被自动移除，并提示“悬赏编辑器只能由创造模式管理员持有。”。
7. 创造模式非 OP 持有编辑器，确认不能保留或会被自动移除，且不能打开。
8. 创造模式 OP 切换到生存模式，确认背包中的编辑器被自动移除。
9. 确认悬赏编辑器不在创造模式物品栏、没有配方、不会自动发放。
10. 创造模式 + OP 右键编辑器，确认打开独立“悬赏编辑器”界面，不是普通 `/bounty gui`。
11. 首页确认显示配置路径、配置版本、模式、奖励档位、每日任务池数量、每周任务池数量和警告数量。
12. 打开每日任务列表，确认标题为“每日任务池”，任务类型/分类显示中文，例如“击杀实体 / 战斗 / minecraft:zombie”；每周任务列表同样可用。
13. 打开任务编辑页，确认字段显示为任务ID、任务标题、任务说明、任务类型、任务分类、目标ID、目标数量、奖励池ID、声望和直接奖励。
14. 确认输入框内真实值仍为 `kill_entity`、`combat`、`minecraft:zombie`、`daily_combat_basic` 这类机器 ID，保存后 `tasks.json` 不写入中文 type/category。
   - 在 GUI Scale 2、3、4、Auto 和较小窗口下逐页检查首页、任务列表、任务编辑页、删除/清空确认页、类型/分类/奖励池选择页、奖励池管理、奖励池编辑页、删除/批量删除奖励池确认页、物品选择页和目标选择页；确认文本、warning、空状态提示、输入框、滚动列表和底部按钮不重叠，滚动到底能看到最后一项，按钮不溢出右侧。
   - 点击“选择类型”，确认列表显示“击杀实体 kill_entity”“挖掘方块 mine_block”“上交物品 submit_item”等稳定类型；选择后回到编辑页，type 输入框仍是英文机器值。
   - 点击“选择分类”，确认列表显示“战斗 combat”“采集 / 挖掘 mining”“灵活 flex”等分类；选择后回到编辑页，category 输入框仍是英文机器值。
   - 点击“选择奖励池”，确认能看到当前配置已有 rewardPool ID 和奖励预览，例如“箭 ×8，经验 ×25”；选择后 rewardPool 输入框仍是 pool ID。
   - 手动填写不存在的 rewardPool，确认编辑页显示“奖励池不存在”警告但不崩溃。
   - 回到首页点击“奖励池管理”，确认列表显示 root rewardPools 与当前奖励档位 rewardPools，并分别标注来源、生效状态或“被当前档位覆盖”。
   - 点击“新增奖励池”，确认可选择“新建到根”或“新建到当前档位”；填写 `daily_mod_basic`，点击“选择物品”，从物品注册表中搜索并选择一个物品 ID；添加物品奖励和经验奖励后保存到临时状态。
   - 新增 rewardPool `daily_temp_visible_test`，添加 `minecraft:diamond ×1` 和经验 50，点击“保存到临时状态”后返回奖励池管理页，确认该 ID 立刻显示；进入任务编辑页点击“选择奖励池”，确认该 ID 立刻可选；未点击首页“保存配置”前确认 `tasks.json` 不变化。
   - 分别在“新建到根”和“新建到当前档位”下重复新增、编辑和删除 rewardPool，确认列表立刻刷新；同名池同时存在时当前奖励档位显示“当前生效”，根奖励池显示“被当前档位覆盖”。
   - 新增 rewardPool 时尝试空 ID、大写 ID 和带空格 ID，确认“保存到临时状态”失败并停留在编辑页，不返回列表伪装成功，原 `tasks.json` 不被覆盖。
   - 确认“添加经验”读取独立“经验数量”输入框，例如 50、100、300；+10、+50、+100、+500 快捷值可用。
   - 编辑已有 XP 奖励，确认可把数量改为 25、50、100、300，保存后 JSON 仍为 `{ "type": "xp", "amount": 数字 }`。
   - 编辑一个 root rewardPool 和一个当前奖励档位 rewardPool，删除一条奖励并重新添加物品或 XP；确认 root 修改写回根 `rewardPools`，当前档位修改写回 `rewardProfiles[active].rewardPools`。
   - 删除一个 root rewardPool，确认有删除确认页；取消不删除，确认后只影响临时状态。
   - 分别测试“删除未引用奖励池”“清空根奖励池”“清空当前档位奖励池”，确认都会进入确认页，显示删除数量、引用数量和 ID 预览；确认后只影响临时状态。
   - 在任务编辑页点击“选择奖励池”，确认刚新增的 `daily_mod_basic` 可以被选择；保存后 `tasks.json` 中写入 root `rewardPools.daily_mod_basic.rewards`，物品仍是 `modid:item_id` 或 `minecraft:diamond` 这类 ID。
   - 任务编辑页点击“选择目标”：`kill_entity` 打开实体选择器，搜索 `zombie` 并选择 `minecraft:zombie`；`mine_block` 打开方块选择器，搜索 `stone` 并选择 `minecraft:stone`；`submit_item` 打开物品选择器，搜索 `iron_ingot` 并选择 `minecraft:iron_ingot`；`explore_biome` 打开群系选择器，搜索 `forest` 并选择 `minecraft:forest`。确认 target 输入框写入机器 ID，不写中文显示名。
   - `harvest_crop` 打开作物选择器，默认显示稳定支持作物；选择 `minecraft:wheat` 后保存并测试成熟小麦进度。切换“全部方块”选择其它方块时确认显示“不一定稳定支持”warning，但 GUI 不崩溃。
   - `fishing` 打开固定目标选择器，选择 `#minecraft:fishes`；手动输入其它值时保存只产生 warning，不崩溃。`villager_trade` 打开固定目标选择器，选择 `any`；手动输入其它值时同样只 warning。
   - 安装含实体、方块、物品或世界生成群系的 Mod/数据包时，分别用 modid 搜索目标选择器，确认能看到对应注册 ID，并且保存到 `tasks.json` 的仍是 `modid:path` 机器 ID。
15. 新增一个 daily 任务，填写 id、title、description、type、category、target、amount、rewardPool、reputation，点击“保存到临时编辑状态”。
16. 编辑一个已有任务的标题、描述、target、amount、rewardPool 或 reputation，确认只进入临时状态，尚未写入文件。
17. 删除一个任务，确认先进入删除确认页；取消不会删除，确认后只从临时列表移除。
18. 在每日任务池点击“清空任务池”，确认进入确认页，显示目标为每日任务池、将删除任务数、保存前只是临时状态；取消后每日任务仍存在。
19. 再次清空每日任务池并确认，确认每日临时列表为空且每周任务池不受影响；未点击“保存配置”前 `tasks.json` 不应立即变化。
20. 对每周任务池重复清空确认流程，确认清空 weeklyPool 不影响 dailyPool。
21. 点击“保存配置”，确认 `config/daily_bounty/backups/` 下生成 `tasks_yyyyMMdd_HHmmss.json` 备份。
22. 保存成功后确认提示“配置已保存并重新加载。”，执行 `/bounty reload` 不应再报错。
23. 重新打开编辑器，确认新增、修改、删除或清空后的 dailyPool / weeklyPool 已从文件读取。
24. 清空任务池并保存后执行 `/bounty mode`，确认对应候选数量减少或为 0；`/bounty daily`、`/bounty weekly`、普通 `/bounty gui` 和悬赏手册不显示旧任务且不崩溃。
25. 若被清空池中包含当前已选任务，保存 reload 后确认旧 selected taskId、progress、completed、claimed 状态被清理，另一周期未删除任务状态尽量保留。
26. 尝试重复 id、空 target、非法 amount、非法 type/category、负 reputation，确认保存到临时状态或服务端保存会友好失败，不崩溃。
27. 配置 schema v2 或 legacy fixed 后打开编辑器，确认显示只读/不支持 schema v3 的提示，不自动升级配置。
28. 保存后回归 `/bounty gui`、悬赏手册右键和 `/bounty menu`，确认普通玩家 GUI 与 fallback 不受影响。
29. 完成并领取一个任务，确认 claim、claimall、submit_item、notify、history 逻辑不受编辑器影响。
30. 客户端尝试在失去 OP 或切换生存后保存，确认服务端拒绝网络请求。

## 基础指令测试

进入服务器后依次执行：

```text
/bounty
/bounty gui
/bounty menu
/bounty board
/bounty list
/bounty daily
/bounty weekly
/bounty progress
/bounty stats
/bounty rank
/bounty top
/bounty history
/bounty notify status
/bounty mode
```

检查项：

- 指令均可执行且没有红色异常。
- schema v3 每日显示 6 个任务：战斗、采集、农业、钓鱼、探索各 1 个及 flex 1 个。
- schema v3 每周显示 3 个任务：长期 1 个、flex 2 个；不强制探索或挑战。
- 初始进度为 0，状态不是“已领取”。
- `/bounty mode` 显示 schema 3、`vanilla_balanced`、6/3、“v3 分类任务池”、槽位与有效候选数量。
- 新玩家 `/bounty stats` 和 `/bounty rank` 显示 0 声望及“新手悬赏者”。
- `/bounty board` 顶部显示当前等级和声望。

## 悬赏声望、统计与排行测试

1. 新玩家执行 `/bounty stats`，确认总声望、总完成数及各分类计数均为 0。
2. 完成一个每日任务但暂不领取，确认 `/bounty stats` 的声望和历史完成数不增加。
3. 执行 `/bounty info <taskId>`，确认显示该任务领取后获得的声望。
4. 领取每日任务，确认奖励成功、声望 +10，daily、TotalCompleted 和对应分类各 +1。
5. 再次领取同一任务，确认被拒绝且声望、完成数不重复增加。
6. 领取普通 weekly、`long_term` weekly、`challenge` weekly，分别确认默认 +35、+45、+75；challenge 同时增加挑战统计。
7. 临时为测试任务配置非负 `"reputation": 20`，reload 后领取，确认优先获得 +20；负数应告警并回退默认规则。
8. 准备多个可领取任务后执行 `/bounty claimall`，确认每项分别计数，并显示本次声望总和与当前声望。
9. 执行 `/bounty stats`，核对等级、下一等级差距、总/daily/weekly/challenge 完成数、11 个分类、最常分类及当前日周汇总。
10. 执行 `/bounty rank`，确认显示当前等级、当前声望、下一等级差距，并说明声望来自领取悬赏奖励；达到 3000 后显示最高等级。
11. 使用至少两名玩家领取不同数量任务，执行 `/bounty top`，确认最多 10 人，依次按声望、完成数、玩家名排序。
12. OP 执行 `/bounty stats <在线玩家>` 可查看目标统计；非 OP 不可使用该参数，离线玩家无需支持。
13. 执行 `/bounty reroll daily|weekly|all` 和 `/bounty reload`，确认历史声望与统计不变。
14. 正常 `stop` 后重启服务端，确认声望、分类统计、最近玩家名和排行保留。
15. 在 schema v2 与 legacy fixed 配置中分别成功 claim，确认同样获得默认声望并按缺失 category 的 type 推断分类。
16. 执行 `/bounty reset <player>`，确认沿用“全部悬赏数据重置”语义，声望与统计一并归零。

## 悬赏领取历史测试

1. 新玩家执行 `/bounty history`，确认显示“暂无悬赏领取记录”。
2. 完成任务但不领取，再次查看 history，确认没有产生记录。
3. 成功执行一次 `/bounty claim <taskId>`，确认新增一条记录，时间、日/周、中文分类、标题、声望和奖励摘要正确。
4. 准备多个可领取任务并执行 `/bounty claimall`，确认每个成功领取的任务分别新增一条记录。
5. 重复 claim 已领取任务，确认失败且历史条数不增加。
6. 累积超过 8 条后测试 `/bounty history`、`/bounty history 2` 和越界页码，确认分页、页码和下一页提示正确。
7. 累积超过 50 条后确认只保留最新 50 条，最旧记录已删除。
8. 执行 `/bounty reload`，确认历史不变。
9. 执行 `/bounty reroll daily|weekly|all`，确认历史不变。
10. 正常 `stop` 并重启服务端，确认历史仍可读取且顺序不变。
11. 执行 `/bounty reset <player>`，确认该玩家历史、声望和统计一起清空。
12. 使用 schema v2 配置领取任务，确认写入历史并按 type 推断缺失分类。
13. 使用 legacy fixed 配置领取任务，确认同样写入历史。
14. OP 执行 `/bounty history <在线玩家>` 和 `/bounty history <在线玩家> <page>`，确认显示目标玩家记录。
15. 非 OP 尝试查看其他玩家历史，确认无权限；纯数字参数应作为自己的页码解析。
16. 执行 `/bounty stats`，确认底部提示输入 `/bounty history` 查看最近记录。

## 悬赏公告与提醒测试

1. 新玩家执行 `/bounty notify` 和 `/bounty notify status`，确认默认显示开启及可用子命令。
2. 执行 `/bounty notify off`，退出重进，确认不发送延迟登录摘要；等待测试冷却期间也不发送可领取提醒。
3. 执行 `/bounty notify on`，退出重进，确认约 3 秒后只发送一次登录摘要。
4. 核对摘要中的等级、声望、今日完成数、每周完成数和可领取数量。
5. 完成任务后确认只出现原有 `[领取奖励]`，不会立刻追加全局 `[领取全部]` 提醒。
6. 保留至少一个可领取任务，等待至少 10 分钟，确认出现一条带 `[领取全部]` ClickEvent 的短提醒。
7. 悬停 `[领取全部]`，确认显示“领取所有已完成悬赏奖励”和 `/bounty claimall`；点击后正确领取。
8. claim 或 claimall 清空可领取任务后，继续等待确认不再提醒。
9. 让 daily 周期在玩家在线时变化，确认只提示一次新的每日悬赏。
10. 让 weekly 周期变化，确认只提示一次新的每周悬赏；日周同时变化时应合并为一条。
11. 周期提醒后退出重进，确认相同周期不重复提示。
12. 执行 `/bounty reload`，确认不产生刷新提醒，且开关和可领取冷却保持。
13. 执行 `/bounty reroll daily|weekly|all`，确认只有原有 reroll 提示，不产生周期刷新提醒。
14. 检查 `/bounty board` 显示“提醒：开启/关闭”，`/bounty stats` 显示状态和对应开关命令。
15. 重启服务端，确认 notify 开关、已通知周期 key 和冷却仍保留。
16. 执行 `/bounty reset <player>`，确认提醒恢复默认开启，周期通知记录和冷却被清除。
17. 分别在 schema v2 与 legacy fixed 配置中测试 notify、登录摘要和可领取提醒。

## 自定义悬赏面板 GUI 测试

1. 普通玩家执行 `/bounty gui`，确认打开深木色 / 皮革棕风格的自定义悬赏面板，而不是 6 行箱子容器。
2. 右键 `daily_bounty:bounty_manual`，确认同样打开新的自定义面板。
3. 执行 `/bounty menu`，确认打开旧 6 行箱子式菜单 fallback。
4. 逐一点击左侧导航：总览、每日任务、每周任务、可领取、未完成、统计、历史、提醒、帮助。
5. schema v3 下确认 daily 页面显示当前 6 个任务，weekly 页面显示当前 3 个任务。
6. 核对任务卡片：标题、中文目标、中文分类、中文类型、状态、进度、声望、奖励摘要均清晰显示，taskId 不抢主视觉。
7. 左键任务卡片打开详情，核对标题、中文目标、描述、周期、分类、类型、target、taskId、状态、进度、声望、奖励、rewardProfile/rewardPool/direct rewards 标识。
8. 可领取任务在列表或详情中点击“领取”，确认奖励、声望、统计、历史及状态同步，不能重复领取。
9. 准备多个可领取任务，测试“可领取”页和底部“领取全部”。
10. 打开未完成的 `submit_item` 详情，点击“提交物品”，确认只扣目标物品并立即刷新进度。
11. 检查未完成页面只显示进行中任务；已完成未领取任务应出现在“可领取”页。
12. 检查统计页面等级、声望、下一等级、总完成数和最常完成分类；更多细节提示仍可用 `/bounty stats`。
13. 检查历史页面最近记录、上一页/下一页和空历史友好提示。
14. 在提醒页面点击开启/关闭，确认复用 `/bounty notify` 玩家设置并刷新当前状态。
15. 逐页测试返回、刷新和关闭；关闭后不影响玩家背包。
16. 在面板打开期间执行 reload、reroll、reset，再点击刷新或重新打开，确认状态更新且失效详情不会崩溃。
17. 分别使用 schema v2 和 legacy fixed 配置测试任务显示、详情、领取、直接 rewards 和 rewardPool。
18. 使用安装相同 Daily Bounty JAR 的客户端连接独立服务器，确认自定义面板纹理、按钮和图标正常显示，无紫黑缺失贴图。
19. 完成 GUI 操作后复核 `/bounty stats`、`history`、`board`、`notify`，确认底层状态一致。
20. 在旧 `/bounty menu` 中回归原箱子菜单：页面、领取、提交、提醒和防取走/复制/吞物仍正常。
21. 分别在 1280x720、1600x900、1920x1080 下打开新 GUI，确认背景、按钮、导航和任务文字清晰。
22. 分别设置 Minecraft GUI scale 为 2、3、4，确认中文目标、任务标题、导航栏、奖励摘要不模糊。
23. 对比主界面文字与 tooltip，确认两者清晰度一致，没有主界面文字被缩放发糊的问题。
24. 使用较小窗口打开 GUI，确认不溢出屏幕、不因整体缩放糊成一片；如空间不足，以内容紧凑为准。

## 悬赏手册物品测试

1. 在创造模式工具物品栏或 `/give @s daily_bounty:bounty_manual` 中取得手册，确认注册 ID 正确。
2. 检查物品显示名为“悬赏手册 / Bounty Manual”，图标显示棕色手册、金色包角和青绿色徽记，无紫黑缺失贴图。
3. 检查五行说明文字、中文用途和英文 `Right-click to open Bounty Menu`。
4. 在工作台按纸 ×3、皮革 ×2、绿宝石 ×1、铁锭 ×2 的配方合成，确认输出一本且最大堆叠为 1。
5. 分别在主手和副手持有手册并对空气右键，确认打开新的自定义悬赏面板。
6. 右键后确认手册不消耗、不复制；对可交互方块右键时确认原版交互行为合理。
7. 新玩家第一次进入世界时确认自动获得一本，退出重进不再自动发放。
8. 首次记录尚未建立但背包已有手册时进入，确认不会重复给予。
9. 填满背包后触发首次发放，确认手册安全掉落脚下且只发一次。
10. OP 执行 `/bounty givebook`，确认给予执行者一本；非 OP 无权限。
11. 执行 `/bounty reset <player>` 后重新进入，确认可重新测试首次发放。
12. 检查 daily、weekly 列表和详情的首行是中文“目标”，其次显示中文分类和任务类型，taskId 位于较低优先级。
13. 分别在 schema v3、schema v2 和 legacy fixed 下使用手册打开新 GUI。
14. reload、reroll、reset 后再次右键手册，确认 GUI 显示当前状态且领取、提交、历史分页和提醒逻辑正常。
15. 在客户端与服务端均安装相同 JAR，确认自定义物品 registry、模型和贴图同步正常。

## 聊天悬赏板测试

`/bounty board` 是服务端发送的聊天栏悬赏板，不是真正 GUI，不需要额外客户端界面或网络协议。

1. 执行 `/bounty board`，确认显示“每日悬赏板”和“每周悬赏”两个分区。
2. 确认每日和每周汇总分别显示“完成 x/总数，可领取 y”。
3. 确认每个当前任务显示状态、标题、`current/amount` 和 `[详情]`：
   - 未完成显示“进行中”。
   - 已完成且未领取显示“可领取”。
   - 已领取显示“已领取”。
4. 将鼠标停在 `[详情]` 上，确认显示“点击查看任务详情”和完整 `/bounty info <taskId>`；点击后应打开对应任务详情。
5. 完成一个任务并重新执行 `/bounty board`，确认状态由“进行中”变为“可领取”，且出现 `[领取]`。
6. 将鼠标停在 `[领取]` 上，确认显示“点击领取该任务奖励”和完整 `/bounty claim <taskId>`；点击后应成功领取。
7. 领取后重新执行 `/bounty board`，确认状态变为“已领取”，且不再显示 `[领取]`。
8. 准备至少一个可领取任务，点击底部 `[领取全部]`，确认执行 `/bounty claimall` 并正确发放全部可领取奖励。
9. 确认底部显示手动命令 `/bounty claimall`，以及重新输入 `/bounty board` 刷新状态快照的提示。
10. 临时配置空的 daily 或 weekly 数组进行兼容测试时，对应分区应显示友好的“当前没有可显示的任务”，不得报错。

## 任务完成领取按钮测试

1. 完成一个 `kill_entity` 任务，确认完成提示只出现一次，并包含绿色 `[领取奖励]`。
2. 完成一个 `mine_block` 任务，确认出现相同按钮。
3. 完成一个 `harvest_crop` 任务，确认出现相同按钮。
4. 完成一个 `submit_item` 任务，确认出现相同按钮；也使用 `/bounty submitall` 完成任务复测一次。
5. 完成一个 `fishing` 任务，确认出现相同按钮。
6. 悬停 `[领取奖励]`，确认显示“点击领取该任务奖励”和完整 `/bounty claim <taskId>`；点击后奖励应成功发放。
7. 确认完成提示正文仍显示完整手动命令；需要时手动输入该命令也能领取。
8. 领取后再次点击原按钮或输入 claim，确认不能重复领取。
9. 对已经完成或领取的任务继续触发同类型事件，确认完成提示不会反复刷屏。
10. 切换到旧固定任务模式完成任务，确认按钮和直接 rewards/rewardPool 领取均正常。

## 玩家可见体验测试

1. 从 `/bounty daily` 中复制一个当前 taskId，执行：

```text
/bounty info <taskId>
```

2. 确认显示标题、taskId、每日/每周、任务类型、target、进度、状态和全部奖励。
3. 输入一个候选池中存在但本周期未选中的 taskId，应提示“当前周期没有这个任务”。
4. 检查 `/bounty daily` 与 `/bounty weekly`：
   - 每个任务只占一行。
   - 显示进度和“进行中 / 可领取 / 已领取”。
   - 可领取任务显示 `/bounty claim <taskId>`。
5. 检查 `/bounty progress`：
   - 分开显示每日和每周。
   - 显示可领取数量和已领取数量。
   - 有可领取任务时提示 `/bounty claimall`。
6. 完成并领取单个任务，确认成功信息包含每项 item 和 XP 奖励。
7. 准备至少两个可领取任务后执行 `/bounty claimall`，确认：
   - 显示本次领取的任务数量。
   - 相同物品合并统计。
   - XP 合并统计。
8. 错误输入 `/bounty claimall <taskId>`，应显示：

```text
/bounty claimall 不需要任务 ID。
如果要领取单个任务，请使用 /bounty claim <taskId>。
```

9. 第一次进入一个新世界时应显示一次：

```text
[每日悬赏] 已启用。输入 /bounty daily 查看今日任务，输入 /bounty weekly 查看本周任务。
```

10. 退出并重新进入同一世界，确认欢迎提示不再出现。

## 击杀任务测试

1. 先执行 `/bounty daily`，选择当前列表中的一个击杀任务并记下 taskId、目标和数量。
2. 给自己武器：

```text
/give @s minecraft:diamond_sword
```

3. 根据目标召唤对应实体，例如：

```text
/summon minecraft:zombie ~3 ~ ~
```

4. 必须由玩家亲手攻击并击杀。不要使用 `/kill`，否则伤害来源不是玩家。
5. 每击杀几只后执行：

```text
/bounty progress
```

6. 重复召唤并亲手击杀，直到达到当前任务要求。
7. 检查进度逐步增加，并在 25%、50%、75% 附近出现低频进度提示。
8. 完成后聊天栏应显示实际任务标题和 taskId，例如：

```text
[每日悬赏] 任务完成：清理僵尸，输入 /bounty claim daily_kill_8_zombies 领取奖励。
```

## 挖掘任务测试

1. 先执行 `/bounty daily`，选择当前列表中的一个挖掘任务并记下 taskId、方块和数量。
2. 根据目标生成足够的测试方块，例如石头：

```text
/fill ~2 ~ ~2 ~9 ~ ~5 minecraft:stone
```

3. 给自己合适工具并切换生存模式：

```text
/give @s minecraft:diamond_pickaxe
/gamemode survival
```

4. 玩家亲手挖掘当前任务要求的方块。
5. 中途执行：

```text
/bounty progress
```

6. 确认对应 taskId 的进度增加。
7. 完成后聊天栏应提示任务完成和对应的领取指令。

## 成熟作物收获测试

默认抽取仍优先保证击杀和挖掘任务，农业任务只参与剩余 flex 位置。若当前周期没有抽到农业任务，请先备份 `tasks.json`，临时把 dailyPool 精简为 2 个 `kill_entity`、2 个 `mine_block` 和要测试的 1 个 `harvest_crop`，执行 `/bounty reload` 后用 `/bounty reset <player>` 重新生成测试任务。完成后恢复配置。

1. 为小麦准备 `type: "harvest_crop"`、`target: "minecraft:wheat"` 的当前任务。
2. 玩家成功破坏成熟小麦，确认每破坏一株进度增加 1。
3. 破坏未成熟小麦，确认进度不增加。
4. 分别测试成熟胡萝卜、土豆和甜菜根：
   - `minecraft:carrots`、`minecraft:potatoes` 的成熟 age 为 7。
   - `minecraft:beetroots` 的成熟 age 为 3。
   - 未成熟状态均不得增加进度。
5. 临时加入 `minecraft:pumpkin` 和 `minecraft:melon` 任务：
   - 破坏南瓜/西瓜果实应增加进度。
   - 破坏普通瓜茎或连接瓜茎不得增加进度。
6. 测试 `minecraft:sugar_cane`：
   - 破坏下方仍有甘蔗的非根部段应增加 1。
   - 直接破坏根部不得增加。
   - 随之掉落的上层段不得额外增加。
7. 按相同规则测试 `minecraft:bamboo`：只统计下方仍有竹子的被破坏段。
8. 使用爆炸、活塞或其他非玩家破坏方式移除目标方块，确认不增加进度。
9. 执行 `/bounty board`、`daily`、`progress` 和 `info <taskId>`，确认农业任务类型、状态和进度显示正确。
10. 完成任务并执行 `/bounty claim <taskId>`，确认固定 rewardPool 或直接 rewards 正常发放，不能重复领取。
11. 留下部分进度，执行 `/bounty reload`，确认当前任务和进度保留。
12. 退出重进，再正常 `stop` 并重启服务器，确认进度、完成和领取状态保留。

## 主动物品上交测试

上交任务同样只参与 daily flex 位置。若当前周期没有抽到，请备份 `tasks.json`，临时把 dailyPool 精简为 2 个 `kill_entity`、2 个 `mine_block` 和要测试的 1 个 `submit_item`，执行 `/bounty reload` 后使用 `/bounty reset <player>`。

1. 执行不存在的任务：

```text
/bounty submit missing_task
```

应提示当前周期任务不存在，不得扣除任何物品。

2. 对一个当前 `kill_entity`、`mine_block` 或 `harvest_crop` taskId 执行 submit，应提示该任务不能提交物品。
3. 对当前上交任务测试无效数量：

```text
/bounty submit <taskId> 0
/bounty submit <taskId> -1
```

均应提示数量必须大于 0。

4. 清空目标物品后执行 `/bounty submit <taskId>`，应提示背包没有目标物品，进度保持不变。
5. 给予少于任务需求的物品，例如：

```text
/give @s minecraft:rotten_flesh 10
/bounty submit daily_submit_32_rotten_flesh
```

确认只扣除实际拥有的 10 个腐肉，进度增加 10。

6. 再给予足够物品并使用显式数量：

```text
/give @s minecraft:rotten_flesh 32
/bounty submit daily_submit_32_rotten_flesh 5
```

确认只扣除 5 个且进度只增加 5。

7. 省略 amount 再次提交，确认最多扣除任务剩余需求，不会产生超额进度。
8. 完成时确认显示任务完成提示，并可通过 `/bounty claim <taskId>` 领取奖励。
9. 领取后再次执行 submit，应提示奖励已经领取，不能扣物品或重复领奖。
10. 准备多个未完成上交任务并执行 `/bounty submitall`：
    - 只处理 `submit_item`，其他任务进度不变。
    - 背包不足时允许部分提交。
    - 汇总显示完成任务数、提交物品和仍缺少物品的任务。
11. 在拾取、丢弃重捡、箱子转移或漏斗传输目标物品后，不执行 submit，确认任务进度完全不变。
12. 检查 `/bounty list`、`daily`、`weekly`、`progress` 和 `info <taskId>`：
    - 显示目标物品和 `/bounty submit <taskId>` 提示。
    - `/bounty info` 显示 `submit_item`、精确 target 和可用提交指令。
13. 留下部分提交进度后执行 `/bounty reload`、退出重进并正常重启服务端，确认进度保留。
14. 用旧固定任务配置分别测试 rewardPool 和任务内直接 rewards，确认 submit、完成及领取仍正常。

## 钓鱼任务测试

1. 使用全新默认配置确认 dailyPool 为 45、weeklyPool 为 21，并存在 `daily_fishing_3`、`daily_fishing_5`、`daily_fishing_6` 与 1 个 weekly fishing 候选。
2. 反复执行 `/bounty reroll daily` 并查看 `/bounty daily`，直到当前周期抽到 fishing 任务。
3. 执行 `/bounty info <taskId>`，确认显示：
   - 任务类型 `fishing`。
   - target 为 `#minecraft:fishes`。
   - description 明确写明通过钓鱼竿成功钓到鱼的次数。
4. 在生存模式正常使用钓鱼竿钓到鱼，等待最多约 1 秒，确认任务进度按原版 `FISH_CAUGHT` 增量增加。
5. 仅拾取地上的鱼、从箱子移动鱼、交易获得鱼或拾取其他玩家丢出的鱼，确认进度不增加。
6. 钓到宝藏或垃圾时确认进度不增加；第一版只统计属于 `#minecraft:fishes` 的钓鱼 loot。
7. 产生部分进度后执行 `/bounty reload`，等待一次采样，确认历史统计没有再次增加。
8. 退出并重新进入世界，等待一次采样，确认登录前的历史统计没有补算，部分进度保持不变。
9. 正常 `stop` 并重启服务器，确认任务进度保留，重启前的原版统计不重复计入。
10. 对 fishing 任务执行 `/bounty reroll daily` 后，确认新任务从 0 开始；下一次真实钓到鱼才增加进度。
11. 完成任务后确认可通过 `/bounty claim <taskId>` 领取奖励；领取后继续钓鱼不得改变该任务状态。
12. 检查 `/bounty board`、`daily`、`weekly`、`progress` 和 `info` 的状态、进度与领取按钮。
13. 在旧固定任务模式中配置 `type: "fishing"`、`target: "#minecraft:fishes"`，确认进度和直接 rewards/rewardPool 正常；不包含 fishing 的旧配置应完全不受影响。

## 群系探索任务测试

1. 使用全新默认配置确认 dailyPool 为 45、weeklyPool 为 21，并存在 `daily_explore_forest`，且 weekly exploration 为樱花树林和丛林。
2. 反复执行 `/bounty reroll daily` 并查看 `/bounty daily`，直到当前周期抽到 `explore_biome` 任务。
3. 执行 `/bounty info <taskId>`，确认类型为 `explore_biome`、target 为精确 biome ID，description 写明“前往指定群系”。
4. 前往目标群系并停留，确认最多约 5 秒内进度增加并完成 amount 为 1 的默认任务。
5. 站在非目标群系并等待超过 5 秒，确认进度不增加。
6. 完成后执行 `/bounty reload` 并继续停留，确认完成提示不会重复出现。
7. 退出并重新进入未完成任务所在世界，进入目标群系后确认仍可检测。
8. 执行 `/bounty reroll daily`，确认新抽到的探索任务从 0 开始；若玩家当时就在目标群系，下一次采样可正常完成。
9. 完成后确认聊天提示中的 `[领取奖励]` 按钮可以领取。
10. 领取后继续停留超过一次采样，确认状态不变且不能重复领取。
11. 检查 `/bounty board`、`daily`、`weekly`、`progress` 和 `info` 的状态、进度及 target 显示。
12. 在旧固定任务模式配置有效的 `explore_biome`，分别验证直接 rewards 和 rewardPool；不含该类型的旧配置应不受影响。
13. 临时配置不存在的 biome ID 并 reload，确认日志给出友好跳过提示，服务器不崩溃且无效任务不会进入当前候选。

## schema v3 分类、奖励档案与交易测试

1. 备份并删除旧 `tasks.json` 后启动，确认新安装生成 `schemaVersion: 3`，且旧文件不会被自动改写。
2. 新玩家或新周期确认 daily 显示 6 个、weekly 显示 3 个任务。
3. daily 分类应包含战斗、采集、农业、钓鱼、探索各 1 个以及 1 个 flex 补位结果，taskId 不重复；combat 槽不得选中牛、猪、羊或鸡。
4. weekly 分类应包含长期 1 个和 flex 2 个，taskId 不重复；多次 reroll 后不应强制每次都有探索或挑战。
5. 执行 `/bounty mode`，确认显示 schema 3、`rewardProfile`、v3 分类任务池、6/3、daily/weekly 槽位、候选和有效候选数量。
6. 使用 `vanilla_balanced` 完成并领取日常、周常各一个，核对奖励来自该 profile。
7. 将 `rewardProfile` 改为 `vanilla_plus` 后 reload，完成新任务并核对经验和原版补给提升。
8. 将 `rewardProfile` 改为 `modpack_support` 后 reload，确认只发 `minecraft:` 后勤物品，不发其他 MOD 物品或跳阶段物品。
9. 恢复 schema v2 配置，确认 `/bounty mode` 显示 v2、原有 5/2 选择数量，且仍采用每日 2 战斗+2 挖掘、每周 1+1 的旧逻辑。
10. 使用无 `schemaVersion` 的 legacy fixed 配置启动，确认固定 daily/weekly、直接 rewards 和根 rewardPool 均可加载。
11. 在包含 `villager_trade`、`target: "any"` 的当前任务中完成交易，等待约 1 秒，确认每次与村民或商人交易按原版统计增量计数。
12. 对交易任务测试 reload、退出重进和服务端重启，确认历史交易不补算；reroll 后新任务从 0 开始。
13. 抽到 weekly challenge，按现有 `kill_entity` 规则击败对应强敌，确认完成提示、`[领取奖励]` 和 claim 正常。
14. 执行 `/bounty board`，确认每行紧凑显示中文分类；v2 和 legacy 缺失 category 时也能按 type 推断显示。
15. 分别执行 `/bounty reroll daily`、`weekly`、`all`，确认 v3 重新按对应槽位抽取、清空相应旧进度且另一周期不受影响。
16. 记录当前选中 taskId 后执行 `/bounty reload`，确认任务不重抽；退出重进和正常重启后仍保持相同选择。
17. 将某一分类候选全部临时移除，确认该槽位从全部未选有效任务 flex 补位；候选总数不足时安全少显示。
18. 配置不存在的 `rewardProfile`，确认日志友好提示并回退到 `vanilla_balanced`。
19. 让当前 profile 和根 `rewardPools` 都缺少任务引用的 pool，确认任务被跳过且服务器不崩溃；只缺 profile pool 时应回退根池。
20. 分别配置无效实体、方块、物品、群系和 trade target，确认日志提示、无效任务不进入候选且服务器不崩溃。

## 最小平衡调整复测

1. 新安装仍生成 schema v3，daily 显示 6 个、weekly 显示 3 个。
2. 反复 reroll daily，确认 combat 槽不会出现 cow、pig、sheep、chicken；它们只能作为 flex 候选出现。
3. 反复 reroll weekly，确认 trade、fishing、farming、combat、mining、exploration、challenge 均有机会进入两个 flex 位置。
4. 确认 weekly 不再强制每次同时包含 exploration 和 challenge。
5. 抽到 `daily_fishing_6`，确认标题、描述、6 次进度、完成和领取正常。
6. 抽到 `daily_submit_4_iron_ingots`，确认只扣除 4 个铁锭，完成和领取正常。
7. 抽到 `daily_explore_forest`，确认 target 为 `minecraft:forest` 且检测正常。
8. 默认 weeklyPool 应不存在 warden、wither 和 mushroom_fields，仍可在手动配置中使用这些 target。
9. `modpack_support.weekly_combat_hard` 不再发钻石，应发铁、绿宝石、金和 XP。
10. `modpack_support.weekly_mining_hard` 不再发钻石，应发铁、绿宝石、红石和 XP。
11. `modpack_support.weekly_challenge` 仍最多发 1 个钻石；所有默认物品仍为 `minecraft:`。
12. 恢复 v2 与 legacy fixed 配置，确认旧选择和固定任务行为不变。

## 奖励领取测试

1. 使用完成提示中的实际 taskId 领取：

```text
/bounty claim <taskId>
```

2. 对照 `tasks.json` 中任务引用的 rewardPool，确认所有 item 和 XP 奖励同时发放。

3. 再次执行同一个领取指令：

```text
/bounty claim <taskId>
```

应提示奖励已经领取，且物品和经验不能再次增加。

4. 完成多个任务后测试：

```text
/bounty claimall
```

应领取所有已完成且未领取的任务，已领取任务不能再次发放。

5. 背包满时测试物品掉落：

```text
/give @s minecraft:cobblestone 2304
```

让背包没有空位后领取一个物品奖励。放不进背包的奖励应掉落在玩家脚下，不能消失。

## 重启保存测试

1. 完成部分任务进度，例如只击杀 3 只僵尸、挖掘 8 个石头。
2. 执行 `/bounty progress` 并记录数值。
3. 也可以完成并领取其中一个任务，用于测试完成状态和领取状态。
4. 在服务端控制台执行：

```text
stop
```

不要直接关闭窗口。

5. 重新启动：

```powershell
.\gradlew.bat runServer
```

6. 重新进入游戏并执行：

```text
/bounty progress
```

7. 确认以下数据仍然存在：

- 未完成任务的进度。
- 已完成状态。
- 已领取状态。
- 已领取任务仍不能再次领取。

8. 玩家产生进度后，世界目录中应存在：

```text
run/world/data/daily_bounty.dat
```

## 配置 reload 测试

1. 先备份：

```text
run/config/daily_bounty/tasks.json
```

2. 记录当前 `/bounty daily` 和 `/bounty weekly` 的全部 taskId。
3. 修改一个当前已选任务的 `title` 或 `amount`，保存文件。
4. 游戏内执行：

```text
/bounty reload
/bounty list
```

5. 确认新标题或数量立即显示，但当前 taskId 组合没有重抽。
6. 修改 `dailyCount` 或 `weeklyCount` 后 reload，确认当前周期数量不变；新数量应从下一个周期生效。
7. 临时把 JSON 改成错误格式，再执行：

```text
/bounty reload
```

8. 服务器不能崩溃。日志应报告配置读取失败，并在内存中使用默认任务。
9. 恢复正确 JSON 后再次执行：

```text
/bounty reload
/bounty list
```

10. 确认正确配置恢复生效。
11. 可用以下命令检查配置路径和候选任务数量：

```text
/bounty debug
```

## 任务选择持久化测试

1. 记录 `/bounty daily` 和 `/bounty weekly` 显示的全部 taskId。
2. 退出世界再进入，确认 taskId 及顺序不变。
3. 正常 `stop` 并重启游戏或服务器，确认仍然不变。
4. 执行 `/bounty reload`，确认仍然不变。
5. 从配置中删除一个已选任务并 reload：
   - 其他已选 taskId 应保留。
   - 只补充被删除任务留下的位置。

## 管理员重新抽取测试

1. 取消玩家 OP 权限，尝试执行：

```text
/bounty reroll daily
```

确认没有权限执行。

2. 恢复 OP，记录 `/bounty daily` 和 `/bounty weekly` 的全部 taskId，并给至少一个每日任务制造进度或已领取状态。
3. 执行 `/bounty reroll daily`：
   - 显示“已重新抽取每日任务”和 `/bounty board` 提示。
   - 每日任务使用新的 nonce 重新选择。
   - 旧每日进度、完成和领取状态全部清空。
   - 每周 taskId、进度和领取状态完全不变。
4. 执行 `/bounty reroll weekly`：
   - 每周任务重新选择且旧每周状态清空。
   - 每日任务和状态不变。
5. 再次记录两组 taskId，执行 `/bounty reroll all`，确认每日和每周同时重新选择且两组旧状态均清空。
6. 退出并重新进入世界，确认 reroll 后的新 taskId 和顺序保持不变。
7. 正常 `stop` 并重启服务器，再次确认任务保持不变。
8. 执行 `/bounty reload`，确认不会再次重抽，reroll 后的 taskId 仍然保留。
9. 两名 OP 同时在线时，由一人执行 reroll，确认另一人的任务、进度和领取状态完全不变。
10. 切换为旧固定任务配置并执行 reroll，确认显示“旧固定任务模式没有随机抽取，无需 reroll”，且不报错、不清空进度。

## 旧配置兼容测试

1. 备份 schema v2 配置。
2. 换成没有 `schemaVersion`、使用 `daily` / `weekly` 和直接 `rewards` 的旧配置。
3. 执行 `/bounty reload`。
4. `/bounty mode` 应显示“旧固定任务模式”。
5. `/bounty list` 应显示旧数组中的全部固定任务。
6. `/bounty board` 应显示旧数组中的当前每日和每周任务，状态与进度正确。
7. board 的 `[详情]`、`[领取]` 和 `[领取全部]` 应继续可用。
8. `/bounty info <taskId>` 应正确显示旧任务的直接奖励。
9. 验证旧任务仍可增加进度并领取直接奖励。
10. 恢复 schema v2 配置并 reload。

## 后续服务器多人测试（可选）

这些项目不阻塞 1.0.1 发布，可在部署独立服务器后继续验证：

- [ ] 两名玩家同时在线时，各自任务进度互不影响。
- [ ] 两名玩家分别领取奖励时，领取状态互不影响。
- [ ] 非 OP 玩家不能使用 `reload`、`reset` 和 `debug`。
- [ ] 非 OP 玩家不能使用 `reroll`。
- [ ] OP 可以使用 `/bounty reset <player>` 重置指定在线玩家。
- [ ] OP 执行 reroll 只影响自己，不影响其他在线玩家。
- [ ] 多名玩家在线时执行 `/bounty reload` 后任务列表正常。
- [ ] 独立服务器正常 `stop`、重启后，多名玩家数据仍保留。
- [ ] 客户端与服务端安装相同版本 Daily Bounty 后可连接并显示悬赏手册与自定义 GUI 资源。

## 测试完成标准

- 击杀和挖掘进度准确增加。
- `harvest_crop` 只按成熟作物、瓜类果实和非根部甘蔗/竹子的规则增加。
- `fishing` 只按原版 `FISH_CAUGHT` 的新鱼获增量增加，不按背包变化计数。
- `explore_biome` 只按约 5 秒一次的位置群系采样及精确 ID 匹配增加。
- 完成提示正常。
- item 和 xp 奖励正确。
- 奖励不能重复领取。
- 背包满时物品掉落。
- 正常 `stop`、重启后进度和领取状态保留。
- 正确配置可以 reload。
- 错误 JSON 不会导致服务器崩溃。
- schema v3 每日显示 6 个、每周显示 3 个；schema v2 仍按旧配置显示 5/2。
- 同一周期退出重进、重启和 reload 都不重抽。
- 管理员 reroll 只重抽执行者指定周期，并持久化新的任务选择。
- rewardPool 中的多个固定奖励同时发放。
- 旧 `daily` / `weekly` 固定任务仍可加载。
- `/bounty board` 的分区、状态、汇总和点击命令正确。
- info、列表状态、progress 汇总和 claimall 汇总均正确。
- 欢迎提示每名玩家在每个世界只显示一次。

## Minecraft 26.2 / Daily Bounty 1.0.2 正式发布验收（2026-08-31 至 2026-09-02）

测试者：Codex（自动化/静态/专服/Cloud artifact 检查）与 Maintainer（人工客户端和双玩家 A/B 多人验收）；记录日期：2026-09-02；Minecraft 26.2；Daily Bounty 1.0.2；分支 `mc/26.2`；Cloud 验收提交 `61dd4c7eb22cf7bdc6c9a89ac18a8d58df9a4ef4`。

- [x] Java 25 `compileJava`、`gametestClasses`、clean build 与 `verifyModJar` 通过。
- [x] JAR metadata 为 Mod 1.0.2、Minecraft `>=26.2 <26.3`、Java `>=25`、Loader `>=0.19.3`，主类存在且只有一个 ordinary JAR。
- [x] 全新隔离 dedicated server 创建 schema v3 配置，报告 45 daily / 21 weekly candidates，完成启动和 clean shutdown。
- [x] 未启动原世界；复制 canonical 1.21.11 `run/world` 后，26.2 world upgrader 在隔离副本完成结构升级。
- [x] legacy `world/data/daily_bounty.dat` 与迁移到 overworld namespaced 目录的文件 SHA-256 相同，`/bounty debug` 读取 1 名历史玩家。
- [x] 正常停服并重启同一副本后仍读取 1 名玩家，没有重复迁移。
- [x] 历史 Client GameTest workflow 已移植到 Java 25/26.2，且 `gametestClasses` 通过。
- [x] Cloud Client Smoke：GitHub Actions `Build` run `33489619738` 在 Java 25 上完成并 `success`；build、`verifyModJar`、client start、world create/load、render、screenshot 与 clean exit 均从日志/artifacts 核验为 PASS。
- [x] Screenshot artifact `daily-bounty-client-smoke-screenshots-33489619738-1` 包含 `0000_daily-bounty-client-smoke.png`（271,183 bytes，854×480）；人工检查为有效 Minecraft world/render 画面，不是黑屏、透明图、crash screen 或 loading/error page。
- [x] Diagnostics artifact `daily-bounty-client-smoke-diagnostics-33489619738-1` 无 Daily Bounty ERROR、FATAL 或 crash report；离线凭证、flite/OpenAL 与 Xvfb/GL cursor 日志记为非阻塞 runner 环境噪声。
- [x] Maintainer Client Manual Validation：客户端启动、世界进入、custom GUI、legacy menu、`/bounty board`、Manual、daily/weekly、reload、reroll、reset、七种稳定任务、claim 与基础持久化功能均确认正常。
- [x] 远程 dedicated server 使用匹配客户端连接并完成实际交互验收。
- [x] 双玩家 A/B 同时在线时，各自任务、进度、完成与领取状态互不影响；多人隔离验收 PASS。
- [x] 目标管理员 reset/reroll 在双玩家场景中只影响预期玩家；重连/保存路径无已报告异常。
- [ ] NOT RUN：20+/50+ 玩家规模、长时间压力及大型 Mod 注册表性能基准。

结论：26.2 验收门槛通过并已于 2026-09-02 正式发布。Final clean build/verify PASS；final CI run `33623385394` 的 build 与 client smoke 均 success；tag `v1.0.2-mc26.2`；Release asset 下载回验 PASS。上述结论不扩张为大型服务器性能已证明。
