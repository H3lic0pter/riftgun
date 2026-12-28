# 灼境集成与装修约定

以 25437ac 的冒险系统接入 1b0b4cd 的灼境，保留原分支历史。1.21.1 优先交付完整文明与装修功能，26.1.2 保留现有灼境功能并保证蚀海可用。两版共享可复用资产、语言与规划逻辑，版本 API 独立。保留已有经济、日灼与装备机制。1.21.1 的两条寻宝路线与进度见[灼境维度之宝](scorched/dimension-treasures.md)。

## 入口

仙人掌 4、向日葵 2、末影珍珠 1 和纸 1，100 tick，荧光果汁桶图标。独立冒险入口、实际探索解锁、随机限制和创造豁免沿用蚀海。初始建筑仅生成一次。原点沙漠 128 格，外至 256 格过渡，32 格内约 Y80 平整，避让地表设施。19×19 废弃石制勘探站，至少 7×7 遮阳区，不提供保护效果或喷溅水瓶。补给柜含聚落线索。每次从遮阳区重新找安全落点，损坏后依次尝试附近遮阳、普通安全地表，不修复玩家改动。

## 编辑

沿用 /riftgun debug。整城及地下通道以测试为主，单体、营地、遗迹和前哨可导出。道路、地基、聚落布局和兴衰逻辑仍由生成器负责。完整建筑与内饰两种模板，编号变体按种子稳定选择，内饰含空气。床与职业设施按模板布置，容器按原有奖励规则填充。默认装修不产生实体和奖励，preview 检查实际效果。展示区、站立识别与批量导出，草稿仅在本存档覆盖，内置模板作为回退。区分提示和阻止导出的错误。

## 性能与安全

按区块自然生成，不同步载入相邻区块。限制布局缓存与模板解析次数。编辑分批执行，提供状态、取消和限定范围清理，覆盖已有方块需 force，整城无撤销。仅创造模式管理员可用。

## 实际装修流程

在创造模式、具有管理员权限的测试存档中，飞到空旷处。默认向前生成，脚下高度是样板锚点高度。先执行第一条，改完内饰再从后两条里选一条。

```mcfunction
/riftgun debug spawn scorched/showcase seed 12345
/riftgun debug export here
/riftgun debug export showcase
```

展示区为 45×9×35，共 4 列 3 排。站进目标建筑执行 `export here` 可保存单栋。批量导出只处理本次展示区里改过的样板。默认只替换室内，清空家具的位置也会生效。要改外墙、地板、屋顶，使用 `export here building` 或 `export showcase building`。展示区告示牌和间隔不导出。房屋朝南，生成时随地块旋转，小摊位会裁剪到实际占地。不要扩大固定规格的样板。

| 样板 | 用途 |
| --- | --- |
| house、narrow_house | 普通民居、窄民居 |
| farm、store、mason、forge | 农场、仓库、石匠铺、锻造铺 |
| market、water、mine、shrine | 市场、水务所、矿务所、神龛 |
| shop、stall | 池边店铺、摊位 |
| outpost | 原点勘探站，须保留一个补给柜及中心可遮阳落点 |
| survey_camp、survey_camp/02（废弃）、refuge、unfinished、crypt | 勘探营地、避难所、未完工遗迹、墓室，楼梯井保留 |
| sealed_reservoir | 蓄水洞穴，保留地下水及洞壳 |
| stone_passage、settlement_mine | 直线测试样段，实际线路、坡度与接缝由生成器决定，不读取样段覆盖 |

### 单栋与变体

```mcfunction
/riftgun debug spawn scorched/house builtin
/riftgun debug export scorched/house/02
/riftgun debug spawn scorched/house/02 preview
/riftgun debug spawn scorched/outpost
/riftgun debug export scorched/outpost
```

在对应样板生成后再编辑和导出。生成命令可接锚点坐标、`builtin`、`preview`、`force`，固定种子用结尾的 `seed 12345`。builtin 忽略存档草稿。preview 用于检查放置和战利品，不更新编辑选区。整城预览用于检查居民、破损及奖励分配。瞄准容器使用 `/riftgun debug loot scorched/household` 或 `/riftgun debug loot scorched/outpost` 设置战利品，`/riftgun debug loot clear` 清除。1.21.1 城内样板直接放置石柜标记，同栋所有柜位一起判定并使用职业奖励。普通民居和神龛不参与抽取。宝库使用工作站和石柜的位置，详见[奖励规则](scorched/ruin-rewards.md)。

默认民居文件为 `scorched/house/01.nbt`，完整建筑为 `scorched/house/building/01.nbt`。同一编号完整建筑优先。状态专用文件如 `scorched/house/dead/02.nbt` 优先于通用组。未提供模板时回退程序生成。导出成功后在当前世界立即可用，手动替换文件后执行 `/reload`。仅影响之后生成的区块，已有建筑不重建。建议在新测试世界检查自然生成，避免跨区块新旧模板混搭。

存档目录为 `generated/riftgun/structures/scorched/`。定稿后按相对路径放入 `src/main/resources/data/riftgun/structure/scorched/`。含版本独有方块的模板放在对应版本的资源目录。不要把整个测试存档提交到仓库。

### 整城预览

```mcfunction
/riftgun debug spawn scorched/city medium thriving ring 12345
/riftgun debug status
/riftgun debug cancel
```

规模可选 small、medium、large。状态可选 thriving、declining、abandoned、dead。布局可选 ring、canyon、terraces、pillars、twin。预览在玩家上方分批生成，范围必须已加载，包含实际居民和奖励。建议在空白世界先用 small 测试。整城不支持导出和撤销。

`/riftgun debug bounds` 切换选区显示。`/riftgun debug clear force` 只清除当前固定尺寸的城内单栋或展示区。强制覆盖会清空目标区域，取消任务只停止后续操作。
