# Joyfin 项目工作约定

## 先读的项目资料

- 架构建议、等级和适用条件：[docs/android-architecture.md](docs/android-architecture.md)。
- 当前基础结构方案及实施阶段：[docs/foundation-plan.md](docs/foundation-plan.md)。
- 最新产品原型：[Joyfin-TV-Prototype/README.txt](Joyfin-TV-Prototype/README.txt)，以及同目录 HTML、JS、CSS 和 `assets/`。以最新目录的交互代码、样式和素材为依据。
- 最新原型审阅：[docs/prototype-review.md](docs/prototype-review.md)。
- 已实现范围与验证命令：[docs/foundation-status.md](docs/foundation-status.md)。

## 开发原则

- 当前应用是 Kotlin、Compose for TV，单 Activity；基础结构先在 `app` 单模块内按功能组织。
- 使用页面级 ViewModel、Repository、协程/Flow 和单向数据流。UI 不直接访问存储或远程数据源。保留官方建议的适用条件，不机械引入多模块或每层模型。
- 焦点、滚动与面板协调属于 UI 层；播放会话独立于浏览状态。保存稳定 ID，不把数组索引当作内容身份。
- 页面栈、面板层级和播放队列分别管理。浏览季度不改变实际播放；字幕请求结果按播放项目隔离。
- 遵循原型的 D-pad 与逐层返回语义，不恢复已删除的旧首页，不新增原型未定义的退出确认。
- 使用 `.agents/skills` 中与任务相关的官方技能，并读取其要求的参考文档。依赖版本以项目配置和兼容性验证为准。
- 新增类型按职责命名，Repository 实现优先表达行为，测试替身使用 `Fake` 前缀；具体命名约定参见架构文档。
- 保留原型、文档和已安装技能；实施代码时同步更新方案的完成状态。不要将计划、演示能力或文件存在描述成已完成的运行验证。

## 验证

- 构建使用与当前 AGP/Gradle 兼容的 JDK，不修改全局 Java 配置。
- 代码变更执行对应构建、Lint 和有意义的状态/数据测试；TV 交互还需设备或模拟器验证。
- 报告实际执行的检查与限制，明确区分编译通过、界面运行和真实播放验证。
