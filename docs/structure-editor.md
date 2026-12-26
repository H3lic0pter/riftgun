# 采酸平台与建筑编辑指令

适用于 RiftGun 1.21.1。需要创造模式和 2 级指令权限，单人世界请开启作弊。指令在游戏聊天栏输入，名称和选项支持 Tab 补全。

## 改一次平台

1. 飞到一片空旷地带。建议在平坦世界地面上方至少 12 格操作，给平台底部留出空间。
2. 输入 `/riftgun debug spawn acid_platform`。平台出现在前方，默认主甲板就在脚下这一层。等聊天栏显示锚点和范围后再动工。
3. 在绿色边框内修改建筑。喷壶和剪刀的位置各有一个 DATA 结构方块。保留它们，或者用下文的标记指令重新放置。两座罐在编辑状态下密封，平台下方不附带整片酸海。
4. 输入 `/riftgun debug export acid_platform`。等聊天栏报告导出成功。再次进世界后可以接着用原选区。
5. 换到空地，输入 `/riftgun debug spawn acid_platform preview`。检查展示框、战利品和随机破损。预览会在世界中放置真实方块和实体，可能发生酸液泄漏。预览保留上一次的编辑选区。

三个常用变体可以组合，坐标指向主甲板中心。内置模板为 39 × 40 × 39，锚点相对最小角偏移 (19, 11, 19)。

```mcfunction
/riftgun debug spawn acid_platform ~ ~ ~25
/riftgun debug spawn acid_platform builtin
/riftgun debug spawn acid_platform 0 100 0 builtin preview
```

默认优先读取本存档同名文件。`builtin` 忽略存档草稿，使用当前数据包中的正式模板。新生成的自然平台始终使用正式模板，旧区块不会重建。查找自然平台可在蚀海执行 `/locate structure riftgun:acid_platform`。

**覆盖风险**　默认检查整个选区，发现固体建筑、方块实体或展示框就停止。水、酸液等流体与可替换方块可被覆盖。添加 `force` 会跳过检查，清除范围内的展示框并覆盖模板所占位置的容器及其内容。模板不保存空气，旧建筑可能残留。预览支柱会在选区下方延伸至地面。没有撤销指令，建议在独立测试世界操作。

## 调整范围和另存

| 指令 | 用途 |
| --- | --- |
| `/riftgun debug bounds` | 切换本人可见的选区边框，并打印两角坐标 |
| `/riftgun debug expand north 5` | 向北扩 5 格，原锚点不动。方向可用 north、south、east、west、up、down |
| `/riftgun debug export designs/rig_v2` | 按当前范围另存，保留锚点 |
| `/riftgun debug export shed ~-5 ~ ~-5 ~5 ~8 ~5` | 用两个对角点选取新建筑，包含端点。导出后成为当前选区 |
| `/riftgun debug spawn shed` | 放置已导出的建筑，普通建筑默认以底面中心定位 |

名称使用小写字母、数字、下划线、短横线或分目录，省略扩展名。文件位于服务器存档的 `generated/riftgun/structures/<名称>.nbt`。覆盖前在同目录备份为 `<名称>.nbt.<随机编号>.bak`。如需恢复，可把备份复制为新的 `.nbt` 文件，再用新名称生成。正式发布的模板位于 `versions/1.21.1/src/main/resources/data/riftgun/structure/acid_platform.nbt`。确认效果后再替换正式资源并构建。平台的储罐、支柱和钻杆按甲板相对坐标处理，移动它们或扩大正式结构范围时需同步检查生成代码。平台专用处理仅匹配 `acid_platform`。自然生成与预览时，主甲板下方第 8 格及以下的工业钢板全部锈蚀，包含支柱和钻杆。编辑时保留原始材质。

## 标记奖励和容器

- `/riftgun debug marker sprayer` 给予喷壶标记。右击实心墙的侧面，展示框朝向随墙面确定。平台预览要求恰好一个喷壶标记，会生成一把装满 1 桶酸液、可喷 25 次的喷壶。
- `/riftgun debug marker tool_frame` 以相同方式放置剪刀标记。
- `/riftgun debug loot storage` 瞄准 8 格内的空箱或空桶设置战利品。双箱任意一半都可以。编辑时只在一侧记录整箱标记。自然生成和预览时，`storage` 的 3～7 次抽取会随机分到两侧，每侧至少一次。编辑状态下开箱不会消耗这张表。避免往已标记容器里手放物品，导出时随机战利品会替代它们。
- `/riftgun debug loot clear` 清除所指容器的表，之后可手放固定物品。
- `/riftgun debug marker loot:storage` 给予战利品标记。直接右击容器可绑定表。放在空位会在预览时变成战利品木桶。

| 表名 | 典型物资 |
| --- | --- |
| storage | 储物间四个双箱，每个整箱抽 3～7 次，以杂物为主，低概率有水肺药水、酸液桶或望远镜 |
| stores | 桶、锁链、铁粒、铜锭、煤炭 |
| workshop | 铁锭、铜锭、红石、铁镐、剪刀 |
| maintenance | 维修用金属、红石、铁斧、锁链 |
| lab | 玻璃瓶、酸液桶、水肺药水 |
| quarters | 食物、奶桶、水肺药水 |
| control | 纸、指南针、望远镜、红石 |

后六张表各抽 2～4 次。所有平台容器战利品均排除工业钢板、锈蚀钢板和工业格栅。

## 编辑限制

支持单调色板结构 NBT、方块状态及方块实体数据。跳过空气、结构空位和实体。普通展示框、盔甲架、生物不会导出。平台额外跳过甲板下 8 格及以下的酸液和所有流动酸液。请在编辑版本上修改，避免把预览里的损坏和已开箱物品固化。

每轴最多 128 格，最多 262,144 个有效方块。区块须已加载。放置和采集分多个 tick 执行，读写与压缩在后台完成。操作期间请保持在附近，等待成功消息后再切换维度、退出或继续编辑。

## 蚀海遗宫

在蚀海用 `/locate structure riftgun:acid_labyrinth` 搜索自然遗迹。建议先在单独的创造世界编辑。下列指令沿用上文的位置、`builtin`、`force`、边框与权限规则。

```mcfunction
/riftgun debug spawn acid_labyrinth
/riftgun debug spawn labyrinth/core
/riftgun debug marker core
/riftgun debug export labyrinth/core
/riftgun debug spawn acid_labyrinth preview
```

- 第一条在前方生成一座随机的干燥样本。坐标锚点为底面中心，含入口尖塔的建筑 XYZ 为 39 × 30 × 39。建议在空中施工，干燥模式不会抽走原有流体。
- 第二条单独放置核心大厅的内饰。房间不含外墙、地板和天花板，建议在创造飞行状态下查看。保留最外圈净空供随机通道接入。
- 仅在移动酸核时需要第三条。拆掉旧的 DATA 结构方块，持标记右击实心背板的侧面。保留恰好一个标记和正面通路。
- 第四条覆盖当前存档的房间草稿。完整迷宫按种子组装，不能直接覆盖为同名固定模板。整栋要留档可以另存其他名字。
- 第五条在新位置随机生成带真实酸液、虫蚀、藏宝箱和酸核的预览。非和平难度每层还会生成 3～5 只酸蚀溺尸，干燥样本和独立房间不会生成守卫。**入口会流出酸液**，请远离建筑和生物。预览不改变当前编辑选区。加 `builtin` 可忽略各房间的存档草稿。
- 自然生成只读取正式资源。房间定稿后，将相应 NBT 放入 `versions/1.21.1/src/main/resources/data/riftgun/structure/labyrinth/` 并重新构建。不要将整个随机迷宫替换成某一间房。

| 名称 | XYZ 尺寸 | 备注 |
| --- | --- | --- |
| `labyrinth/core` | 13 × 9 × 13 | 一个酸核标记 |
| `labyrinth/treasure` | 8 × 4 × 8 | 单箱，瞄准空箱执行 `/riftgun debug loot labyrinth` |
| `labyrinth/shaft` | 8 × 9 × 8 | 跨层竖井 |
| `labyrinth/pillars`、`labyrinth/shrine`、`labyrinth/rubble`、`labyrinth/nest` | 8 × 4 × 8 | 石柱、祭祀、坍塌、虫巢内饰 |

导出时会检查房间尺寸、周边净空、奖励数量、背板和奖励通路。编辑时请使用普通深蚀砖，预览与自然生成会按区域替换部分砖。
