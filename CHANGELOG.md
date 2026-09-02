# Changelog

Daily Bounty 的重要版本变化记录在此文件中。

## [1.0.2] - 2026-09-02

Daily Bounty 1.0.2 系列先在 Minecraft 1.21.7 发布稳定性修复，本次新增 Minecraft 26.2 正式兼容构建；Mod 版本保持 1.0.2，没有把平台迁移描述成新的 gameplay feature。

### Minecraft 26.2 Compatibility

- 从已验收的 Minecraft 1.21.11 Mojang mappings 提交 `707452a` 迁移到 Minecraft 26.2、Java 25 和非 remap Loom 构建。
- 适配 Fabric 26.2 的 render-state GUI/input、payload 方向、creative tab、container input、注册表、世界时钟和 SavedData API，未改变任务、奖励、选择或网络业务语义。
- 旧 `world/data/daily_bounty.dat` 会在验证后安全迁移到 26.2 overworld namespaced SavedData 目录；失败会保留旧文件并阻断空状态创建。

### Minecraft 26.2 Validation

- 本地 `compileJava`、`gametestClasses`、clean build、`verifyModJar`、JAR metadata、全新 dedicated server 均通过。
- 1.21.11 世界副本完成 26.2 world upgrade、1 名历史玩家数据加载、正常停服和 restart 保持验证。
- GitHub Actions Cloud Client Smoke run `33489619738` 完成 build、JAR verify、client start、world、render、screenshot 与 clean exit，结果 PASS。
- 维护者完成 Minecraft 26.2 人工客户端验收，以及双玩家 A/B 任务、进度和领取隔离/远程 dedicated server 连接验收。
- Final GitHub Actions run `33623385394` success；tag `v1.0.2-mc26.2` 与 GitHub Release 已创建，Release asset 下载后的大小、SHA-256、metadata 和逐字节比较全部 PASS。
- 大型服务器 20+/50+ 玩家性能测试为 `NOT RUN`，不属于本版本发布承诺。

### Fixed

- 修复自定义 GUI 的领取历史分页步长与每页容量不一致，导致多页记录跳过和空尾页的问题。
- Editor 配置保存现在会先写入并验证同目录临时文件，再保留唯一备份并安全替换正式配置；不支持原子移动时使用可恢复 fallback，安装或 reload 失败会尝试恢复旧配置。
- `/bounty reset <player>` 现在完整重置玩家悬赏档案，包括 daily/weekly reroll nonce、welcome、通知、手册首发资格和全部成长记录；保留身份信息，并重建当前周期任务与 polling tracker baseline。
- 更新 1.21.7 的悬赏手册配方 ingredient 格式，修复数据包加载时配方被拒绝、工作台无法制作手册的问题。

### Validation

- 七种稳定任务类型已完成 Minecraft 1.21.7 实机验收。
- Custom GUI、legacy menu 和 chat fallback 已完成验收。
- schema v3、v2 和 legacy 配置兼容性已完成验收。
- Editor CRUD、selector、reward pool 和 recoverable save 已完成验收。
- Fabric dedicated server 已完成单玩家 JOIN、reconnect 和 restart 验收。
- 尚未完成双客户端同时在线及大型服务器负载的完整测试矩阵。

## [1.0.1] - 2026-07-10

### 修复

- 修复 daily / weekly 周期刷新错误依赖现实日期的问题。
- 周期现在基于 Minecraft 主世界 `timeOfDay`；daily 默认按世界日刷新，weekly 默认按 7 个世界日刷新。
- 新周期只清理对应周期的 selected IDs、progress、completed、claimed 和 reroll nonce，另一周期不受影响。
- 声望、stats、rank 和 history 在周期刷新时保持不变。
- `/bounty reload` 在同一周期内保持当前任务选择，不会重新抽取。
- 新周期如果存在符合配额的替代任务，会尽量保证任务列表至少变化一个 taskId。

### 兼容性

- 新增 Minecraft 1.21.4 独立兼容构建：`daily-bounty-1.0.1-fabric-mc1.21.4.jar`。
- 保留 Minecraft 1.21.1 独立修复构建：`daily-bounty-1.0.1-fabric-mc1.21.1.jar`。
- 两个构建均已完成 clean build、`verifyModJar` 和人工游戏内测试。
- 不支持跨 Minecraft 版本混用 JAR，发布文件不包含 `sources.jar`。

## [1.0.0] - 2026-07-04

首个稳定服务端 MVP 版本，目标 Minecraft 1.21.1。

### 稳定功能

- `kill_entity`：统计玩家击杀指定实体的进度。
- `mine_block`：统计玩家挖掘指定方块的进度。
- `harvest_crop`：稳定统计成熟小麦、胡萝卜、土豆、甜菜根，瓜类果实及非根部甘蔗/竹子。
- 农业进度仅来自玩家成功破坏事件，每次最多增加 1；自然掉落、爆炸、活塞和连锁掉落不计。
- `submit_item`：通过 `/bounty submit <taskId> [amount]` 主动扣除精确物品并增加任务进度。
- `/bounty submitall` 批量处理当前未完成的物品上交任务，并汇总完成数、提交物品和缺少物品。
- 上交任务不依赖拾取或背包变化事件；第一版不支持 item tag，并忽略同物品 ID 的组件/NBT 差异。
- `fishing`：稳定采样原版 `Stats.FISH_CAUGHT` 增量，统计通过钓鱼竿成功钓到鱼的次数。
- fishing 第一版只支持 `#minecraft:fishes`，不区分鱼种，不统计宝藏或垃圾，也不使用背包差值。
- 独立 fishing tracker 在登录、reload、reset、reroll 时重建 baseline，避免历史统计重复计入。
- `explore_biome`：独立 tracker 每 100 tick 采样玩家当前位置的精确动态注册群系 ID。
- explore_biome 第一版不支持群系 tag、多群系集合、结构、距离或维度目标；无效 biome ID 会被友好跳过。
- `villager_trade`：独立采样原版 `Stats.TRADED_WITH_VILLAGER` 增量，第一版只支持 `target: "any"`，不筛选职业、物品、价格或等级。
- trade tracker 在登录、reload、reset、reroll 时重建 baseline，不补算历史交易。
- 独立的 daily / weekly 任务与刷新状态。
- item 奖励，背包满时掉落在玩家脚下。
- xp 奖励。
- `/bounty` 玩家指令及权限等级 2 的管理指令。
- 完成检查和防重复领取。
- 基于世界 `PersistentState` 的玩家进度保存。
- `config/daily_bounty/tasks.json` JSON 任务配置。
- 配置校验、错误配置安全回退及 `/bounty reload`。
- 权限等级 2 的 `/bounty reroll daily|weekly|all`，只为执行者重抽指定周期并清空对应旧状态。
- 每名玩家持久化 daily/weekly reroll 计数并混入确定性选择 seed；旧存档缺失时默认为 0。
- reroll 后的选择立即保存，退出重进、重启和 `/bounty reload` 均不会再次重抽。
- schema v3：平面 `dailyPool` / `weeklyPool` 加任务 `category`、分类槽位和 rewardProfile。
- 默认每日按战斗、采集、农业、钓鱼、探索、flex 六个槽位抽取 6 个任务。
- 默认每周按长期 1 个、flex 2 个抽取 3 个任务，不再强制每周探索和挑战。
- 分类候选不足时从所有未选有效任务 flex 补位，禁止重复 taskId；总候选不足时安全少显示。
- 确定性选择与已选 taskId 世界持久化；reload 不重抽。
- 45 个 daily、21 个 weekly 默认候选任务；trade、fishing、farming、combat、mining、exploration 和 challenge 均可进入周常 flex。
- `vanilla_balanced`、`vanilla_plus`、`modpack_support` 三个 rewardProfile，只使用原版物品。
- profile 中缺少 pool 时回退根 `rewardPools`；默认提供 14 个根回退池。
- 默认 challenge 周常复用 `kill_entity`，保留劫掠兽和远古守卫者；监守者、凋灵仍可手动配置。
- 默认移除蘑菇岛探索，以丛林替代；daily 繁花森林探索改为普通森林。
- `daily_fishing_8` 调整为 `daily_fishing_6`，铁锭上交从 8 个调整为 4 个。
- 牛、猪、羊、鸡狩猎改为 flex，不再占用固定 combat 槽。
- `modpack_support` 的 weekly_combat_hard 与 weekly_mining_hard 移除钻石并用基础材料和 XP 补偿；weekly_challenge 仍最多提供 1 个钻石。
- schema v2 保留原来的 kill/mine 配额选择器，不自动升级现有配置。
- 兼容无 `schemaVersion` 的旧 `daily` / `weekly` 固定配置。
- `/bounty mode` 只读模式信息命令。
- `/bounty board` 每日/每周聊天栏悬赏板，显示任务汇总、状态和进度。
- board 任务行新增中文分类；v2/legacy 缺失 category 时按 type 推断。
- 悬赏板 `[详情]`、`[领取]`、`[领取全部]` ClickEvent / HoverEvent 交互及手动命令提示。
- 所有任务的首次完成提示新增 `[领取奖励]` ClickEvent / HoverEvent；保留完整手动 claim 命令且不会自动领取。
- 悬赏板保持纯服务端实现，不要求独立服务器玩家安装客户端 GUI。
- `/bounty info <taskId>` 当前任务详情与奖励查看。
- `/bounty mode` 新增 schema、rewardProfile、配置类型、分类槽位、候选和有效候选统计。
- daily / weekly 单行状态和可领取指令提示。
- progress 的每日/每周分组、可领取和已领取汇总。
- claim 的当前进度与奖励明细提示。
- claimall 的任务数量和奖励合并汇总。
- 每名玩家、每个世界只显示一次的首次进入提示。
- 新增只在奖励成功领取后累计的悬赏声望；每日、普通每周、长期周常和挑战周常采用分级默认声望。
- 任务支持可选非负 `reputation` 字段覆盖默认声望规则。
- 新增持久化玩家统计：日/周/挑战/总完成数、分类完成数和最近已知玩家名。
- 新增“新手、铁牌、银牌、金牌、钻石牌、传奇”六档只读悬赏等级。
- 新增 `/bounty stats`、`/bounty rank`、`/bounty top`，以及权限等级 2 的 `/bounty stats <player>`。
- `claim` 与 `claimall` 显示声望收益；重复或失败领取不会重复累计。
- `/bounty board` 顶部显示等级和声望，`/bounty info` 显示任务声望。
- 声望、统计与排行榜兼容 schema v3、schema v2 和 legacy fixed，并随世界数据持久化。
- 新增持久化悬赏领取历史及 `/bounty history [page]` 分页指令。
- 权限等级 2 的管理员可用 `/bounty history <player> [page]` 查看在线玩家记录。
- `claim` 和 `claimall` 只在奖励成功领取后写入记录；批量领取按成功任务逐条记录。
- 每名玩家最多保留最新 50 条领取历史，超过上限自动删除最旧记录。
- 历史保存精简任务与实际奖励摘要，随世界数据重启保留；reload、reroll 不清除，reset 清空。
- 新增玩家级 `/bounty notify on|off|status`，提醒默认开启并随世界数据持久化。
- 新增延迟登录摘要，显示悬赏等级、声望、日周完成数和可领取数量。
- 新增至少 10 分钟冷却的可领取奖励提醒及 `[领取全部]` ClickEvent / HoverEvent。
- 新增在线 daily / weekly 周期刷新提醒，每名玩家每周期只发送一次，同时刷新会合并。
- reload 与 reroll 不会误触发周期刷新；任务刚完成时不会额外发送全局可领取提醒。
- `/bounty board` 与 `/bounty stats` 新增个人提醒状态。
- GUI 从箱子式菜单升级为轻量自定义面板 Screen，采用悬赏手册 / 公告板风格的深木色、皮革棕、黄铜边框和青绿色点缀。
- `/bounty gui` 与悬赏手册右键默认打开新自定义面板；`/bounty menu` 保留旧服务端 6 行箱子式菜单作为 fallback。
- 新 GUI 提供总览、每日任务、每周任务、任务详情、可领取、未完成、统计、历史、提醒和帮助页面。
- 新增自定义 GUI 纹理资源：主面板背景、导航/操作按钮纹理和分类图标 atlas。
- 新 GUI 单项领取、领取全部、物品提交和提醒设置通过网络请求复用现有 claim、claimall、submit 与 notify 服务逻辑。
- 新 GUI 优先展示中文目标、中文分类、中文任务类型、状态、进度、声望与奖励摘要，taskId 和 target 降级到次级信息。
- 修复自定义 GUI 因非整数纹理缩放或纹理采样导致的模糊问题；主面板、按钮和分类图标改为 1:1 分块/平铺绘制并显式禁用 blur。
- 优化 GUI 文字、按钮和任务卡片清晰度，避免主界面文字处在缩放矩阵中绘制。
- reload、reroll、reset 后新 GUI 通过刷新或重新打开读取最新服务端状态；全部原有命令继续保留。
- 旧箱子式 fallback 仍使用原版 `GENERIC_9X6` 容器类型，并保留只读展示、防取走/复制/吞物保护。
- 新增真实自定义物品 `daily_bounty:bounty_manual`（悬赏手册 / Bounty Manual），最大堆叠为 1。
- 悬赏手册使用自定义 2D 像素贴图、物品模型、双语名称与用途说明，右键打开新的自定义悬赏面板。
- 新增纸 ×3、皮革 ×2、绿宝石 ×1、铁锭 ×2 的工作台配方。
- 每名玩家每世界首次进入最多自动获得一本；已有手册不重复发放，背包满时安全掉落。
- 新增权限等级 2 的 `/bounty givebook`，reset 会清除首发记录以便重新测试。
- 新增管理员专用 `daily_bounty:bounty_editor`（悬赏编辑器），最大堆叠为 1，不进入创造物品栏、无配方、不自动发放。
- 新增权限等级 2 的 `/bounty giveeditor [player]`，用于给予整合包作者/服主的游戏内配置编辑器；执行者为玩家时必须处于创造模式，目标玩家也必须处于创造模式。
- 新增独立悬赏编辑器 GUI，与普通玩家 `/bounty gui` 完全分离；只有创造模式且权限等级 2 的玩家可获取、持有并通过编辑器物品右键打开。
- 非创造模式或非权限等级 2 玩家若通过原版 `/give` 等方式获得 `daily_bounty:bounty_editor`，背包中的编辑器会被自动移除。
- 编辑器界面已中文化，字段显示为任务ID、任务标题、任务说明、任务类型、任务分类、目标ID、目标数量、奖励池ID和声望；`type` / `category` 输入框与 JSON 保存值仍保持英文机器 ID。
- 编辑器新增任务类型选择器，显示中文名称与英文机器值，可选择 `kill_entity`、`mine_block`、`harvest_crop`、`submit_item`、`fishing`、`explore_biome` 和 `villager_trade`。
- 编辑器新增任务分类选择器，显示中文名称与英文机器值，可选择 schema v3 支持的 `combat`、`mining`、`farming`、`fishing`、`exploration`、`submit`、`trade`、`challenge`、`long_term` 和 `flex`。
- 编辑器新增 rewardPool 选择器和奖励预览，从当前 active rewardProfile 与根 `rewardPools` fallback 中读取已有奖励池；预览中文化常见物品和 XP，保存值仍为 rewardPool ID；新建和编辑奖励池由首页“奖励池管理”处理。
- 编辑器首页新增“奖励池管理”，支持新建、编辑、删除根 `rewardPools`，也支持新建、编辑、删除当前 active rewardProfile 内的 rewardPools；其它非当前 rewardProfile 原样保留。
- 修复奖励池新增/编辑后任务编辑页选择器仍混用旧 snapshot 的问题；奖励池管理页和“选择奖励池”现在都从临时 root/profile 奖励池状态实时合成列表，新增、编辑、删除后立即刷新，保存配置前仍不写文件。
- 编辑器新增物品选择器，可从当前游戏物品注册表中搜索并选择物品奖励，包括其它 Mod 的物品；保存到 `tasks.json` 的仍是 `minecraft:diamond` 或 `modid:item_id` 这类物品 ID。
- 编辑器新增目标ID选择器：`kill_entity` 使用实体注册表，`mine_block` 使用方块注册表，`submit_item` 使用物品 choice，`explore_biome` 使用服务端动态 biome registry，`harvest_crop` 提供稳定作物和全部方块两组，`fishing` 固定 `#minecraft:fishes`，`villager_trade` 固定 `any`。
- 目标选择器支持按显示名、完整 ID 和 modid 搜索，选择后只写回机器 ID；未知 target 仍允许手动输入，保存时只产生 warning，空 target 仍会拒绝。
- 编辑器新增独立“经验数量”输入框、XP 快捷值和已有 XP 奖励数量编辑，避免“添加经验”只能生成 `经验 ×1`。
- 编辑器奖励池列表会区分根奖励池、当前奖励档位、当前生效和被当前档位覆盖，保持 active profile 优先、root fallback 的原有语义。
- 编辑器新增“删除未引用奖励池”“清空根奖励池”“清空当前档位奖励池”三种危险操作，全部需要确认页并显示引用统计。
- 编辑器保存 payload 现在包含 rootRewardPools、activeProfileRewardPools 和 activeRewardProfileId，仍由服务端校验创造模式、权限、物品 ID、奖励数量和 schema v3 后再备份并写入 `tasks.json`。
- 编辑器支持 schema v3 `dailyPool` / `weeklyPool` 查看、滚动列表、新增、修改、删除确认、清空任务池确认和保存配置。
- 编辑器可修改 title、description、type、category、target、amount、rewardPool 和 reputation；新增任务可编辑 id，已有任务建议删除后重建 id。
- 每日任务池与每周任务池新增“清空任务池”，确认后只修改临时编辑状态；点击“保存配置”后才写入 `tasks.json`，清空 dailyPool 不影响 weeklyPool，反之亦然。
- 编辑器保留任务 direct rewards 只读信息，复杂奖励仍建议手动编辑 JSON。
- 编辑器保存请求由服务端重新校验权限、创造模式、schema v3、task id、任务类型、分类、target、amount、rewardPool warning 和 reputation。
- 保存前自动备份 `config/daily_bounty/tasks.json` 到 `config/daily_bounty/backups/tasks_yyyyMMdd_HHmmss.json`，保存成功后自动 reload，并修复玩家当前 selected taskIds，清理已删除任务的当前周期进度/完成/领取状态。
- schema v2 与 legacy fixed 配置在编辑器中提示只读/不支持，不会自动迁移或改写旧配置。
- GUI daily、weekly 与任务详情降低 taskId 优先级，新增中文目标和中文任务类型说明。
- 由于注册了自定义物品和客户端资源，独立服务器的加入客户端现在需要安装相同版本 Daily Bounty。

### Experimental

- `collect_item`：基于背包数量变化采样，不在默认配置中。
- `craft_item`：基于原版合成统计采样，不在默认配置中。

Experimental 功能不属于 1.0.0 的稳定承诺。
