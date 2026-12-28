# 灼境美术索引 · NeoForge 1.21.1 与 26.1.2

## 人造太阳和星夜之镜

太阳的方块轮廓、悬浮、旋转、日珥及光柱分别由 [26.1.2 的 SolarRenderer](../../versions/26.1.2/src/main/java/dev/riftgun/client/render/SolarRenderer.java) 和 [1.21.1 的 SolarRenderer](../../versions/1.21.1/src/main/java/dev/riftgun/client/render/SolarRenderer.java) 绘制。方块 JSON 只设置粒子材质。手持物品有独立的图标。

镜面模型可以直接用 Blockbench 打开。褪色版继承同一几何体。修改厚度时同步检查 [StarMirror.java](../../src/main/java/dev/riftgun/scorched/relic/StarMirror.java) 的碰撞箱和渲染器中的镜面高光高度。[star_mirror.png.mcmeta](../../src/main/resources/assets/riftgun/textures/block/star_mirror.png.mcmeta) 控制云影与星光动画，原图纵向排列 24 帧，每帧 32×32。水面投影与镜面高光是独立图层。

| 对象 | 模型 | 贴图 |
|---|---|---|
| 太阳本体、断电、日珥 | [artificial_sun.json](../../src/main/resources/assets/riftgun/models/block/artificial_sun.json) | [artificial_sun.png](../../src/main/resources/assets/riftgun/textures/block/artificial_sun.png)、[cold_sun.png](../../src/main/resources/assets/riftgun/textures/block/cold_sun.png)、[corona.png](../../src/main/resources/assets/riftgun/textures/block/corona.png) |
| 太阳物品 | [artificial_sun.json](../../versions/1.21.1/src/main/resources/assets/riftgun/models/item/artificial_sun.json)、[26.1.2](../../versions/26.1.2/src/main/resources/assets/riftgun/models/item/artificial_sun.json) | [artificial_sun.png](../../src/main/resources/assets/riftgun/textures/item/artificial_sun.png) |
| 聚光器和光束 | [solar_concentrator.json](../../src/main/resources/assets/riftgun/models/block/solar_concentrator.json)、[dormant_lens.json](../../src/main/resources/assets/riftgun/models/block/dormant_lens.json) | [solar_concentrator.png](../../src/main/resources/assets/riftgun/textures/block/solar_concentrator.png)、[dormant_lens.png](../../src/main/resources/assets/riftgun/textures/block/dormant_lens.png)、[lens_cap.png](../../src/main/resources/assets/riftgun/textures/block/lens_cap.png)、[solar_beam.png](../../src/main/resources/assets/riftgun/textures/block/solar_beam.png) |
| 镜面和侧边 | [star_mirror.json](../../src/main/resources/assets/riftgun/models/block/star_mirror.json) | [star_mirror.png](../../src/main/resources/assets/riftgun/textures/block/star_mirror.png)、[mirror_side.png](../../src/main/resources/assets/riftgun/textures/block/mirror_side.png) |
| 镜面高光和水面投影 | [SolarRenderer.java](../../versions/1.21.1/src/main/java/dev/riftgun/client/render/SolarRenderer.java) | [reflection.png](../../src/main/resources/assets/riftgun/textures/block/reflection.png)、[star_projection.png](../../src/main/resources/assets/riftgun/textures/block/star_projection.png) |
| 褪色镜框 | [faded_star_mirror.json](../../src/main/resources/assets/riftgun/models/block/faded_star_mirror.json) | [faded_star_mirror.png](../../src/main/resources/assets/riftgun/textures/block/faded_star_mirror.png) |
| 褪色镜框物品 | [faded_star_mirror.json](../../src/main/resources/assets/riftgun/models/item/faded_star_mirror.json) | 继承方块模型 |
| 夜晚满瓶和空瓶 | [last_night.json](../../versions/1.21.1/src/main/resources/assets/riftgun/models/item/last_night.json)、[empty_night.json](../../src/main/resources/assets/riftgun/models/item/empty_night.json) | [last_night.png](../../src/main/resources/assets/riftgun/textures/item/last_night.png)、[empty_night.png](../../src/main/resources/assets/riftgun/textures/item/empty_night.png) |

## 工作方块

矿石分拣台、石质栽培台和果浆贴图存放在共享资源目录。水务台、石制压榨桶的桶体和十档模型也由两个版本共享。原版高炉和切石机继续使用原版资产。

| 对象 | 模型 | 贴图 |
|---|---|---|
| 石柜 | [stone_cabinet.json](../../src/main/resources/assets/riftgun/models/block/stone_cabinet.json) | [stone_cabinet.png](../../src/main/resources/assets/riftgun/textures/block/stone_cabinet.png)、[stone_cabinet_top.png](../../src/main/resources/assets/riftgun/textures/block/stone_cabinet_top.png) |
| 铜饰石柜 | [copper_cabinet.json](../../src/main/resources/assets/riftgun/models/block/copper_cabinet.json) | [copper_cabinet.png](../../src/main/resources/assets/riftgun/textures/block/copper_cabinet.png)、[copper_cabinet_top.png](../../src/main/resources/assets/riftgun/textures/block/copper_cabinet_top.png) |
| 石床 | [stone_bed.json](../../src/main/resources/assets/riftgun/models/item/stone_bed.json)、[stone_bed_head.json](../../src/main/resources/assets/riftgun/models/block/stone_bed_head.json)、[stone_bed_foot.json](../../src/main/resources/assets/riftgun/models/block/stone_bed_foot.json) | 原版磨制安山岩、砂岩顶面和白色羊毛 |
| 水务台 | [water_desk.json](../../src/main/resources/assets/riftgun/models/block/water_desk.json) | [water_desk.png](../../src/main/resources/assets/riftgun/textures/block/water_desk.png)、[water_desk_top.png](../../src/main/resources/assets/riftgun/textures/block/water_desk_top.png) |
| 矿石分拣台 | [ore_sorter.json](../../src/main/resources/assets/riftgun/models/block/ore_sorter.json) | [ore_sorter.png](../../src/main/resources/assets/riftgun/textures/block/ore_sorter.png)、[ore_sorter_top.png](../../src/main/resources/assets/riftgun/textures/block/ore_sorter_top.png) |
| 石质栽培台 | [berry_table.json](../../src/main/resources/assets/riftgun/models/block/berry_table.json) | [berry_table.png](../../src/main/resources/assets/riftgun/textures/block/berry_table.png)、[berry_table_top.png](../../src/main/resources/assets/riftgun/textures/block/berry_table_top.png) |
| 石制压榨桶 | [stone_press_0.json](../../src/main/resources/assets/riftgun/models/block/stone_press_0.json)、[stone_press_9.json](../../src/main/resources/assets/riftgun/models/block/stone_press_9.json) | [stone_press.png](../../src/main/resources/assets/riftgun/textures/block/stone_press.png)、[stone_press_inner.png](../../src/main/resources/assets/riftgun/textures/block/stone_press_inner.png)、[stone_press_rim.png](../../src/main/resources/assets/riftgun/textures/block/stone_press_rim.png) |
| 果浆和果汁 | [装填状态映射](../../src/main/resources/assets/riftgun/blockstates/stone_press.json) | [crushed_berries.png](../../src/main/resources/assets/riftgun/textures/block/crushed_berries.png)。满桶使用原版 water_still 动画和[发光果汁的染色](../../versions/1.21.1/src/main/java/dev/riftgun/client/ClientModEvents.java) |

桶体模型按填充量编号。[0](../../src/main/resources/assets/riftgun/models/block/stone_press_0.json)、[1](../../src/main/resources/assets/riftgun/models/block/stone_press_1.json)、[2](../../src/main/resources/assets/riftgun/models/block/stone_press_2.json)、[3](../../src/main/resources/assets/riftgun/models/block/stone_press_3.json)、[4](../../src/main/resources/assets/riftgun/models/block/stone_press_4.json)、[5](../../src/main/resources/assets/riftgun/models/block/stone_press_5.json)、[6](../../src/main/resources/assets/riftgun/models/block/stone_press_6.json)、[7](../../src/main/resources/assets/riftgun/models/block/stone_press_7.json)、[8](../../src/main/resources/assets/riftgun/models/block/stone_press_8.json)、[9](../../src/main/resources/assets/riftgun/models/block/stone_press_9.json)。0 为空桶，1 到 8 为果浆，9 为果汁。

## 天空和日蚀币

- [日蚀币](../../src/main/resources/assets/riftgun/textures/item/eclipse_coin.png) 使用 16×16 透明画布，由 [eclipse-coin.mjs](../../tools/eclipse-coin.mjs) 生成。
- 1.21.1 的次日由 [SecondSunRenderer.java](../../versions/1.21.1/src/main/java/dev/riftgun/client/render/SecondSunRenderer.java) 在运行时直接引用 `minecraft:textures/environment/sun.png`。亮面按相位裁切，暗红面直接叠在天空上。资源包替换原版太阳时，建议保留中心占整张纹理四分之一边长的比例。
- [ScorchedSunSprites.java](../../tools/ScorchedSunSprites.java) 只生成 26.1.2 的八相资源。

## 手改须知

普通构建直接打包 PNG。单独执行 [scorched-relics.mjs](../../tools/scorched-relics.mjs) 或 [scorched-workstations.mjs](../../tools/scorched-workstations.mjs) 会分别重新生成维度之宝或工作方块贴图，覆盖同名文件。手改后请保留自己的 PNG，或将改动同步回对应脚本。


## 村民与物品

两版共用[村民职业服装](../../src/main/resources/assets/riftgun/textures/entity/resident)。26.1.2 使用独立的[村民生物蛋贴图](../../versions/26.1.2/src/main/resources/assets/riftgun/textures/item/scorched_villager_spawn_egg.png)，与蚀海两种生物蛋共用 16 × 16 画布规格。1.21.1 继续由注册时的两种颜色着色。

26.1.2 的[最后的夜晚物品定义](../../versions/26.1.2/src/main/resources/assets/riftgun/items/last_night.json)根据模型数据选择空瓶或满瓶。两版共用瓶身贴图。
