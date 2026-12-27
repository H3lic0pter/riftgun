# 裂隙传送枪 · 冒险美术与模型

每个目录都是一个资源根。以荧光菌丝为例，在 [flora](flora/assets/riftgun/) 下同时维护 `textures/block`、`models/block`、`models/item` 和 `blockstates`。打包从 `assets/` 开始，目录名不进入游戏资源 ID。

| 目录 | 内容 | 相关生成脚本 |
| --- | --- | --- |
| [flora](flora/assets/riftgun/) | 菌丝、花草、巨型蘑菇、藤蔓、发光层 | [fluorescent-flora](../../tools/fluorescent-flora.mjs) |
| [geology](geology/assets/riftgun/) | 海岸、海床岩石及变体 | [acid-geology](../../tools/acid-geology.mjs) |
| [platform](platform/assets/riftgun/) | 采酸平台的钢板、格栅、灯、标志 | [acid-platform](../../tools/acid-platform.mjs) |
| [labyrinth](labyrinth/assets/riftgun/) | 遗宫方块、地图装饰、蠹虫、溺尸 | [acid-labyrinth](../../tools/acid-labyrinth.mjs)、[acid-drowned](../../tools/acid-drowned.mjs) |
| [exploration](exploration/assets/riftgun/) | 坐标解析仪、入口纸条、进度背景 | [rift-advancement](../../tools/rift-advancement.mjs) 只生成背景 |

[基础共享目录](../main/resources/assets/riftgun/) 包含传送枪、模块、权限终端、酸液、粒子和两件维度之宝。单个版本的着色器、物品入口、采样参数和模型覆盖留在 `versions/<版本>/src/main/resources/assets/`。战利品、结构和世界生成归 `data/` 管理。

## 维护约定

- 正式 PNG 和 JSON 随源码提交。Gradle 不运行美术生成脚本。手改过的贴图应以当前文件为准。
- 预览脚本输出时，在空的临时目录运行 `node <脚本绝对路径> --install`，再对比差异。部分脚本即使不带参数也直接写文件，平台和遗宫脚本还会生成共享数据和版本专属文件。
- 在对应版本的 `gradle.properties` 中用 `adventure_assets` 列出启用的目录，逗号分隔。未配置时不加载这些组。新增组前先接好该版本的方块、物品及渲染注册。
- 两个共享目录不能定义同一路径。版本目录优先，可按原路径单独覆盖模型。26.1.2 的 `items/` 提供新版物品定义。入口纸条由 `items/coordinate_note.json` 根据自定义模型数据切换外观。
- 运行 `gradlew.bat :1.21.1:build :26.1.2:build`。其中 `AdventureAssetResourceTest` 检查实际装配结果、共享路径冲突、模型与粒子直接引用和 PNG 元数据。动态引用、发光和透明效果仍需在客户端确认。
