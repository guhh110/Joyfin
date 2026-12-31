# ASS 字幕库选型

核对日期：2026-12-31。已接入稳定版 0.5.1，实际实施和验证见 [ASS 接入记录](ass-subtitle-status.md)。下文保留选型时的依据及验收要求。

## 现有缺口

PlaybackSession 已将 ASS/SSA 外挂声明为 TEXT_SSA，但使用默认 ExoPlayer。PlayerScreen 将 cue.text 转成 String 后统一绘制在底部，丢失 spans、定位、字号和分层信息，控制层出现时还会移动字幕。Media3 自带 SSA 解析支持部分样式，并非完全不支持；但不能代替完整 libass 动态渲染。仅增加 MIME 或把 ASS 转成 SRT 都不满足本任务。

## 推荐

使用 [peerless2012/libass-android](https://github.com/peerless2012/libass-android)，候选 Maven 坐标 `io.github.peerless2012:ass-media:0.5.1`。GitHub 稳定版为 0.5.1，0.6.0-rc01 为预发行版，不直接采用 master 示例。

- [稳定版扩展说明](https://github.com/peerless2012/libass-android/blob/v0.5.1/lib_ass_media/README.md)提供 ASS/SSA、外挂配置及多种渲染模式。
- [Jellyfin Android TV 版本配置](https://github.com/jellyfin/jellyfin-androidtv/blob/master/gradle/libs.versions.toml)实际声明了同一个 ass-media 0.5.1 依赖，已超出仅凭候选库自述的使用证据。
- Maven Central 0.5.1 POM 依赖 Media3 1.8.0；项目当前为 1.9.0。应统一所有 Media3 模块到项目版本，检查解析图、编译和运行，不能据此直接宣称二进制兼容。
- 已下载检查原生 `ass-0.5.1.aar` 的 ZIP 目录，包含 arm64-v8a、armeabi-v7a、x86、x86_64 的 libass.so/libc++_shared.so，具备当前模拟器 ABI。未进行 ELF 16KB 对齐实测。
- 包装库 MIT；libass 上游 ISC。最终需核对实际 AAR 所含 FreeType、HarfBuzz、Fontconfig 等依赖和字体许可证，保留对应声明。

## 适合 Joyfin 的集成方式

优先试验稳定版 `OVERLAY_OPEN_GL`：ASS 在独立透明视图中动态绘制，避免把字幕烧进视频，不直接改变现有视频输出。库文档称该模式支持动画且不阻塞 UI；HDR/DV 和低端设备表现仍需真机验证。CUES 模式不支持动态效果；Canvas 叠加可能阻塞 UI；0.6 的 EFFECTS_ATLAS 不属于本次稳定版候选。

PlaybackSession 拥有 AssHandler 和播放器工厂配置，接入 AssSubtitleParserFactory、withAssMkvSupport、withAssSupport；UI 用 AndroidView 承载 AssSubtitleView，和 PlayerSurface 使用同一个视频可见矩形。控制面板覆盖在字幕之上，不再把 ASS 整体移到底部或随控制层移动。普通字幕使用 Media3 SubtitleView 保留 Cue 的样式和定位，防止两条渲染路径重复显示。

稳定版源码已确认：MKV 提取器可读取字体附件，AssHandler 提供 addFont、轨道和 release 接口。外挂字体来源与系统中文字形回退需单独验证，不能假定服务端会自动提供所有字体。字幕 ID 使用独立稳定映射，避免与容器轨道 ID 冲突；不得简单改 ID 后破坏现有轨道选择及 Jellyfin 上报。

关键兼容风险：AssMatroskaExtractor 通过反射读取 Media3 私有字段 extractorOutput/subtitleSample。除 Debug 外，需验证 R8 Release 并补充适当保留规则；字体提取、跨集切换及原生释放需要验收。不要无条件升级整个 Media3 来迁就 master。

## 其他候选

[LumeraD3v/assrender](https://github.com/LumeraD3v/assrender)：Apache-2.0 包装库，基于 libass，README 声称支持样式、动画和 MKV 字体；当前仅列出 arm64-v8a/armeabi-v7a，提交历史较少，也使用提取器反射。相比之下不优先用于当前 x86_64 模拟器工作流。

[libass/libass](https://github.com/libass/libass)：成熟的 ASS/SSA 渲染核心，自行 JNI/NDK 包装会增加构建、字体、时间同步及生命周期维护成本；已有 Media3 包装时无需先重复实现。

## 接入验收

用自建无版权文本测试 ASS：中日文双语、多个字体、定位/分层/描边、move/fad/t、逐字高亮、MKV 字体附件和外挂 ASS。实际检查暂停、跳转、倍速、关闭字幕、切轨、跨季下一集及退出重新进入；确认没有旧字幕残留。保留 SRT 和位图字幕回归，检查宽屏黑边下坐标一致、D-pad 不进入字幕视图，最后验证模拟器及 ARM TV。调研阶段未执行这些运行验证。
