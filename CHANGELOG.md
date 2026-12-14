# 更新日志

版本号遵循语义化版本；条目按改动性质分组（Added / Changed / Fixed）。

## [0.1.5] - 2026-12-14

### Added

- Sodium 0.6+ 兼容：新增 `LevelSliceMixin`，在 Sodium 自己的区块网格构建阶段过滤方块
  （被隐藏的方块对 `LevelSlice.getBlockState` 返回空气）
- 新增 `SodiumCompatMixinPlugin`：仅在类路径上存在 Sodium 时应用上述 Mixin，没装 Sodium 时整份跳过

### Changed

- 启动日志打印当前渲染后端（`Sodium（LevelSlice 过滤）` / `原版（区块网格过滤）`）

## [0.1.4] - 2026-12-14

### Changed

- 整理配置读取与默认隐藏清单的生成逻辑（`XrayConfig` / `BlockClassifier`）
- README 补充验证状态与本地复现步骤

## [0.1.3] - 2026-12-14

### Fixed

- 关闭 AO 压暗：过滤开启时 `BlockStateBase.getShadeBrightness` 恒为 `1.0`。
  强制渲染所有面之后，被实心方块包围的面 AO 只剩约 0.2 倍，即使光照拉满也会发黑
  （同一位置同一视角的平均亮度 24.8 → 90.7）

## 早期版本（0.1.0 – 0.1.2）

初始版本：透视 / 隔离两种模式、全亮、描边、地层预设与配置 GUI。
