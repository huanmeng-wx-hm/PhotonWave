# 更新日志

本项目遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/) 风格，版本号用语义化版本。

## [未发布]

### 新增
- 仓库骨架：README、LICENSE、.gitignore
- 需求与选型、架构设计、标记点设计、编译环境、上游参考五份文档
- `app/` 下的模块接口草案（`EditorMarker` / `MarkerRepository` / `Selection` / `RegionEffect` / `ExportTarget` / `WaveformView` 契约 / 占位 `MainActivity`）
- Gradle 配置骨架

### 已知未完成
- 没有实现任何音频解码、绘制或效果逻辑
- 没有 `gradle-wrapper.jar`，首次构建需本地生成
- 不能 `assembleDebug` 出一个可安装的 App；当前是设计仓库，不是可运行仓库
