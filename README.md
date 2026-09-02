# Daily Bounty（每日悬赏）

Daily Bounty 是一个面向 Minecraft Fabric 服务端的轻量悬赏任务 Mod。玩家拥有独立的每日和每周任务进度，服主只需编辑 JSON 即可添加任务和奖励，无需数据库或修改 Java 代码。

## 支持 Minecraft 版本

- **Minecraft 26.2 / Daily Bounty 1.0.2**：当前 Active / Released 版本，Java 25，tag `v1.0.2-mc26.2`。
- Minecraft 1.21.7 / Daily Bounty 1.0.2：上一代已发布稳定版本，Java 21。
- Minecraft 1.21.1：LTS 历史线；其它 1.21.x 迁移分支不等同于正式可下载支持版本。

每个 JAR 只支持文件名标明的 Minecraft 小版本，不可跨版本混用。

## 环境与依赖

- Minecraft 26.2（本分支构建仅适用于这个 Minecraft 版本）
- Java 25
- Fabric Loader 0.19.3
- Fabric API `0.158.0+26.2`
- Mod 版本：1.0.2

> Minecraft 26.2 已正式发布：[Daily Bounty 1.0.2 — Minecraft 26.2](https://github.com/chiwa050206/daily-bounty/releases/tag/v1.0.2-mc26.2)。发布已完成 final build/verify、专服、旧世界 migration、Cloud Client Smoke、维护者客户端、双玩家 A/B 与 Release 下载回验；大型服务器性能测试不在本次发布声明内。

当前版本提供轻量自定义客户端 Screen 作为主要悬赏面板，不使用 Mixin。`/bounty gui` 与悬赏手册右键会打开新的自定义面板；`/bounty menu` 保留旧 6 行箱子菜单作为 fallback；`/bounty board` 仍是聊天栏后备入口。由于注册了带自定义贴图的 `bounty_manual` 物品并包含客户端 GUI，单人实例以及连接独立服务器时，客户端和服务端都需要安装 Daily Bounty 和 Fabric API。

## 安装

1. 安装目标 Minecraft 版本对应的 Fabric Loader。Fabric Loader 是启动器组件，**不等于 Fabric API**。
2. 另外下载对应 Minecraft 版本的 Fabric API，再按下表选择 Daily Bounty JAR；把 Fabric API 和 Daily Bounty 两个 Mod 一起放入游戏或服务器的 `mods` 文件夹。
3. 启动一次游戏或服务器。
4. 首次启动会生成 `config/daily_bounty/tasks.json`。
5. 编辑配置后执行 `/bounty reload`，无需重启服务器。

| Minecraft | Daily Bounty JAR |
| --- | --- |
| 26.2 | `daily-bounty-1.0.2-fabric-mc26.2.jar` |
| 1.21.7 | `daily-bounty-1.0.2-fabric-mc1.21.7.jar` |

不要跨 Minecraft 版本混用 JAR。正式玩家只安装表中的普通 JAR，不安装或发布 `sources.jar`。

独立服务器和所有加入的客户端必须安装相同 Minecraft 版本对应的 Daily Bounty JAR 与 Fabric API。自定义手册物品、模型和贴图需要客户端资源，未安装本 Mod 的客户端不属于当前版本支持的连接方式。

### HMCL 安装要点

- 创建或选择 Minecraft 26.2 的 Fabric 实例。
- 安装与该 Minecraft 版本对应的 Fabric API。
- 为该实例选择 Java 25。
- 按安装表将 Daily Bounty 1.0.2 JAR 放入实例的 `mods` 文件夹。
- 单人世界需要客户端同时安装 Daily Bounty 和 Fabric API。

Minecraft 26.2 的玩家进度保存在主世界的 `dimensions/minecraft/overworld/data/daily_bounty/daily_bounty.dat`。从旧 Minecraft 版本升级时，Daily Bounty 1.0.2 会验证并保留旧的 `data/daily_bounty.dat`，再安全迁移到新位置；不要手工移动单个 `daily_bounty.dat`。升级前仍必须离线备份整个 world 与 `config/daily_bounty/`，且不承诺无损降级回 1.21.x。

## 玩家指令

| 指令 | 说明 |
| --- | --- |
| `/bounty` | 显示帮助 |
| `/bounty gui` | 打开推荐的自定义悬赏面板 |
| `/bounty menu` | 打开旧 6 行箱子式菜单 fallback |
| `/bounty board` | 打开当前每日/每周聊天栏悬赏板 |
| `/bounty list` | 列出每日和每周任务 |
| `/bounty daily` | 查看每日任务及说明 |
| `/bounty weekly` | 查看每周任务及说明 |
| `/bounty progress` | 查看日/周进度及可领取、已领取数量 |
| `/bounty info <taskId>` | 查看当前任务的目标、状态和完整奖励 |
| `/bounty submit <taskId> [amount]` | 主动上交物品；省略数量时尝试提交任务剩余需求 |
| `/bounty submitall` | 尝试处理当前所有未完成的物品上交任务 |
| `/bounty claim <taskId>` | 领取一个已完成任务的奖励 |
| `/bounty claimall` | 领取全部可领取奖励并显示奖励汇总 |
| `/bounty stats` | 查看个人声望、完成数、分类统计和当前周期汇总 |
| `/bounty rank` | 查看当前悬赏等级及下一等级所需声望 |
| `/bounty top` | 查看服务器已保存玩家中的声望前 10 名 |
| `/bounty history [page]` | 分页查看最近领取的悬赏记录，每页 8 条 |
| `/bounty notify [on\|off\|status]` | 查看、开启或关闭个人悬赏提醒 |
| `/bounty mode` | 查看 schema、配置类型、rewardProfile、槽位与候选统计 |

## 悬赏手册 / Bounty Manual

`daily_bounty:bounty_manual` 是 Daily Bounty 注册的真实自定义物品，最大堆叠数量为 1，并加入原版工具物品栏。主手或副手持有手册右键时会打开新的自定义悬赏面板；物品不会消耗。对可正常交互的方块使用时仍遵循 Minecraft 的常规交互优先级。

每名玩家每个世界首次进入时最多自动获得一本。若背包已经有手册，只记录已发放而不重复给予；背包已满时会安全掉落在玩家脚下。`/bounty reset <player>` 会清除首发记录，玩家下次进入世界时可重新测试。权限等级 2 的玩家还可使用 `/bounty givebook` 获得一本。

工作台配方：

```text
铁锭  纸  铁锭
皮革 绿宝石 皮革
纸    空    纸
```

总材料为纸 ×3、皮革 ×2、绿宝石 ×1、铁锭 ×2。物品说明包含每日悬赏入口、右键打开菜单以及任务、奖励、声望和历史用途。

`/bounty board` 会紧凑显示每日和每周任务的“进行中 / 可领取 / 已领取”状态、进度和汇总。点击 `[详情]`、`[领取]`、`[领取全部]` 会分别执行 `/bounty info <taskId>`、`/bounty claim <taskId>`、`/bounty claimall`；按钮悬停文本同时显示对应命令，点击不可用时仍可手动输入。悬赏板是当前状态快照，任务完成或领取后可重新执行 `/bounty board` 刷新。

任意任务首次完成时，聊天提示会附带绿色 `[领取奖励]` 按钮；点击等同于执行 `/bounty claim <taskId>`，不会自动领取。提示中仍会显示完整手动命令，客户端点击不可用时可以直接输入。

玩家第一次进入每个世界时会收到一次简短提示，之后退出重进不会重复显示。原有 `daily`、`weekly`、`progress`、`info` 和领取指令继续保留，作为聊天悬赏板的完整后备入口。

## 自定义悬赏面板 GUI

`/bounty gui` 和悬赏手册右键现在默认打开轻量自定义 Screen GUI。界面风格是深木色 / 皮革棕的悬赏手册面板，带黄铜边框、青绿色系统识别色和左侧导航栏；它不是背包容器，不参与物品拖拽或槽位交互。`/bounty menu` 保留旧服务端 6 行箱子菜单，适合调试或新 GUI 异常时 fallback。

自定义 GUI 使用像素风纹理，已禁用纹理模糊并避免非整数缩放；主面板、按钮和图标采用 1:1 分块/平铺绘制，文字使用 Minecraft 原生 TextRenderer 正常绘制，以保证任务标题、中文目标、导航和奖励摘要清晰。

新 GUI 页面包括：

- 总览
- 每日任务、每周任务
- 任务详情
- 可领取奖励
- 未完成任务
- 声望统计
- 领取历史及分页
- 提醒设置
- 帮助

总览页显示今日/本周完成数、可领取数量、等级、声望、下一等级差距、近期历史和提醒状态。任务页使用任务卡片展示标题、中文目标、分类、类型、状态、进度、声望、奖励摘要和降级显示的 taskId；详情页把“要做什么、能拿什么”放在前面，target 和 taskId 放在次级信息区。

GUI 中的单项领取、领取全部、`submit_item` 提交和 notify 开关分别通过网络请求复用现有 claim、claimall、submit、notify 服务逻辑，因此声望、统计、历史、提醒冷却和任务状态仍只有一套数据入口。每次按钮点击和刷新都会重新读取当前任务；reload、reroll 或 reset 后，重新打开或刷新 GUI 会显示新状态。

旧箱子菜单仍使用原版 `GENERIC_9X6` 容器协议。所有 54 个菜单槽位均为服务端只读虚拟展示，普通点击、shift-click、数字键换位、拖拽、丢弃和双击收集都不能移动展示物品。所有原有指令继续保留给高级玩家和故障后备。

## 管理员指令

以下指令要求权限等级 2：

| 指令 | 说明 |
| --- | --- |
| `/bounty reload` | 重新读取并校验 `tasks.json` |
| `/bounty reroll daily` | 为执行者重新抽取当前每日任务并清空其每日进度 |
| `/bounty reroll weekly` | 为执行者重新抽取当前每周任务并清空其每周进度 |
| `/bounty reroll all` | 为执行者同时重新抽取每日和每周任务 |
| `/bounty stats <player>` | 查看一名在线玩家的悬赏统计 |
| `/bounty history <player> [page]` | 查看一名在线玩家的最近领取记录 |
| `/bounty givebook` | 给执行者一份悬赏手册 |
| `/bounty giveeditor [player]` | 给予创造模式管理员使用的悬赏编辑器 |
| `/bounty reset <player>` | 重置一名在线玩家的全部悬赏数据，包括声望统计 |
| `/bounty debug` | 显示任务数量、配置路径和保存的玩家数 |

`reroll` 是测试/管理指令，只影响执行指令的 OP，不修改 `tasks.json`、候选池或世界 `selectionSalt`。每次重抽会持久化对应周期的 reroll 计数，用新的确定性 seed 选择任务，并清空该玩家对应周期的旧进度、完成和领取状态。执行后无需退出世界；重进、重启或 `/bounty reload` 仍会保持重抽后的任务，不会再次自动重抽。旧固定任务模式没有随机抽取，执行时只会显示友好提示。

## 整合包作者悬赏编辑器

`daily_bounty:bounty_editor`（悬赏编辑器）是整合包作者和服主管理工具，最大堆叠数量为 1。它不加入任何创造模式物品栏、没有合成配方、不会自动发放；只能由创造模式且权限等级 2 的管理员通过 `/bounty giveeditor` 获得，`/bounty giveeditor <player>` 的目标玩家也必须处于创造模式。

如果通过原版 `/give` 或其它方式把编辑器塞给非创造模式或非授权玩家，物品会在背包 tick 中被自动移除，并提示“悬赏编辑器只能由创造模式管理员持有。” 右键使用编辑器时，服务端仍会校验玩家必须处于创造模式且权限等级至少为 2；否则不会打开 GUI，并提示“悬赏编辑器只能由创造模式管理员使用。” 普通玩家仍使用悬赏手册和 `/bounty gui`，编辑器不会出现在普通悬赏面板中。

编辑器界面面向中文整合包作者做了中文化：字段显示为任务ID、任务标题、任务说明、任务类型、任务分类、目标ID、目标数量、奖励池ID和声望；列表中会把 `kill_entity` / `combat` 这类机器值显示为击杀实体 / 战斗。输入框和保存到 `tasks.json` 的真实值仍保持机器 ID，例如 `type` 仍写 `kill_entity`，`category` 仍写 `combat`，不会把中文显示名写入配置。

编辑任务时，任务类型、任务分类、目标ID和奖励池ID字段旁边提供选择按钮。类型选择器显示击杀实体、挖掘方块、上交物品、探索群系等稳定任务类型；分类选择器显示战斗、采集 / 挖掘、农业、探索、长期、灵活等 schema v3 分类。目标ID选择器会根据当前 `type` 自动切换：`kill_entity` 读取当前实体注册表，`mine_block` 读取方块注册表，`submit_item` 复用物品 choice，`explore_biome` 读取服务端动态 biome registry，`harvest_crop` 默认显示稳定支持作物并可切换到全部方块，`fishing` 提供 `#minecraft:fishes`，`villager_trade` 提供 `any`。实体、方块、物品选择器会包含已加载 Mod 注册的内容；群系选择器支持数据包和世界生成 Mod 群系。搜索支持显示名、完整 ID 和 modid；选择器只把输入框设为对应机器 ID，不会把中文显示名写入 `tasks.json`。用户仍可手动输入未知 target，保存时未知目标只产生 warning，空 target 仍会被拒绝。

奖励池选择器从当前临时编辑状态实时读取 active rewardProfile 的 rewardPools 和根 `rewardPools` fallback，列表会给出奖励预览，例如“箭 ×8，经验 ×25”。新增、编辑或删除奖励池后，奖励池管理页和任务编辑页的“选择奖励池”会立刻显示最新状态；点击首页“保存配置”前不会写入文件。不存在的 rewardPool 会在编辑页显示警告，但仍允许整合包作者手动输入和保存尝试。

首页的“奖励池管理”用于维护根 `rewardPools` 和当前 active rewardProfile 的 rewardPools：可以新建、编辑、删除 root rewardPool，也可以新建、编辑、删除当前奖励档位内的 rewardPool。物品奖励可通过“选择物品”从当前客户端/整合包的物品注册表中搜索选择，包括其它 Mod 注册的物品；保存到 `tasks.json` 的仍是物品 ID，例如 `minecraft:diamond` 或 `modid:item_id`。经验奖励使用独立“经验数量”输入框，默认 50，并提供 +10、+50、+100、+500 快捷值；已有 XP 奖励可在编辑器中点“编辑”后直接更新数量。管理页会标明“根奖励池”“当前奖励档位”“当前生效”或“被当前档位覆盖”，同名池仍保持 active profile 优先、root fallback 的解析语义。新增或修改奖励池与任务编辑一样先进入临时状态，必须回到首页点击“保存配置”才会由服务端校验、备份、写入并 reload；其它非当前 rewardProfile 会原样保留。

奖励池管理还提供三个带确认页的危险操作：“删除未引用奖励池”“清空根奖励池”“清空当前档位奖励池”。确认页会显示将删除数量、被任务引用数量和部分 ID 预览；确认后也只修改临时状态，不会自动删除任务或改任务 rewardPool。

编辑器支持 schema v3 的 `dailyPool` 与 `weeklyPool`：可查看、添加、修改、删除单个任务，也可以在每日任务池或每周任务池页面点击“清空任务池”。清空前会进入确认页，明确显示目标任务池和将删除的任务数；确认后只修改编辑器临时状态，点击首页“保存配置”前不会写入文件。清空 `dailyPool` 不影响 `weeklyPool`，反之亦然。任务级 direct rewards 会只读显示并在保存时保留，复杂奖励仍建议手动编辑 JSON。schema v2 或 legacy fixed 配置会以只读提示显示，不会自动迁移。

点击“保存配置”时，客户端只提交候选任务池；服务端会再次校验创造模式、权限、schema v3、task id 唯一性、字段合法性、类型和分类、数量与声望。保存前会把 `config/daily_bounty/tasks.json` 自动备份到 `config/daily_bounty/backups/tasks_yyyyMMdd_HHmmss.json`，随后写入格式化 JSON、自动 reload，并修复玩家当前周期已选任务：被删除或被清空任务池移除的 selected taskId 会从世界数据中清理，仍存在的任务会尽量保留进度、完成和领取状态。任务池为空时普通悬赏界面会安全少显示或显示无任务，不应崩溃。保存失败不会覆盖原文件，GUI 会显示错误信息。

## 悬赏声望与等级

声望只在任务奖励成功领取后增加；完成但未领取、领取失败或重复领取都不会增加。默认每日任务 +10，普通每周任务 +35，`long_term` 每周任务 +45，`challenge` 每周任务 +75。`claimall` 按每个成功领取的任务分别累计声望和完成统计。

| 最低声望 | 等级 |
| ---: | --- |
| 0 | 新手悬赏者 |
| 100 | 铁牌悬赏者 |
| 300 | 银牌悬赏者 |
| 700 | 金牌悬赏者 |
| 1500 | 钻石牌悬赏者 |
| 3000 | 传奇悬赏者 |

等级只用于显示，不提供额外奖励，也不影响任务抽取或 rewardProfile。声望第一版不能消费，不是货币。`/bounty stats` 显示累计完成数、各分类完成数、最常完成分类和当前周期汇总；`/bounty rank` 显示下一等级差距；`/bounty top` 只读取本世界 `daily_bounty.dat` 已保存的玩家，并使用最近一次已知玩家名，不联网查询离线 profile。

## 悬赏领取历史

每次奖励成功领取后，系统会在玩家世界数据中保存一条简短记录，包括领取时间、任务、周期、分类、声望、奖励摘要、rewardProfile、领取方式和周期 key。完成但未领取、领取失败和重复领取不会产生记录；`claimall` 会为每个成功领取的任务分别记录。

每名玩家只保留最新 50 条，最新记录排在最前面，超过上限会删除最旧记录。`/bounty history` 默认每页显示 8 条，`/bounty history <page>` 查看指定页；权限等级 2 的管理员可用 `/bounty history <player> [page]` 查看在线玩家。reload 和 reroll 不清除历史，服务器重启后仍会保留；`/bounty reset <player>` 沿用全部悬赏数据重置语义，会同时清空历史。

## 悬赏公告与提醒

每名玩家的提醒默认开启，可用 `/bounty notify` 或 `/bounty notify status` 查看状态，使用 `/bounty notify on`、`/bounty notify off` 单独开启或关闭，也可在新 GUI 的“提醒”页面点击开关。开关保存在世界数据中；旧存档默认开启，`/bounty reset <player>` 会恢复默认开启。

- 登录约 3 秒后发送一次简短摘要，显示等级、声望、今日/本周完成情况和可领取数量；原有首次进入提示仍保留。
- 玩家在线时，每 5 秒检查一次周期变化。daily 或 weekly 真正进入新周期时只提醒一次；同时刷新时合并提示。
- 已完成但未领取的奖励采用每名玩家至少 10 分钟冷却，提醒包含可点击的 `[领取全部]` 和手动 `/bounty claimall`。
- 任务刚完成时只保留原有 `[领取奖励]` 完成提示，并从该时刻重新计算可领取提醒冷却，不额外刷一条全局提醒。
- reload 和 reroll 不会被当成周期刷新，也不会清除玩家开关或冷却；关闭提醒期间周期 key 仍会安静同步。

提醒本身仍是聊天文本和原版 ClickEvent；新 GUI 只提供查看状态与开关入口。客户端安装要求来自自定义悬赏手册物品、GUI Screen 与贴图资源。

## 1.0.2 支持范围

稳定支持：

- `kill_entity`：玩家击杀指定实体。
- `mine_block`：玩家挖掘指定方块。
- `harvest_crop`：玩家成功破坏成熟作物、瓜类果实或非根部甘蔗/竹子。
- `submit_item`：玩家通过指令主动扣除并上交指定物品。
- `fishing`：按原版 `FISH_CAUGHT` 统计玩家通过钓鱼竿成功钓到鱼的次数。
- `explore_biome`：玩家进入或位于指定的精确群系 ID 时完成探索。
- `villager_trade`：按原版交易统计记录与村民或商人完成交易的次数。
- `item` 奖励：背包放不下时掉落在玩家脚下。
- `xp` 奖励。
- 日/周刷新、任务领取、防重复领取、世界数据保存和配置热重载。

Experimental（源码保留，但不在默认配置中）：

- `collect_item`：通过背包数量变化采样。
- `craft_item`：通过原版合成统计变化采样。

建议 1.0.2 正式服只配置稳定任务类型。Experimental 类型不在默认配置中，不作为本版本稳定承诺。

## 配置

新安装默认生成 schema v3 分类任务池：45 个 daily 候选中按槽位抽取 6 个，21 个 weekly 候选中抽取 3 个。每日默认槽位为战斗、采集、农业、钓鱼、探索各 1 个，再加 1 个 flex；每周默认槽位为长期 1 个、flex 2 个。这样 trade、fishing、farming、combat、mining、exploration 和 challenge 都能参与周常，且不再强制每周探索或挑战。分类不足时统一从所有未选有效候选中补位，不重复 taskId；仍不足时安全少显示。

以下是精简的 schema v3 结构示例：

```json
{
  "schemaVersion": 3,
  "mode": "vanilla_balanced",
  "rewardProfile": "vanilla_balanced",
  "selection": {
    "dailyCount": 6,
    "weeklyCount": 3,
    "dailySlots": [
      {"category": "combat", "count": 1},
      {"category": "mining", "count": 1},
      {"category": "farming", "count": 1},
      {"category": "fishing", "count": 1},
      {"category": "exploration", "count": 1},
      {"category": "flex", "count": 1}
    ],
    "weeklySlots": [
      {"category": "long_term", "count": 1},
      {"category": "flex", "count": 2}
    ]
  },
  "rewardProfiles": {
    "vanilla_balanced": {"rewardPools": {}},
    "vanilla_plus": {"rewardPools": {}},
    "modpack_support": {"rewardPools": {}}
  },
  "rewardPools": {
    "daily_combat_basic": {
      "rewards": [
        {
          "type": "item",
          "item": "minecraft:arrow",
          "count": 8
        },
        {
          "type": "xp",
          "amount": 25
        }
      ]
    }
  },
  "dailyPool": [
    {
      "id": "daily_kill_8_zombies",
      "title": "清理僵尸",
      "description": "击杀 8 只僵尸",
      "type": "kill_entity",
      "category": "combat",
      "target": "minecraft:zombie",
      "amount": 8,
      "rewardPool": "daily_combat_basic"
    }
  ],
  "weeklyPool": [],
  "settings": {
    "dailyRefreshHour": 0,
    "weeklyRefreshDay": "MONDAY",
    "weeklyRefreshHour": 0
  }
}
```

默认文件包含 3 个 rewardProfile 和 14 个根回退 rewardPool。一个 rewardPool 可以同时发放多个固定奖励，本版本不提供随机奖励、bonusRewards 或 streakRewards。

已有 `tasks.json` 不会自动升级或改写。要使用新默认 v3，请先备份原文件，再删除 `config/daily_bounty/tasks.json` 并启动游戏/服务器；也可以手动迁移字段。玩家已选 taskId、reroll nonce 和世界 selectionSalt 继续使用现有持久化结构。

### 兼容旧配置

- 没有 `schemaVersion` 的文件按旧固定任务格式读取。
- 旧 `daily`、`weekly` 和任务内直接 `rewards` 继续有效。
- schema v2 继续使用原来的“每日至少 2 战斗 + 2 挖掘、每周至少 1+1”选择逻辑。
- v2 或 legacy 任务缺少 category 时，会按任务 type 在内存中推断分类供界面显示，不写回文件。
- schema v2/v3 同时出现任务池与旧数组时，任务池优先，日志会给出 warning，不会暗中合并。
- 任务同时定义 `rewards` 与 `rewardPool` 时，直接 `rewards` 优先。
- 缺失或无效的 reward pool 会使引用任务退出候选池，但不会让服务器崩溃。
- reload、退出重进和服务器重启不会重抽；只有 OP reroll 会使用现有 nonce 重抽。

### 任务字段

- `id`：任务唯一 ID，只能使用小写字母、数字、`_`、`-` 和 `.`。每日与每周任务之间也不能重复。
- `title`：显示名称。
- `description`：任务说明。
- `type`：任务类型。
- `category`：schema v3 分类；支持 `combat`、`mining`、`farming`、`fishing`、`exploration`、`submit`、`trade`、`challenge`、`long_term`、`flex`。
- `target`：目标的命名空间 ID，例如 `minecraft:zombie`。
- `amount`：所需数量，必须大于 0。
- `rewardPool`：先查当前 v3 rewardProfile 中的同名池，再回退到根 `rewardPools`。
- `reputation`：可选的非负整数；配置后覆盖该任务的默认声望，负数视为未配置。
- `rewards`：兼容旧配置，也可作为任务级显式奖励。

配置语法错误、字段非法或 ID 重复时，服务器不会崩溃。错误会写入日志，本次运行改用内置默认任务；修正文件后可执行 `/bounty reload`。

### Reward Profile

- `vanilla_balanced`：食物、火把、箭、少量经验和基础材料。
- `vanilla_plus`：更多经验、绿宝石、红石、青金石、优质食物及少量铁金。
- `modpack_support`：以经验和原版后勤补给为主，不发其他 MOD 物品，不跳过科技或魔法阶段。

三个默认 profile 都只使用 `minecraft:` 物品。钻石只出现在较难 weekly/challenge 奖励中，每次最多 1 个；默认不提供下界合金、鞘翅、不死图腾、附魔金苹果、烈焰棒、末影之眼、龙蛋或刷怪蛋。若当前 profile 缺少任务引用的 pool，会回退到根 rewardPools；两处都不存在时任务会被友好跳过。无效 profile 名会回退到 `vanilla_balanced`。

`modpack_support` 进一步限制钻石只存在于 `weekly_challenge`；其 `weekly_combat_hard` 与 `weekly_mining_hard` 改用铁、金、绿宝石、红石和 XP 补偿，降低与整合包早期门槛冲突的风险。

### 任务类型

| 类型 | 含义 | target 示例 |
| --- | --- | --- |
| `kill_entity` | 玩家直接或通过投射物击杀实体 | `minecraft:zombie` |
| `mine_block` | 玩家成功挖掘方块 | `minecraft:stone` |
| `harvest_crop` | 玩家成功破坏符合收获规则的原版作物 | `minecraft:wheat` |
| `submit_item` | 通过 `/bounty submit` 主动上交精确物品 ID | `minecraft:rotten_flesh` |
| `fishing` | 通过钓鱼竿成功钓到鱼的次数 | `#minecraft:fishes` |
| `explore_biome` | 进入或位于指定群系 | `minecraft:desert` |
| `villager_trade` | 与村民或商人完成交易的次数 | `any` |
| `collect_item` | Experimental：背包中该物品总数增加 | `minecraft:rotten_flesh` |
| `craft_item` | Experimental：原版合成统计中该物品数量增加 | `minecraft:iron_sword` |

`kill_entity`、`mine_block`、`collect_item` 和 `craft_item` 的 `target` 也支持 `#命名空间:标签`。实体任务额外支持虚拟标签 `#minecraft:hostile`，用于匹配所有 `HostileEntity`。

`harvest_crop` 第一版只接受以下精确 target：

- `minecraft:wheat`、`minecraft:carrots`、`minecraft:potatoes`、`minecraft:beetroots`：只有成熟状态被玩家成功破坏时计数。
- `minecraft:pumpkin`、`minecraft:melon`：破坏果实方块时计数，瓜茎不计。
- `minecraft:sugar_cane`、`minecraft:bamboo`：被破坏段下方仍为同类方块时计数，根部不计。

每次玩家主动成功破坏最多增加 1。自然掉落、爆炸、活塞以及破坏非根部甘蔗/竹子后连锁掉落的上层方块不会额外计数。本版本不记录作物是否刚由玩家放置。

`submit_item` 配置示例：

```json
{
  "id": "submit_32_rotten_flesh",
  "title": "腐肉回收",
  "description": "上交 32 个腐肉",
  "type": "submit_item",
  "target": "minecraft:rotten_flesh",
  "amount": 32,
  "rewardPool": "daily_combat_basic"
}
```

玩家使用 `/bounty submit <taskId> [amount]` 主动提交。省略 amount 时会尝试提交任务剩余需求；背包不足时尽可能部分提交，且永远不会超过剩余进度。`/bounty submitall` 只处理当前周期未完成的 `submit_item`。

该类型不监听物品拾取或背包变化，因此拾取物品、丢弃后重捡、箱子转移、漏斗传输和他人丢物都不会自动增加进度。第一版只支持精确 item ID，不支持 item tag，也不按组件/NBT 区分同一物品 ID 的不同物品栈。

`fishing` 第一版只接受 `target: "#minecraft:fishes"`。Minecraft 1.21.1 仅在钓鱼 loot 属于原版 `ItemTags.FISHES` 时增加 `Stats.FISH_CAUGHT`，因此它统计“成功钓到鱼”的次数，不统计宝藏或垃圾，也不能区分鳕鱼、鲑鱼、热带鱼和河豚。MOD 每秒采样一次该原版统计的增量；首次登录、tracker 首次观察、reload、reset 或 reroll 只建立新 baseline，不会补算历史统计。该类型完全不使用背包物品变化，拾取、箱子转移、交易或他人丢鱼不会增加进度。

`explore_biome` 第一版只接受精确 biome ID，不支持群系 tag、多群系集合、结构探索、距离或维度目标。服务器每 100 tick（约 5 秒）采样一次在线玩家所在位置的动态注册群系；玩家进入或已经位于目标群系时，会在下一次采样增加 1 点进度，默认任务的 amount 均为 1。无效群系 ID 会在服务端动态注册表可用后被记录到日志并从本次运行候选中跳过，不会改写 `tasks.json`。

`villager_trade` 第一版只接受 `target: "any"`，不筛选职业、村民、交易物品、价格或等级。MOD 每秒采样原版 `Stats.TRADED_WITH_VILLAGER` 的新增次数；该统计由通用 Merchant 交易输出槽增加，因此文案使用“与村民或商人交易”。首次观察、登录、reload、reset 或 reroll 只建立 baseline，不补算历史交易，也不使用背包差值。

平衡后的默认内容使用 `daily_fishing_6`、`daily_submit_4_iron_ingots` 和 `daily_explore_forest`。牛、猪、羊、鸡狩猎任务仍保留，但分类为 flex，不再占用固定 combat 槽。

默认 weekly `challenge` 候选复用 `kill_entity`，仅包含劫掠兽和远古守卫者。监守者、凋灵以及蘑菇岛不再作为通用默认候选，但相应实体和群系仍可由管理员手动配置；默认 weekly exploration 使用樱花树林和丛林。

Experimental 类型说明：收集任务按每秒一次的背包快照统计；在槽位之间移动物品不会增加进度，但丢弃后重新拾取会被视为再次获得。合成任务依赖原版 `CRAFTED` 统计值。它们不在默认配置中。

### 奖励类型

- 物品：`{"type":"item","item":"minecraft:diamond","count":2}`
- 经验值：`{"type":"xp","amount":300}`

物品奖励会优先放入背包；背包放不下的部分会掉落在玩家脚下。任务在领取后立即写入世界数据，不能重复领取。

## 开发

IntelliJ IDEA 可直接打开本目录并导入 Gradle 项目。项目使用 Gradle Wrapper，不要求全局安装 Gradle。

Windows：

```powershell
.\gradlew.bat build
.\gradlew.bat runClient
.\gradlew.bat runServer
```

Linux/macOS：

```bash
./gradlew build
./gradlew runClient
./gradlew runServer
```

构建产物位于 `build/libs/`。

本分支的正式构建产物为 `daily-bounty-1.0.2-fabric-mc26.2.jar`。不要跨 Minecraft 小版本混用 JAR，`sources.jar`、`dev.jar` 和 GameTest artifact 不作为发布文件。

完整的真人游戏内验收步骤见 [MANUAL_TEST.md](MANUAL_TEST.md)。

发布前检查见 [RELEASE_CHECKLIST.md](RELEASE_CHECKLIST.md)，版本变化见 [CHANGELOG.md](CHANGELOG.md)。

## 常见问题

**为什么改完配置没有变化？**  
保存文件后执行 `/bounty reload`。当前周期仍然有效的已选任务不会重抽；新增抽取数量从下一个刷新周期生效。可用 `/bounty debug` 检查实际配置路径。

**mode 或 rewardProfile 会自动覆盖我的配置吗？**  
不会。`/bounty mode` 只显示 schema、配置类型、rewardProfile、槽位和候选统计，不能修改配置。

**配置坏了会丢失玩家进度吗？**  
不会。读取失败时仅在内存中使用默认任务，原配置文件和世界进度文件都不会被覆盖。

**修改任务 ID 会怎样？**  
任务 ID 是进度的主键。修改 ID 等同于移除旧任务并新增任务，新任务从 0 开始。

**刷新时间采用哪个时区？**  
1.0.1 不再使用服务器操作系统日期或时区。周期基于 Minecraft 主世界 `timeOfDay`：daily 默认每个世界日刷新，weekly 默认每 7 个世界日刷新。`dailyRefreshHour`、`weeklyRefreshDay` 和 `weeklyRefreshHour` 作为世界日/七日周期内的刷新偏移；默认 `0 / MONDAY / 0` 对应世界周期边界。

## 许可与声明

源代码使用 MIT License。

This is not an official Minecraft product. It is not approved by or associated with Mojang or Microsoft.
