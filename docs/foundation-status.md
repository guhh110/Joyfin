# Joyfin 当前实现与验证

2026-12-30：已从演示骨架推进到真实 Jellyfin 浏览/播放链路。详细问题、证据和限制见 [实施审查](implementation-review.md)，测试库使用说明见 [种子工具](../tools/jellyfin/README.md)。未完成所有页面的逐像素验收，不将“代码存在”描述成运行验证。

后续细节轮次：见 [原型细节修正与刮削排查](prototype-polish.md)。已建立 Git 基线，修正 TV 控件默认最小尺寸、图标、行框和侧栏；Jellyfin 服务代理与雾山五行 ID 已修复，52 个新作品现均有海报和背景。

首页焦点与加载态修正：主操作区/顶栏收到焦点时恢复首页滚动原点，可见区计算使用实际像素；首页、片库、详情、搜索使用布局对应的深色骨架，播放准备/缓冲、分页与登录连接使用统一影院提示。骨架无点击和焦点目标。验证记录见 [焦点与加载态](home-focus-loading.md)。

## 当前实现

已从旧仓库 Joyfin-1 迁移 GitHub 自动发布流程并新增无签名 CI，适配新包名/minSdk 26。签名参数仅由环境变量注入，正式签名 Secrets 待在新仓库配置；未发布新版本。Debug/Release、15 项 JVM、Lint 构建检查通过，一次性密钥的签名及完整 APK 校验通过，错误标签被拒绝。操作见 [GitHub 发布](github-release.md)。

应用标识已统一为 `com.guhh.joyfin`：namespace、applicationId、Kotlin 源码/测试包与目录一起迁移，文档路径同步。远程 `origin` 为 https://github.com/guhh110/Joyfin.git，使用本机代理只读确认默认分支 main；未推送或覆盖远程历史。包名变更在 Android 上属于独立应用，旧包数据不自动迁移，模拟器旧包保留。
本次清理 app 旧 Hilt 生成缓存后，Debug 构建、15 项 JVM 测试和全部 13 项 TV 测试通过，Lint 0 错误、35 警告、3 提示。APK 应用 ID 与启动 Activity 已检查；新包已安装、登录并启动。此轮未重跑 Release 构建，未新增 Git 提交。

首页主视觉试调（用户授权偏离原型尺寸）：高度从 316dp 增至 352dp，首页专用遮罩减弱，图片垂直裁切偏移从 -0.26 调至 -0.12；详情页视觉保持原参数。骨架使用相同高度。1920×1080 固定数据截图中首排卡片起点由 709px 移至 781px，底部仍完整可见；5 项 TV 布局/焦点测试通过，Debug 构建及 Lint 通过（0 错误、48 警告、3 提示）。截图 build/home-spacious.png，已覆盖安装并启动，未新增 Git 提交；此轮未重跑 JVM 和播放测试。

播放器 D-pad 点按/长按跳转已实现，支持隐藏控制栏或进度条焦点下的 10 秒点按、长按加速、松键停止、跳转反馈及操作结束回写。15 项 JVM 和 7 项真实服务 TV 集成测试通过，Debug/Lint 通过。规则与验证见 [D-pad 跳转](dpad-seek.md)。

顶栏困焦修正：首页/片库顶栏各按钮明确指定向下进入当前页面内容。4 项焦点/加载 TV 测试、12 项 JVM 测试与 Debug/Lint 检查通过；说明见 [焦点与加载态](home-focus-loading.md)。

ASS 已接入 libass-android 0.5.1 / OpenGL 叠加层，Media3 保持 1.9.0；普通字幕改用 SubtitleView，暂停跳转同步和原生资源释放已处理。具体运行证据与 Release/真机边界见 [ASS 接入记录](ass-subtitle-status.md)。
最新 ASS 轮次 Debug/R8 Release 构建、12 项 JVM 和 11 项 TV 测试通过，Lint 0 错误、50 警告、3 提示；Jellyfin 外挂 ASS 已截图确认。Release 运行与 ARM 真机尚未通过验收。

片库加载区域补充：筛选/排序栏固定保留，仅媒体网格进入加载态，失败重试不抢焦点。最新 Debug 构建、12 项 JVM 测试及 3 项相关 TV 测试通过，Lint 0 错误、45 警告、3 提示；此轮未重跑真实播放集成测试。详见 [焦点与加载态](home-focus-loading.md)。

- Kotlin、Compose for TV、单 Activity、app 单模块，Hilt/KSP2、Navigation 3、生命周期感知 StateFlow。
- 首次登录页、服务器会话恢复、账号退出；官方 Jellyfin Kotlin SDK 封装于数据层，令牌使用 Android Keystore AES-GCM 保护，密码不持久化；401 清理无效会话。
- 动态媒体库顶栏，首页推荐/继续观看/最近添加/高分轨道，服务端分页片库和显式提交搜索，电影/系列详情、选季和演职人员。
- 独立根导航栈；各库筛选、排序及 UI 快照保留；稳定 ID 和布局就绪焦点恢复，主视觉可见区滚动，侧栏焦点限制及层级返回。
- UserMediaRepository 与服务端收藏；收藏失败反馈。SettingsRepository/DataStore 持久化三个偏好，按服务器和用户隔离。
- 前台目的地拥有 Media3 PlaybackSession、PlayerSurface，真实进度、暂停、跳转、倍速、轨道、选集、跨季队列、自动下一集和诊断。离开释放，后台暂停，起播/进度/停止向服务器上报。
- 内嵌和已有外挂字幕；字幕 Cues 文本/位图绘制，在线字幕搜索及字幕包不在本轮范围。
- 原型目录和素材、架构文档、官方技能均保留；DemoMediaRepository 只用于固定数据/测试，生产绑定为 JellyfinMediaRepository。旧演示播放 ViewModel 已移除。

## 验证

- Debug APK 构建通过，安装及启动成功。
- JVM 测试 11 项通过：状态恢复、失败重试、收藏失败、季度/继续观看隔离、导航、分页失败与取消、旧搜索结果隔离。
- TV 真实服务集成测试覆盖登录、搜索、设置返回、D-pad 季度及重建、播放首帧/时间推进/暂停/跳转/倍速、内嵌与外挂字幕、双音轨、跨季选集和续播。
- HEVC、4K SDR、无音轨样本在模拟器出首帧；格式集合不是所有设备兼容性承诺。
- Lint 无错误，最终检查 43 警告、3 提示，包含依赖更新、旧资源未使用、TV Banner/Manifest 等，不为了消除版本提示擅自升级工具链。最终 6 项 TV 集成测试全部通过。
- 测试种子 308 个媒体文件逐个 ffprobe 和完整解码成功。服务总计 40 部电影、22 系列、285 集；52 新作品有简介与演职人员，49 有海报、42 有评分。

## 命令和入口

PowerShell：只在当前终端设置 JAVA_HOME=D:/And/AndroidStudio/Rabbit/jbr、GRADLE_USER_HOME=C:/Users/<user>/.gradle，不改全局 Java。

- ./gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
- ./gradlew.bat :app:connectedDebugAndroidTest，使用 instrumentation 参数提供测试用户名与密码。
- app/src/main/java/com/guhh/joyfin/app：根导航和会话 ViewModel。
- data/remote：SDK 连接、网络模型映射；data/repository：内容、用户、偏好和播放契约。
- playback：前台播放引擎、状态和生命周期；feature：页面及 UI 状态。
- APK：app/build/outputs/apk/debug/app-debug.apk。模拟器服务器地址：http://10.0.2.2:8096/。

## 未完成验收

全页面逐像素比对、全部 D-pad 路径、进程死亡恢复、HLS 转码、HDR/Dolby Vision/音频直通、ASS 高保真排版未完整验证；3 个作品海报及多数演员头像仍缺。发布性能、Room 和后台播放仍为后续范围。具体边界见实施审查，不以静态剧照或编译通过替代真实播放证据。
