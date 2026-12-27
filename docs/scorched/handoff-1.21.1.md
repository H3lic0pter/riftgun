# 灼境地下世界交接 · NeoForge 1.21.1

隧道阶段的功能基线为 `3ae02b6`。开发分支 `feature/scorched-underground` 从 `feature/scorched-dimension` 的 `2c6056f` 分出，到功能基线共有 18 个提交。继续开发时从当前分支接手。本文只记录 1.21.1 的交付情况，早期双版本验收见[交付与实测](release.md)的「旧版记录」。共享源码和资源的改动可能影响 26.1.2，近期未复验该版本。

## 无人聚落与探索奖励

设计提交 `131cf19`，详见[遗迹与光影行者](ruin-rewards.md)。仅验收 NeoForge 1.21.1。新建种子 `345903` 或探索新区域，已生成的建筑和现有石柜物资不回填。旧石柜默认标题修复、无人城自然刷怪规则与装备效果不要求重建世界。

| 旁观取景点 | 灼境内传送 |
| --- | --- |
| 大型死亡环城 | `/tp @s 6104.5 -36 -3707 0 14` |
| 中型死亡环城 | `/tp @s -6999.5 5 -7503.5 0 13` |
| 上述环城的水务所宝库 | `/tp @s -7006.5 3 -7511.5 180 22` |
| 中型废弃环城 | `/tp @s -3783.5 -6 -5733 0 12` |

- 照片在 `../artifacts/scorched-ruins-1.21.1/`，仅宝库开启夜视。取景点有悬空位置，先切旁观。未取用的原版战利品表容器需要退出旁观再开。
- `CabinetPlan` 按聚落种子确定柜子分布。普通聚落、营地和矿道不再放空柜。废弃城只在一个普通柜抽地图。死亡城第一个水务所的铜饰柜按规模抽书，并独立抽地图与喷溅水瓶。其他铜饰柜使用基础宝库表。战利品表在 `versions/1.21.1/src/main/resources/data/riftgun/loot_table/chests/scorched/`。
- 首次取用地图战利品时运行原版 exploration_map，搜索半径 2 个结构区域，允许已有区块。目标偏移到起始区块中心。找不到目标时保留空地图。装备测试命令为手持靴子执行 `/enchant @s riftgun:twilight_strider 2`。
- `RuinChecks` 验证石柜标题与命名、地图标记与实际蓄水洞穴、书本附魔、样本遗迹的柜子及刷怪笼、怪物候选列表、换档延迟、装备脱卸和三格平台跳跃。刷怪权重是候选权重，尚未统计长期实际怪物数量。未做跨服或第三方附魔模组兼容性实测。

## P9～P14 灼境文明

设计先行提交 `0c68131`。岗位、交易表、配方与遗迹掉落详见[灼境文明](civilization.md)。只面向 1.21.1 新世界。原有居民不会换成新实体，旧压榨台也不做迁移。旧版本的压榨台资源已隔离到对应版本目录。

- 在种子 `345903` 执行 `/execute in riftgun:scorched_world run tp @s 1593.5 -12 84.5 0 12` 看农场。水务所使用 `/execute in riftgun:scorched_world run tp @s 1578.5 -12 71.5 90 9`。在工作时段等待居民认领岗位。首轮实拍的中型聚落共 13 人，13 人认床，2 名果农和 1 名水务官。职业随寻路与时间变化。
- `WetBottleMixin` 在原版清水喷溅后处理命中，`Wetness` 接入 `ScorchedWorld.tick`。浸水在原版药效递减之前续时，实际留存 400 tick。日灼与真实火焰仍使用独立计时。
- `ScorchedVillager` 继承原版作息和升级，`Residents` 限制岗位，`LocalTrades` 决定各级商品与日蚀币定价。选取部分贵重交易时使用居民 UUID，存档重载不会重抽。压榨进度和漏斗槽位在 `PressInventory`。新增贴图通过 `tools/civilization_art.py` 生成。
- `CivilizationChecks` 使用单独加载的灼境区块检查喷溅、浸水、交易、职业隔离及压榨。随下方 GameTest 运行。正式构建须移除测试用 init 脚本。

本轮验收通过 768 项 JUnit 测试、隔离服务端 GameTest 和独立正式构建。2 万组规划覆盖了各规模和布局的水务所分布。客户端复拍了农场、水务所和三套职业服饰，职业合影使用临时摆位。构建产物与实拍在 `../artifacts/scorched-civilization-1.21.1/`。未连续观察多代自然繁殖或长期经济平衡。

## 接手先做什么

1. 在本机独立克隆 `D:\agents\codex\rickgun` 运行 `git status -sb`、`git log -1 --oneline` 和 `git remote -v`。这里的 `origin` 指向本机另一份仓库 `C:\RIP_D\Codes\Java\rickgun`。当前交付为本地提交，尚未合并或推送。
2. 使用 JDK 21、Minecraft 1.21.1、NeoForge 21.1.140。新建开启结构生成、允许命令的世界，种子用 `345903`。旧区块不会回填，跨新旧边界的聚落和隧道可能错位。复验时不要覆盖玩家存档。
3. 优先重走下面这条城际线路。其他聚落、勘探营地、蓄水洞穴和未完成聚落的取景坐标见[交付与实测](release.md)顶部的 1.21.1 小节。

## 最近一次反馈与处理结果

玩家反馈隧道始终没有连到另一座城。旧版把本地矿道和城际线都归入 `stone_passage`，入口也难以区分。改动前抽测的三条正常或维护不足的城际线路均可通行。**没有拿到玩家原存档的种子和断点坐标，无法确认那条具体线路为什么中断。**

`3ae02b6` 将本地矿道拆到 `riftgun:settlement_mine`。它有采掘面、短支路和尽头。新生成的 `riftgun:stone_passage` 只包含城际段，最后生成，避免共线处的矿道覆盖城际路面。入口两侧有蛙明灯，沿黄色陶瓦线走，岔口认黄线。定位命令返回 96 格分段的起始区块，可能离实际通道有一段距离。

在上述新世界中，先切旁观模式。以下两条传送命令分别面向隧道内，复走时只需执行第一条传送命令。

```mcfunction
/gamemode spectator
/execute in riftgun:scorched_world run tp @s 282.5 8 248.5 -90 9
/execute in riftgun:scorched_world run tp @s 810.5 -3 168.5 90 9
```

从衰落环城东门向东走，到 X=544 左转向北，到 Z=168 右转向东，抵达繁荣峡谷。客户端检查了从 X=284 到 X=808 的黄线路面和两个转角，包含南北走向的 80 格位移，未发现缺口。

若再次收到断路反馈，先记录模组版本、种子、入口和断点 XYZ、是否有双灯和黄线、区块是否在更新前生成。先排除本地矿道和设计内坍塌，再核对两端真实结构起点、每段路面高度、转弯和区块接缝。不要只用候选坐标判定已生成聚落。

## 已落实的设计

| 主题 | 当前行为与保留约束 |
| --- | --- |
| 地表 | 两颗方形太阳按日月轨道交替，边长分别为原版太阳的 5 倍和 3 倍。八相中的全食窗口暂停日灼，露天水仍会蒸发。 |
| 地下生态 | 洞室按人工开采设计，建筑以石材为主，避用木制设施。聚落洞顶悬挂荧光浆果。结果藤蔓下方无遮挡且对着果汁才滴液。可用桶放置果汁，入液有金色水花。保留苔藓，限制骨粉催生。 |
| 聚落 | 小、中、大三种规模，环城、峡谷、阶地、柱厅、双厅五种布局，四种状态，共 60 种组合。繁荣 70%、衰落 20%、废弃 7%、死亡 3%。这些是生成权重。玩家可自行改造，没有自动衰退或重建。 |
| 衰落 | 居民集中在北街一端。住宅约 40% 有人、35% 搬空、20% 破损、5% 部分坍塌。池面下降 1～2 格，西支渠干涸，东支渠仍有果汁。60% 概率保留受损铁傀儡。废弃聚落植被繁盛，死亡聚落池渠干涸，穹顶仍有少量结果藤蔓。 |
| 建筑布局 | 上层住人，下层工坊沿两翼支路排布。主梯到池面的视线保持开敞，池岸不围店，距池缘至少五格。商铺依地面建造，支路遇已有高差才设台阶，店门前留平。受桥柱限制时允许少生成。 |
| 村民和安全 | 石床、石柜、职业站点和浆果食物机制已接入。玩家在灼境不能睡觉。有居民的聚落、有人营地和密封蓄水洞穴按实际范围限制敌对生物自然生成。 |
| 水与遗迹 | 密封蓄水洞穴保留繁茂植被和旧水线，池底仅 4～9 格真水源。仅灼境禁用相邻水源补水。未完成聚落有阶梯采掘面与半成品石屋，不额外铺铁矿。墓穴有陪葬物。勘探营地 70% 有 2～5 人。 |
| 生成间距 | 聚落、营地、独立遗迹、蓄水洞穴的候选网格边长分别为 640、448、896、3072 格。实际距离受随机偏移、地形、避让影响。 |
| 隧道 | 每座聚落有 10% 概率尝试连接 800 格内的邻居，普通聚落最多一条，大型最多两条。最终连通率还受地形和双端接受条件影响。正常 50%、维护不足 35%、部分坍塌 10%、完全废弃 5%。后两类可能需开挖。 |

## 代码入口与维护要点

- [聚落生成目录](../../src/main/java/dev/riftgun/scorched/worldgen/settlement/)中，`SettlementStructure` 决定起点和埋深，`ChamberPlan`、`CityPlan` 计算洞形与地块，`ChamberPiece` 分区块落地。`StoneCity` 负责房屋、环路、入口，`ChamberGarden`、`Canopy` 负责引渠、池体和藤蔓，`PoolMarket` 负责两翼铺面。改铺面高度时同步检查 `Shop.groundProfile` 和门前净空。
- `Network.routes` 规划城际线，`Network.mines` 规划本地矿道。`Excavation` 用两端地形核算实际高度，`DigPiece` 保存分段，`Ruins.tunnel` 写入路面、支架和灯。改间距、盐值或生成阶段时，核对 [structure_set](../../src/main/resources/data/riftgun/worldgen/structure_set/) 和 [structure](../../src/main/resources/data/riftgun/worldgen/structure/) 中的 JSON。世界生成期间不要强制加载邻区块。
- [共享灼境代码](../../src/main/java/dev/riftgun/scorched/)包含日灼、日食、果汁、滴液和食物规则。1.21.1 的村民、职业与植被规则见[版本目录](../../versions/1.21.1/src/main/java/dev/riftgun/scorched/)，水源转换见 [CommonEvents.java](../../versions/1.21.1/src/main/java/dev/riftgun/CommonEvents.java)，自然生成保护见 [SettlementSpawnMixin.java](../../src/main/java/dev/riftgun/mixin/SettlementSpawnMixin.java)。
- 布局回归见 [ChamberPlanTest](../../src/test/java/dev/riftgun/scorched/worldgen/settlement/ChamberPlanTest.java) 和 [NetworkTest](../../src/test/java/dev/riftgun/scorched/worldgen/settlement/NetworkTest.java)。实地断言见 [ScorchedScenario](../../tools/acid-gametest/shared/ScorchedScenario.java)，其中 `passage` 从目的地反向加载，检查真实起点、路面、两格净空、高差及两端灯柱。

## 构建与复验

在仓库根目录用 PowerShell 执行。下面三项分别是集成测试、可选客户端截图、正式打包。逐项运行，最后单独打包，防止测试或截图源码混入发布包。

```powershell
$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-21.0.6.7-hotspot'
.\gradlew.bat -I tools/acid-gametest.init.gradle :1.21.1:runAcidCheck
.\gradlew.bat -I tools/scorched-qa.init.gradle :1.21.1:runClient
.\gradlew.bat :1.21.1:build
```

- 本机最近一次离线复验在运行服务端和客户端时额外加载 `-I build/local.init.gradle`，使用缓存的 `build/21.1.140.json` 和 `build/DevLaunch-1.0.2.jar`。这些本地文件没有入库，新克隆按正常 Gradle 依赖解析。正式构建不依赖该脚本。
- [入库截图脚本](../../tools/scorched-qa/1.21.1/ScorchedCapture.java)使用 `versions/1.21.1/build/scorched-review` 下的 `districts-v2`，首次检查 11 个场景，已有存档会走重载流程。更新世界生成后换新测试目录。此次隧道专项截图使用本机临时脚本 `build/link.init.gradle`，没有入库。可用上方传送命令复查现场。
- 最近一次 1.21.1 正式构建的 768 项单元测试全部通过。服务端 GameTest 通过，种子 0 的三条线路分别检查 835、358、383 个位置，含重复转角，均无断点。三条均为正常或维护不足线路。历史上组合测试偶发 `Missing corrosion I`，原样复跑通过，原因未查清。
- 正式产物为 `versions/1.21.1/build/libs/riftgun-1.21.1-v0.2.2-r2.jar`。最新交付副本在本机 `D:\agents\codex\artifacts\scorched-passages-1.21.1\riftgun-1.21.1-v0.2.2-r2-passages.jar`，同目录有两端入口和转弯截图。交付 JAR 的 SHA-256 为 `56E9786D7B1A8EB8EF8C3E54D2B6EA9CF8F1B6769906275A6C99159FDF490F5E`。同一实例只安装一份。产物、日志和存档均未入库。

## 尚未覆盖

- 本轮没有对全部 60 种组合逐一实拍，也未验证所有极端地形、大型聚落的多条线路交汇、新旧区块接缝或长期多人联机表现。
- 后续若继续做生态，优先观察村民长期采收、繁殖和工作站寻路。后续再评估五级交易的长期平衡和寻找蓄水洞穴的线索。
- [专题总览](../scorched-world.md)及各专题保留部分早期设计目标。当前交付优先看本文、对应代码和测试。
