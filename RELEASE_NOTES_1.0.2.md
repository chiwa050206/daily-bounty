# Daily Bounty 1.0.2

Daily Bounty 1.0.2 是面向 Minecraft 1.21.7 的稳定性与可靠性更新。

## Highlights

- 提升玩家自定义 GUI 历史分页、管理员编辑器配置保存和玩家档案重置的可靠性。
- 修复 Minecraft 1.21.7 下悬赏手册配方无法加载的问题。
- 保留服务端权威的任务进度、领取、奖励、声望和持久化流程。

## Fixes

- 修复自定义 GUI 的领取历史分页跳过记录及产生空尾页的问题。
- 编辑器现在先写入并验证同目录临时配置，创建唯一备份，优先原子替换，并在替换或 reload 失败时尝试恢复旧配置。
- `/bounty reset <player>` 现在完整恢复玩家的悬赏档案，包括 daily/weekly reroll nonce、welcome、Manual 首发资格、通知状态、统计和历史，并重建当前周期任务。
- 更新悬赏手册 recipe ingredient 为 Minecraft 1.21.7 接受的格式。

## Verified Features

- Minecraft 1.21.7 / Fabric。
- 七种稳定任务类型：击杀、挖掘、收获、物品上交、钓鱼、群系探索和村民交易。
- 玩家独立的 daily/weekly 选择、进度、领取、奖励、声望、统计与历史。
- Custom GUI、legacy 9×6 menu、chat fallback 和 Bounty Manual。
- schema v3、v2 与 legacy 配置兼容；旧配置不会被强制自动迁移。
- 管理员 Editor 的任务 CRUD、target selector、reward pool 和 recoverable save。
- Fabric dedicated server 单玩家 JOIN、reconnect、restart 和正常停服。

## Installation

- Minecraft 1.21.7
- Fabric Loader（使用 0.19.3 验收）
- Fabric API `0.129.0+1.21.7`
- Java 21
- 客户端和服务端均需安装 Daily Bounty 1.0.2 与对应的 Fabric API。

使用 `daily-bounty-1.0.2-fabric-mc1.21.7.jar`。不要把这个 JAR 用于其它 Minecraft 小版本。

## Upgrading

1. 备份世界，尤其是主世界的 `data/daily_bounty.dat`。
2. 备份 `config/daily_bounty/tasks.json`。
3. 移除旧 Daily Bounty JAR，换成对应 Minecraft 1.21.7 的 1.0.2 JAR。
4. 保持客户端与服务端的 Daily Bounty、Fabric API 和 Minecraft 小版本一致。

现有 schema v2 或 legacy 配置仍会按兼容路径加载，不会被强制自动迁移为 schema v3。

## Known Limitations

- 尚未完成双客户端同时在线的数据隔离、管理员操作及较大玩家数量的完整负载测试矩阵。
- Experimental `collect_item` / `craft_item` 不属于稳定默认功能。
- `villager_trade` 当前只支持 `target: "any"`，不筛选职业或交易内容。
- `fishing` 当前稳定 target 为 `#minecraft:fishes`，按原版 `FISH_CAUGHT` 统计增量，不区分鱼种，也不统计宝藏或垃圾。
