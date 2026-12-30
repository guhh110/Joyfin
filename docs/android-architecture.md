# Android 架构建议与项目参考规范

本文完整归纳 Android 官方架构建议的 9 个主题、32 项建议，作为 Joyfin 后续架构设计、开发与审查的参考。它记录目标做法，不表示项目当前已完成所有配置。

## 来源与使用方式

- [官方中文：有关 Android 架构的建议](https://developer.android.com/topic/architecture/recommendations?hl=zh-cn)
- [官方英文：Recommendations for Android architecture](https://developer.android.com/topic/architecture/recommendations?hl=en)
- 核对日期：2026-12-30。官方内容后续可能更新，采用新 API 时应核对当前文档和项目依赖版本。

保留官方的推荐强度与适用条件，不将所有条款一律视为强制要求：

| 等级 | 含义 |
| --- | --- |
| 强烈建议 | 除非与项目采用的方法存在根本冲突，否则应采用。 |
| 建议 | 通常有助于改善应用，结合项目需要采用。 |
| 可选 | 特定场景有帮助，可作为团队统一约定。 |

架构的基础是关注点分离、由数据模型驱动 UI、单一事实来源与单向数据流。分层不等于必须拆分 Gradle 模块；MVVM 的命名不能代替对职责、状态和数据流向的明确设计。

## 1. 分层架构（5 项）

| 编号 | 建议 | 等级 | 要点 |
| --- | --- | --- | --- |
| 1 | 明确数据层 | 强烈建议 | 数据层暴露应用数据，承载绝大部分业务逻辑；即使只有一个数据源，也应创建 Repository。小应用可先使用 `data` 包。 |
| 2 | 明确 UI 层 | 强烈建议 | UI 层显示数据并接收交互；使用 Compose 构建 UI。小应用可先使用 `ui` 包。 |
| 3 | 通过 Repository 暴露数据 | 强烈建议 | Compose 与 ViewModel 不直接访问数据源，包括网络、数据库、DataStore、SharedPreferences、Firebase、定位、蓝牙和网络连接状态等。 |
| 4 | 层间使用协程与 Flow | 强烈建议 | 以协程和数据流组织层间通信。 |
| 5 | 按需增加领域层 | 大型应用中建议 | 当业务逻辑跨 ViewModel 复用，或某个 ViewModel 的业务逻辑过于复杂时，引入 UseCase；不要求每个 Repository 方法都包装一层。 |

基础依赖与数据流向：

```text
UI 操作 → ViewModel → [按需引入的 UseCase] → Repository → 数据源
UI 展示 ← UI 状态   ← 数据或操作结果       ← Repository ← 数据源
```

## 2. UI 层（6 项）

| 编号 | 建议 | 等级 | 要点 |
| --- | --- | --- | --- |
| 6 | 遵循单向数据流 UDF | 强烈建议 | ViewModel 暴露 UI 状态，通过方法调用接收 UI 操作。 |
| 7 | 在优势适用时使用 AAC ViewModel | 强烈建议 | 处理业务逻辑、获取应用数据、提供 UI 状态；保留适用条件。 |
| 8 | 感知生命周期地收集 UI 状态 | 强烈建议 | Compose 使用 `collectAsStateWithLifecycle()`。 |
| 9 | ViewModel 处理事件后更新状态 | 强烈建议 | 不直接从 ViewModel 向 UI 发送事件；将处理结果转为 UI 状态更新。不要默认用一次性事件流承载所有操作结果。 |
| 10 | 使用单 Activity 应用 | 强烈建议 | 当前官方建议多屏应用使用 Navigation 3 处理页面导航与深层链接；采用时核对依赖版本和兼容性。 |
| 11 | 新应用使用 Jetpack Compose | 强烈建议 | 本条原文列举手机、平板、折叠设备和 Wear OS；TV 还需结合官方 Compose for TV 指南。 |

## 3. ViewModel（6 项）

| 编号 | 建议 | 等级 | 要点 |
| --- | --- | --- | --- |
| 12 | 独立于 Android 生命周期 | 强烈建议 | 不持有生命周期相关类型的引用，不注入 `Activity`、`Context`、`Resources`；需要这些对象时，重新判断逻辑所属层。 |
| 13 | 使用协程与 Flow | 强烈建议 | 使用 Flow 接收数据，通过 `suspend` 函数执行操作，由 `viewModelScope` 管理相应协程。 |
| 14 | 在屏幕级使用 ViewModel | 强烈建议 | 通常限定于屏幕、导航目的地或导航图。原文也允许复杂或具有动态状态行为的 Composable 使用 `rememberViewModelStoreOwner()` 限定作用域；使用前检查版本支持。 |
| 15 | 可复用 UI 组件使用普通状态容器 | 强烈建议 | 复杂组件的 UI 逻辑交给普通状态容器，允许从外部提升和控制状态，不让每个小组件都依赖页面 ViewModel。 |
| 16 | 使用 `ViewModel`，避免 `AndroidViewModel` | 建议 | 不在 ViewModel 中使用 `Application`，将相关依赖移到 UI 层或数据层。 |
| 17 | 暴露明确的 UI 状态 | 建议 | 默认暴露名为 `uiState` 的只读 `StateFlow`；不相关的数据可分别暴露。具体生产方式见下文。 |

UI 状态的生产方式：

- 上游为 Flow：通常使用 `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue)`。
- 简单场景没有上游 Flow：可以使用私有 `MutableStateFlow`，对外暴露只读 `StateFlow`。
- 状态需要同时包含数据、错误和加载标记时，可使用 `data class`；状态互斥时，可使用密封类表达。
- 不要求所有状态都使用 `stateIn`，也不要求互不相关的数据塞进一个巨大的状态对象。

## 4. 生命周期（1 项）

**18. 强烈建议：在 Composable 中使用生命周期感知型效应处理 UI 相关任务，避免通过重写 Activity 生命周期回调承载这些任务。**

| 任务 | 推荐方式 |
| --- | --- |
| 启动与停止时执行同步工作 | `LifecycleStartEffect` |
| 恢复与暂停时执行同步工作 | `LifecycleResumeEffect` |
| 响应生命周期执行异步工作 | `repeatOnLifecycle` |
| 收集 Flow 供 UI 展示 | `collectAsStateWithLifecycle` |

原文示例还通过 `rememberUpdatedState` 获取最新回调，并在 `onStopOrDispose` 中注销监听器。这条建议限定于 UI 相关工作，不表示禁止所有 Activity 生命周期重写。

## 5. 依赖管理（3 项）

| 编号 | 建议 | 等级 | 要点 |
| --- | --- | --- | --- |
| 19 | 使用依赖注入 | 强烈建议 | 尽可能使用构造函数注入，显式表达依赖。 |
| 20 | 必要时限定依赖作用域 | 强烈建议 | 对需要共享可变数据的对象，或初始化昂贵且被广泛使用的对象，使用适当的依赖容器与作用域。 |
| 21 | 使用 Hilt | 建议 | 简单应用可使用手动注入或 Hilt。多个具有 ViewModel 的屏幕、使用 WorkManager、ViewModel 限定到导航返回堆栈，都是官方列出的采用 Hilt 的复杂度信号。 |

依赖管理在此指组件之间的对象依赖与生命周期，不等同于 Gradle 依赖版本管理。

## 6. 测试（3 项）

| 编号 | 建议 | 等级 | 要点 |
| --- | --- | --- | --- |
| 22 | 明确并覆盖测试范围 | 强烈建议 | 除 Hello World 级别应用外，应包含 ViewModel（包括 Flow）、Repository 和数据源单元测试，CI 中的 UI 导航回归测试，以及启动和 UI 渲染的 Macrobenchmark 性能测试。 |
| 23 | 优先 Fake，而非 Mock | 强烈建议 | 用具有可控行为的测试替身验证状态与结果。 |
| 24 | 测试 StateFlow | 强烈建议 | 尽可能断言 `value`，并正确处理 `WhileSubscribed` 等共享启动策略。 |

根据本页引用的 [StateFlow 测试说明](https://developer.android.com/kotlin/flow/test?hl=zh-cn#statein)，测试时特别注意：

- StateFlow 会合并快速更新，收集器不保证收到每个中间值。通常验证特定时刻的当前状态，不默认断言所有中间发射。
- 使用 `stateIn` 配合 `WhileSubscribed` 或 `Lazily` 时，测试中必须存在收集器才能启动上游；即使只断言 `.value` 也一样。
- 持续收集热流的协程需要取消；使用测试的 `backgroundScope` 可在测试结束时自动取消。

## 7. 性能（3 项）

| 编号 | 建议 | 等级 | 要点 |
| --- | --- | --- | --- |
| 25 | 使用 R8 完整模式 | 强烈建议 | 在构建配置中启用代码缩减和优化，包含移除无用代码、混淆和字节码优化，不只是混淆名称。 |
| 26 | 实现 Baseline Profiles 与 Startup Profiles | 强烈建议 | 两项均在官方建议范围内，优化关键路径和启动，关注首次显示时间 TTID、完全显示时间 TTFD，以及卡顿和 ANR。 |
| 27 | 使用 Macrobenchmark | 强烈建议 | 测量启动与 UI 性能，防止性能回归。 |

## 8. 模型（1 项）

**28. 建议：复杂应用在有意义时，为不同层或组件创建模型。**

- 远程数据源可将网络模型映射为仅含应用所需字段的类型。
- Repository 可将 DAO 模型映射成仅含 UI 层所需数据的简单类型。
- ViewModel 的 `UiState` 可以直接包含数据层模型。

不要求所有功能都创建 DTO、Entity、Domain、UI 四套模型；依据数据契约与职责差异决定映射边界。

## 9. 命名惯例（4 项，均为可选）

| 编号 | 对象 | 官方惯例 | 示例 |
| --- | --- | --- | --- |
| 29 | 方法 | 动词短语 | `makePayment()` |
| 30 | 属性 | 名词短语 | `inProgressTopicSelection` |
| 31 | 数据流 | `get{Model}Stream`，列表使用模型复数 | `getAuthorStream(): Flow<Author>`、`getAuthorsStream(): Flow<List<Author>>` |
| 32 | 接口实现 | 优先使用表达行为的名称；没有更合适的名称时使用 `Default` 前缀；Fake 使用 `Fake` 前缀 | `OfflineFirstNewsRepository`、`InMemoryNewsRepository`、`DefaultNewsRepository`、`FakeAuthorsRepository` |

官方给出的兜底实现名是 `Default` 前缀，没有推荐通用的 `Impl` 后缀。上述内容是可选惯例，不能将其他命名直接判为违反官方要求；团队采用后应在项目内保持一致。

## Joyfin TV 的补充设计建议

本节为结合当前项目提出的补充，不属于上述官方页面的直接要求，也不表示已实施架构改造。

- 当前可保持单模块，先明确 UI、ViewModel、Repository 与数据源的职责；依据功能规模和构建需求决定是否拆模块。
- 页面级 ViewModel 保存内容 ID、筛选条件、加载与操作结果等业务状态。
- `FocusRequester`、焦点移动、遥控器交互和滚动控制留在 UI 层或普通 UI 状态容器中；需要恢复时保存可恢复的标识或状态。
- 组件选择、焦点可达性、返回后的焦点恢复与电视观看距离下的布局，另行遵循 [Compose for TV 指南](https://developer.android.com/training/tv/playback/compose?hl=zh-cn)。
- 使用已安装的官方 skills 时，以项目当前 Gradle 配置和依赖版本为准，不因技能中的示例版本而自动升级、降级或引入无关架构。

## 延伸阅读与范围

官方页面末尾的延伸资料：

- [Compose UI 架构](https://developer.android.com/develop/ui/compose/architecture?hl=zh-cn)
- [Jetpack Compose 架构分层](https://developer.android.com/develop/ui/compose/layering?hl=zh-cn)
- [基于 View 的架构建议](https://developer.android.com/topic/architecture/views/recommendations-views?hl=zh-cn)

工程化的进一步参考：

- [Now in Android 架构说明](https://github.com/android/nowinandroid/blob/main/docs/ArchitectureLearningJourney.md)
- [Now in Android 模块化说明](https://github.com/android/nowinandroid/blob/main/docs/ModularizationLearningJourney.md)
- [Android Architecture Samples](https://github.com/android/architecture-samples)

本页架构建议没有要求统一的 MVVM 框架、BaseViewModel、事件总线、强制多模块或每层必建一套模型。Convention Plugins、Version Catalog 和 CI 的具体方案需要另行结合官方构建及工程化资料确定。
