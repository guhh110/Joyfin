# ASS 字幕接入记录

## 实现

使用 ass-media / ass-kt 0.5.1，所有 Media3 模块解析为现有 1.9.0。SubtitlePlaybackRuntime 配置 ASS 解析器、MKV 提取器和 OVERLAY_OPEN_GL；SubtitleLayer 使用 AndroidView 在与视频相同的矩形内显示 ASS 和 Media3 SubtitleView。普通字幕保留样式、定位和位图 Cue；ASS 不再随控制层出现而整体向上移动。字幕视图禁止子节点获得焦点。

实测上游 NoSampleRenderer 在暂停 seek 时没有及时刷新，因此采用 player.currentPosition 的公开时间源，播放时最多约 30Hz 提交绘制，暂停和轨道事件立即刷新。不依赖固定的内部 stream offset。图像合成和 libass 仍在库的独立线程执行。

播放目的地持有会话；跨集/重试时释放旧播放器、ASS 轨道、字体和渲染器，构建新运行时并保留播放速度。退出时先停止播放器回调，再释放 native 资源，重复 close 安全。当前不依赖库在 onMediaItemTransition 中仅 clear 集合的清理行为。外挂 ID 使用独立前缀与流索引，避免容器轨道 ID 冲突；Jellyfin 的原始流索引仍保留在 PlaybackTrack。设备声明补充内嵌 ASS/SSA 支持。

libass 读取 MKV 字体附件；本机 Android 字体回退已观察到中日文显示。生产 APK 不捆绑字体，也不新增在线字体或在线字幕搜索。测试素材为原创文本、静音纯色视频和 Android Roboto 字体附件，不含影视视频或音乐。生成工具为 tools/jellyfin/generate-ass-fixture.py，素材在 androidTest/assets，测试独立于构建目录即可运行。

## 构建与运行边界

- Debug 和启用 R8 的 Release 构建通过；反射字段 extractorOutput/subtitleSample 及 JNI 包名保留规则已加入 app/proguard-rules.pro。
- ASS 专项设备测试通过：实际屏幕像素确认中日文样式与颜色、内嵌/外挂显示、move 在 3s/13s 的位置变化，暂停 seek、速度设置、切回 SRT 和关闭后清屏。截图同时可观察描边、分层及逐字高亮。速度推进和跨季仍由真实服务集成测试覆盖。
- ARM64 libass.so 和 libasskt.so 的 LOAD 段对齐均为 0x4000，具备 16KB ELF 对齐；这不是 ARM 真机或全 APK 16KB 运行验收。
- 独立 R8 Compose instrumentation 测试包因测试框架与压缩应用间的 Trace/Kotlin/Composer 类加载失败，尚未执行到字幕测试。临时验证变体和临时规则已移除。Release 仅完成构建，不能声称压缩后播放通过。
- 尚未实测 ARM TV、HDR/DV、复杂矢量动画性能、SSA 旧版格式、位图字幕和所有外部字体缺失情况。

开源声明和精确 native 源码版本保存在 main/assets/licenses。包装库 MIT，但 native 还包含 FriBidi LGPL 等许可证；发布时需补齐匹配源码/构建及 LGPL 所需材料，不能把整个依赖说成 MIT。应用内未增加与原型无关的产品页面。

截图保留在忽略目录 build：ass-embedded-3s.png、ass-embedded-13s.png、ass-external.png；APK 保留在标准 build/outputs 下，不纳入 Git。

## 最终验证结果

Debug、R8 Release、12 项 JVM 测试通过，Lint 0 错误、50 警告、3 提示。TV 模拟器一次完整运行 11 项测试通过：ASS 专项 1 项、真实 Jellyfin 集成 6 项、焦点/加载 3 项、固定原型 1 项。真实服务集成增加 ASS 流索引选择和截图，build/jellyfin-ass.png 已目视确认“ASS 测试字幕”显示。服务端 ASS 未转换成 SRT；其与控制层重叠时会被控制层遮暗，位置保持字幕原始定义。

最终 Debug APK 52,599,835 字节（约 50.2 MiB），保留四 ABI。已覆盖安装到 emulator-5554。此轮未创建 Git 提交。
