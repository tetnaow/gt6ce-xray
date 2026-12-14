# GT6CE Xray

[![build](https://github.com/tetnaow/gt6ce-xray/actions/workflows/build.yml/badge.svg)](https://github.com/tetnaow/gt6ce-xray/actions/workflows/build.yml)
[![release](https://img.shields.io/github/v/release/tetnaow/gt6ce-xray)](https://github.com/tetnaow/gt6ce-xray/releases)

纯客户端的**地层透视辅助**，为 Minecraft 1.21.1 / NeoForge 上的 [GT6CE](https://github.com/GregTech6CE/GregTech6) 设计。

> **定位**：这是给 GT6CE 世界生成/地层开发用的本地测试工具——快速核对岩层铺展、层厚和矿脉分布，
> 不是给玩家在多人服务器上用的作弊模组。仓库不为此类用法背书，也**不是** GT6CE 官方项目。

- 不改存档、不注册网络包、不需要服务端安装
- 所有过滤都发生在**本地区块网格构建阶段**，只影响你自己的画面
- 兼容 **Sodium 0.6+**（1.21.1 线上实测 0.8.15）：装了 Sodium 会自动切换实现，不需要额外设置

## 功能

| 模式 | 行为 |
| --- | --- |
| **关闭** | 原样渲染 |
| **透视** | 隐藏清单里的岩石/泥土/填充方块，矿石与其它方块照常显示 |
| **隔离** | 只显示"关注"清单里的方块，其余全部隐藏，用于追踪某一种岩层的走向 |

附加开关：

- **全亮**：忽略方块光照，地下暗处的矿脉也能看清（只改渲染期的取光，不动世界数据）
- **描边**：给关注方块画青色线框，方便看清岩层边界
- **全部方块**：GUI 默认只列自动识别出的岩石/矿石，打开后列出注册表里所有方块
- **地层…**：GT6CE 岩层一键隔离（见下）
- **HUD 状态指示**：左上角常驻显示 GT6CE Xray · 透视/隔离 · 全亮 开/关，不用开菜单就能核对状态（配置里 showHud 可关）

快捷键：**X**（可在「选项 → 控制」里改），呼出配置菜单。

## GUI 使用

每行方块右侧有两个小开关：

- `隐` —— 勾选后，**透视**模式下隐藏它
- `焦` —— 勾选后，**隔离**模式只保留它，同时作为**描边**的目标

顶部三个按钮切换模式，第二行是 `全亮 / 描边 / 全部方块 / 地层…`。
搜索框支持按方块 ID 或显示名过滤。所有改动即时生效并写入配置文件。

底部是 `岩石预设 / 矿石预设 / 清空隐藏 / 清空关注`：

- **岩石预设**（白名单式）：只保留下面这些岩石，**其余填充方块全部隐藏**——包括紫水晶洞的
  平滑玄武岩、方解石、紫水晶块/母岩/晶簇/芽
  - 原版：花岗岩、闪长岩、安山岩、凝灰岩、玄武岩
  - GT6CE：石灰岩、大理岩、页岩、板岩、蓝片岩、绿片岩、石英岩、科马提岩、金伯利岩、黑花岗岩、红花岗岩
  - 这些岩石为宿主的矿石保持可见（透视模式下矿石本来就不会被隐藏）
- **矿石预设**：隐藏**所有**填充方块（含上面那几种），把全部矿石加入关注清单，并直接切到「透视」模式
- 列表右侧滚动条可以**拖拽**，点轨道空白处会直接跳到对应位置，配合滚轮快速翻页

### 地层预设（`地层…`）

一个按钮对应一种岩层：

- **原版地层**（GT6CE 世界生成也会铺开它们）：原版石头（石头 + 深板岩）、花岗岩、闪长岩、安山岩、凝灰岩、玄武岩
- **GT6CE 岩层**：石灰岩、大理石、页岩、板岩、石英岩、绿片岩、蓝片岩、
  黑花岗岩、红花岗岩、金伯利岩、科马提岩、石膏、盐岩

点一下即：

1. 把该岩层加入「关注」
2. 切到**隔离**模式（只显示关注的岩层）

可以连点多个叠加（按钮上出现 `✔`），也可以点「清空关注」或「全部隐藏(透视)」切回来。
页面只列出**当前游戏里真实存在**的方块，所以没装 GT6CE 时只显示「原版石头」。

> GT6CE 的方块 ID 在不同版本间改过：1.0.9 是 `gt6ce:stone_marble_stone`，早期版本是
> `gt6ce:stone_marble`。模组按 `<_stone 后缀> → <原名> → <minecraft:原名>` 顺序解析，两种都能用。
> 1.0.9 里盐和石膏不是岩层而是矿石（`block_ore_salt` / `block_ore_gypsum`），所以这两项不会出现。
> 「原版石头」一项同时包含 `minecraft:stone` 与 `minecraft:deepslate`，点一次两层一起隔离。

## 自动识别规则

开箱即用的默认清单按下面的规则生成（`BlockClassifier`）：

- **矿石**：命中 `c:ores` / `forge:ores` 标签，或方块名（去掉命名空间后）以 `ore` 开头、以 `_ore`/`_ores` 结尾、含 `_ore_`
- **填充方块**：命中 `minecraft:base_stone_overworld`、`base_stone_nether`、`dirt`、`sand`、`c:stones`，
  或方块名以 `stone_`、`rock`、`dirt`、`sand`、`gravel`、`clay`、`deepslate`、`tuff`、`granite`、
  `marble`、`limestone`、`slate`、`shale`、`schist`、`kimberlite`、`quartzite`、`komatiite` 等开头；
  匹配对命名空间不敏感，所以 `gt6ce:stone_marble_stone`、`minecraft:gravel` 都算
- 带方块实体的方块与 `stonecutter` **不会**被当作填充块（避免把机器、容器、切石机藏掉）
- 紫水晶洞那一套（`smooth_basalt`、`calcite`、`amethyst_block`、`budding_amethyst`、`amethyst_cluster`、
  `*-_amethyst_bud`）名字不含地层关键词，但被显式归入填充块，两个预设都会隐藏
- 例外：原版花岗岩/闪长岩/安山岩/玄武岩与 GT 的黑红花岗岩、盐/石膏石
  只在「岩石预设」里被豁免，矿石预设仍会隐藏它们

## 配置文件

`config/gt6ce_xray.json`（关闭 GUI 时自动保存）：

```json
{
  "mode": "XRAY",
  "hidden": ["minecraft:stone", "gt6ce:stone_marble_stone"],
  "focus": ["gt6ce:stone_slate_stone"],
  "fullbright": true,
  "outline": false,
  "outlineRadius": 48,
  "showAllBlocks": false
}
```

`mode` 取 `OFF` / `XRAY` / `ISOLATE`；`outlineRadius` 为描边扫描半径（8–128）。
用记事本等编辑器保存时可能带 BOM，模组会自动剥离后再解析。

## 实现方式

原版区块渲染路径下是五个客户端 Mixin，全部只作用在渲染管线：

| Mixin | 目标 | 作用 |
| --- | --- | --- |
| `BlockRenderDispatcherMixin` | `renderBatched(…9 参…)` | 区块网格构建时丢弃被隐藏方块的几何体（物品栏/手持走的是另一个方法，不受影响） |
| `BlockMixin` | `Block.shouldRenderFace` | 过滤开启时强制返回 `true`，否则被隐藏邻居挡住的面会被剔除，矿石会只剩"空洞" |
| `LevelRendererMixin` | `LevelRenderer.getLightColor` | 全亮 |
| `BlockStateBaseMixin` | `BlockStateBase.getShadeBrightness` | 关掉 AO 压暗：强制渲染所有面后，被实心块包围的面 AO 只剩 0.2 倍，会黑得不正常 |
| `SectionOcclusionGraphMixin` | `SectionOcclusionGraph.addSectionsInFrustum` | 关闭区块级遮挡剔除，否则被整片石头包住的 section 根本不会被渲染，地下深处的矿看不到 |

切换配置后调用 `LevelRenderer.allChanged()` 重建区块网格，通常 1 秒内生效。

### Sodium 兼容

Sodium 完全不经过上面这些方法：它把区块数据复制进自己的 `LevelSlice`，再用自己的
`ChunkBuilderMeshingTask` 建网格。所以另加一个按需生效的 Mixin，配合一个配置插件：

| 组件 | 目标 | 作用 |
| --- | --- | --- |
| `LevelSliceMixin` | `LevelSlice.getBlockState` | Sodium 建网格时所有方块读取都走这里；被隐藏的方块**返回空气** |
| `SodiumCompatMixinPlugin` | — | 只有类路径上确实存在 `LevelSlice` 时才应用上面的 Mixin；没装 Sodium 就整份跳过 |

返回空气这一件事同时解决三个问题：

1. 方块自己不产生几何体（网格遍历见 `isAir()` 直接跳过，流体同理）；
2. 邻居的面剔除 `BlockOcclusionCache.shouldDrawSide` 也读这个方法，于是矿石朝向被隐藏岩层的那一面会被画出来，不会只剩"空洞"；
3. 遮挡图 `VisGraph.setOpaque` 不再把被隐藏的岩石算作实心，深处被岩石包住的区块不会被 Sodium 判成"看不见"。

全亮不需要额外代码：Sodium 的 `LightDataAccess` 对非实心格子会调用
`LevelRenderer.getLightColor`，已有的全亮 Mixin 正好在那里生效。切换配置时
`LevelRenderer.allChanged()` 会转到 Sodium 的 `SodiumWorldRenderer.reload()`，整块重建生效。

原版那五个 Mixin 在 Sodium 下大多不会被调用（Sodium 不走那些方法），但没有副作用；
其中 `BlockStateBaseMixin.getShadeBrightness` 反而仍然生效——Sodium 的 `LightDataAccess`
也读它，正好顺手关掉 Sodium 那边的 AO 压暗。

## 构建

需要 **JDK 21**（例如 Temurin / Microsoft OpenJDK）。本机已验证的写法：

```powershell
$env:JAVA_HOME = "$env:APPDATA\PrismLauncher\java\java-runtime-delta"
$env:GRADLE_USER_HOME = "D:\gt6ce\gt6ce_xray\.gradle-home"
cd D:\gt6ce\gt6ce_xray
.\gradlew.bat build
```

产物：`build/libs/gt6ce_xray-0.1.5.jar`。

> 本机特殊情况：由于沙箱限制，Gradle 必须提权运行，否则 JDK 的 ZipFS 会被判定为只读，
> NeoForm 反编译产物编译会失败（`error while writing … package-info`）。
>
> 本机需要 HTTP 代理时，把 `systemProp.http.proxyHost` 等写进 `GRADLE_USER_HOME/gradle.properties`
> （例如 `.gradle-home/gradle.properties`），**不要**写进仓库的 `gradle.properties`——CI 上没有本地代理。

### 持续集成

- `.github/workflows/build.yml`：push / PR 时在 Ubuntu + JDK 21 上跑 `gradlew build`，产物作为 artifact 上传
- `.github/workflows/release.yml`：推 `v*` tag 时在校验 `mod_version` 与 tag 一致后自动构建并创建 Release

## 测试

1. 1.21.1 + NeoForge 21.1.243+ 的实例，装好 GT6CE
2. 把 `gt6ce_xray-0.1.5.jar` 丢进 `mods/`
3. 进世界按 **X**，选「透视」→ 应只剩矿石与空气
4. 选「隔离」+ 勾选某个岩层 → 只剩这一层岩石
5. 打开「描边」→ 关注方块出现青色线框
6. 想和 Sodium 一起用就直接把 Sodium 0.6+ 也丢进 `mods/`，无需改动配置；日志里应能看到
   `渲染后端：Sodium（LevelSlice 过滤）`

## 已知限制

- Sodium **0.6 及以上**已适配（见上）；更老的 Sodium 0.5 以及替换了区块渲染器的第三方分支
  （Embeddium、Rubidium 等）没有适配，网格过滤不会生效
- 模组只隐藏几何体，不做半透明处理；阴影/光照明暗仍在（全亮开关可解决变暗）
- 本工具面向世界生成开发与本地测试；在多人服务器上使用可能需要服务器授权，是否合规由使用者自行确认

## 验证状态

- ✅ `gradlew build` 通过（JDK 21.0.7，NeoForge 21.1.243，Minecraft 1.21.1）
- ✅ 五个 Mixin 的目标方法签名已用 `javap` 对照 1.21.1 + NeoForge 编译产物逐一确认
- ✅ **开发客户端实机验证**：日志确认 `已加载配置 … mode=XRAY` 与 `Mixin 已生效：首个方块 … 过滤激活=true`；
  截图确认岩石/泥土/草方块消失、矿石成片悬空、六面完整、深处可见
- ✅ **岩石预设白名单自检**（真实注册表）：`smooth_basalt / calcite / amethyst_block / budding_amethyst /
  amethyst_cluster / large_amethyst_bud` 全部隐藏，`tuff / granite / gt6ce:stone_marble_stone / stone_slate_stone` 保持可见
- ✅ **AO 修复 A/B 验证**（同一位置同一视角、开启平滑光照）：修复前 平均 24.8 / 中位数 18.9，修复后 90.7 / 83.0；
  修复前的数值与用户反馈截图（31.4 / 19.0）吻合，确认根因是 AO 而不是光照
- ✅ **全亮三环境对比验证**（同一位置同一视角，平均亮度）：NeoForge 21.1.243 = 78.0、21.1.268 = 78.1、
  268 + EMI/Jade/GT6CEScan 全装 = 77.4，关闭时为 16.3 —— 说明光照修复与模组组合无关，稳定生效
- ✅ **配合真实 GT6CE 1.0.9 验证**：用 GT6CE 生成带地层世界，隔离大理石/石灰岩/板岩/页岩四层后，
  画面只剩四层岩石的层状切片 + 水，岩层走向清晰可辨
- ✅ **Sodium 0.8.15 实机验证**（1.21.1 + NeoForge 21.1.268 + GT6CE 1.0.9）：日志确认
  `渲染后端：Sodium（LevelSlice 过滤）` 与 `Sodium Mixin 已生效：LevelSlice 取块 Block{…}，过滤激活=true`；
  地下截图确认岩层成片消失、矿石悬空六面完整、全亮生效（见 `shots/sodium-underground-0.1.5.png`）
- ✅ **无 Sodium 回归验证**：移除 Sodium 后启动，日志回到 `渲染后端：原版（区块网格过滤）`，
  `BlockRenderDispatcher` Mixin 正常生效，行为与 0.1.4 一致，说明条件加载没有副作用
- ✅ **Sodium 0.6.7 签名核对**：用 `javap` 对照 0.6.7 与 0.8.15 的 `LevelSlice`，
  `getBlockState(int,int,int)` / `getBrightness(LightLayer,BlockPos)` 等目标方法签名一致，
  因此 0.6.x 系列也能应用同一个 Mixin（0.6.x 未做整轮实机验证）

### 本地复现（开发调试）

```powershell
# 1) 生成测试世界（专用服务器跑一次即可，run/server/eula.txt 需为 eula=true）
.\gradlew.bat runServer        # 看到 Done! 后 Ctrl+C

# 2) 世界复制到 run/client/saves/TestWorld

# 3) 单机直接进世界
.\gradlew.bat runClientTest

# 3b) 或连本机服务器（server.properties 里 enable-rcon=true，方便 RCON 传送/改模式）
.\gradlew.bat runClientTest "-PtestServer=127.0.0.1:25565"
```

调试用日志：`run/client/logs/latest.log`（含配置加载、Mixin 生效、异常堆栈）。

## 许可

本项目以 [MIT](LICENSE) 协议开源，Copyright (c) 2026 tetnaow。

- 非官方项目：与 [GT6CE](https://github.com/GregTech6CE/GregTech6) 开发组没有隶属关系，
  只是面向其世界生成内容的开发辅助工具
- 第三方组件（NeoForge、Sodium、GT6CE 等）各自遵循其原有许可，本仓库不分发它们的代码或二进制
