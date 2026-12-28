# 裂隙传送枪的冒险系统维护说明

玩法与数据包格式见[冒险维度入口设计](adventure-dimension-access-design.md)。本文记录两个 Minecraft 版本共享的实现边界。

## 新增维度时

1. 添加维度定义和解析配方。解析仪与 JEI 共同使用服务端判定的有效配方 ID。检查缺失维度、无效材料 Tag 和堆叠上限。
2. 将不允许作为初始落脚点的方块加入 `riftgun:unsafe_adventure_landing`。这个 Tag 只检查脚下方块。液体、头部空间、边界和危险方块仍由落点检查处理。
3. 如果需要不同的落点算法，在 `LandingSearch` 中实现采样与检查。区块票据、超时取消和最终开门留给 `RandomRiftManager`。
4. 天然建筑在 `adventure.structure`，生物在 `adventure.entity`，探索进度在 `adventure.progression`，编辑命令和选区在 `adventure.editor`。跨版本玩法优先放在共享源码，注册和序列化按实际 API 差异适配。

编辑指令树、权限检查、选区操作和双箱标记由共享的 `BuildCommands` 处理。两版 `EditorEvents` 负责 NeoForge 事件接入。灼境遗迹和通道的存档编号由 `DigKind.savedId` 固定，调整模板半径、锚点或列表顺序时不要改动编号。已生成的结构分片继续使用存档里的半径。

## 数据与缓存

| 数据 | 所有者 | 刷新条件 |
|---|---|---|
| 有效配方 | AnalysisCatalog | 每个服务器按维度定义快照构建，服务器停止时清除 |
| 已解锁入口、已探索维度 | AdventureAccess | 玩家持久化数据中的独立标志 |
| 入口列表和图标目录 | AdventureNotes | 定义快照或玩家权限变化时重建 |
| 置顶和选中状态 | PortalPlayerData | 存档只写入口置顶 ID 和通用选中 ID，读档时先恢复入口再校验引用 |
| 搜索中的玩家数据 | 单次 Search | PortalDataStore 保存时替换根标签，搜索检查引用变化，开门前重新读取 |
| 结构房间 | BuildTemplate | 按 ResourceManager 缓存内置模板，编辑草稿直接读文件 |
| 灼境勘探图 | ChartRequests | 确认无目标时在地图上显示提示，失败结果缓存 1,200 tick。持有地图可自动重试，找到目标后撤销提示 |
| 材料虚影与搜索词 | AnalyzerScreen | 切换配方时清空虚影，资源重载时清空双语索引 |

修改玩家数据要通过 `PortalDataStore.save`，避免原地修改原有根标签。客户端快照包含完整入口，服务端从解锁记录重新生成入口，不使用客户端提供的入口坐标。

## 性能回归

两个版本的 GameTest 使用 `tools/acid-gametest`。测试服务器使用临时世界。压力场景会生成实体、摆放酸液并创建地图。

- `AdventureTest` 检查 100 台机器共享同一个目录，覆盖持久化、旧版入口置顶迁移和重新上锁。
- `StressChecks` 测试 512 个目标与 24 个重叠酸雾，检查覆盖和原始到期时间。另用 12 只蠹虫测试被阻挡的寻路。
- `MapChecks` 检查四个朝向的模板分片、128 × 128 地图完整性和两轮相同坐标的定位。GameTest 世界禁用天然建筑时，测试直接调用候选查询，正常战利品生成仍检查世界设置。

日志中的耗时是一次测试的累计值。酸雾每个维度每 tick 使用 1.5 ms 软预算，地图绘制为 2 ms。原版实体查询、一次检测分片或单行绘图可以超过预算。压力测试在同一测试步骤内重复调用处理函数，不能据此推算多人服务器 TPS。
