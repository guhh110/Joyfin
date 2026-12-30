# Jellyfin 实施审查与验证

日期：2026-12-30。产品依据为 Joyfin-TV-Prototype；本轮已接入真实服务，仍不应称为所有页面的逐像素验收完成。

## 已修正的审查发现

| 原问题 | 当前处理 |
| --- | --- |
| 首页 632px、408px 直接当 dp，焦点引发首屏滚动 | 修正为 316dp、204dp；自定义 BringIntoViewSpec 只在离开可见区时滚动 |
| 详情主操作初始焦点将文案滚到顶栏后 | 540dp 主视觉，文案距底 209dp，剧集距底 27dp；截图核查完成 |
| 固定分类 enum 和系列专用模型 | 动态服务器库 ID/名称；电影、系列、实际可播放项目分别处理，时长和位置使用 ms |
| 页面加载演示全集再本地筛选 | 首页轨道、详情、服务端搜索、32 项分页查询；4K HDR 从实际规格判断，计数取真实匹配结果 |
| 根切换销毁旧库页面状态 | 每个根独立 Navigation 3 栈、SaveableState 与 ViewModelStore 装饰器 |
| 收藏写失败无反馈 | UserMediaRepository 执行服务写入，失败保留原收藏状态并显示可重试提示 |
| 偏好仅 rememberSaveable | DataStore，按服务器 URL、服务器 ID、用户 ID 隔离；动效同时遵循系统关闭动画 |
| 静态剧照、SavedStateHandle 伪播放与演示字幕结果 | 删除旧演示播放 ViewModel；真实 Media3 会话、视频 Surface、Cues 绘制与轨道覆盖；在线字幕不在本轮范围 |
| 离屏首集 FocusRequester 直接被方向覆盖引用 | 先滚动至稳定目标，等待目标参与布局，再请求焦点 |
| 同系列多集续播导致 LazyRow 重复 key | 首页继续观看按系列 ID 去重，实际起播项目保留为单集 ID |
| SDK 编译通过却在设备缺少日志类 | 显式补充 SLF4J API 与 no-op binding，不记录凭据或签名 URL |

## 实际验证

- 构建：Debug APK；JVM 状态/数据测试 11 项、TV 集成测试 6 项全部通过；Lint 0 错误、43 警告、3 提示。
- TV：Television_1080p，Android 16。使用真实服务、通过 instrumentation 参数注入凭据，测试 APK 不包含密码。
- 已通过：密码登录、搜索、设置逐层返回及入口焦点；跨库切换；D-pad 选季、所选季度 Activity 重建恢复；浏览季与播放项目隔离；选择单集与跨季下一集。
- 已通过：跨库切换后的未看筛选仍处于选中状态；设置切换写入 DataStore，Activity 重建后保持，再恢复原值。播放上报校验起播时的服务器/用户身份，退出后的旧会话不向新身份回写。
- 已通过：视频首帧、时间推进、暂停、10 秒快退/快进、倍速；双音轨选择、内嵌字幕开关；外挂英文 SRT 实际显示；退出后从服务端恢复位置。
- 已通过：HEVC、4K SDR 和无音轨测试视频在模拟器出首帧。静音音轨只验证选择和解码状态，不证明音频输出质量。
- 最终完整命令同时运行 assembleDebug、testDebugUnitTest、lintDebug、connectedDebugAndroidTest 成功；6 项设备测试失败数为 0。测试后重新安装 0.2.0 Debug APK，单独执行登录/导航测试成功，再启动 MainActivity，Status: ok。
- 合成库：32 部电影、20 系列、276 集，308 个项目逐文件 ffprobe 与完整解码通过。重复生成跳过已有视频，条目数不增加。
- 数据：52 个新作品有简介和演职人员；49 有海报、42 有评分。服务端 TMDb 网络超时后改用本地 NFO 和公开元数据补齐，来源保留。

## 仍需明确的边界

- 严格视觉：已修正首页/详情主要构图并检查真实截图；尚未完成全部页面、全部焦点状态与固定原型数据的逐像素比对。原型字体与 Android 字体也不完全一致。
- 素材：3 个新作品缺海报；多数演员和部分季度/剧集缺图，按缺失态展示，不伪造真实素材。其余作品演员姓名和类型已写入 NFO。
- 字幕：SRT 设备验证通过；ASS 基础解码与文本显示已接入，但不保证复杂排版、特效、字体和位图定位忠实还原。未做所有字幕格式组合验证。
- 播放协商：根据设备解码器生成能力，并接受服务端直接播放/串流/HLS URL；尚未强制触发和验收真实 HLS 转码。HDR、Dolby Vision、音频直通没有设备证据。
- 恢复：已测详情重建、季度选择和服务端续播；未证明强制停止/进程死亡后全部焦点及播放器轨道恢复。播放页面重建重新解析会话，不保留 Surface 或引擎对象。
- 本轮未加入 Room、后台播放服务、R8 发布基准、Baseline/Startup Profiles、Macrobenchmark；未改变现有 AGP/Kotlin/SDK。

## 重现命令

在当前 PowerShell 终端指定 JAVA_HOME 为 D:/And/AndroidStudio/Rabbit/jbr、GRADLE_USER_HOME 为 C:/Users/<user>/.gradle。

- ./gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
- ./gradlew.bat :app:connectedDebugAndroidTest，另外传入 android.testInstrumentationRunnerArguments.jellyfinUser 与 jellyfinPassword（从终端环境变量取值，不写入文件）。
- 测试服务准备命令见 ../tools/jellyfin/README.md。

报告路径：app/build/reports/tests/testDebugUnitTest、app/build/reports/androidTests/connected/debug、app/build/reports/lint-results-debug.html。生成数据和证据路径保留在 D:/JellyfinTest/media/joyfin-seed-v1。

项目 tools/jellyfin/catalogue/ 保存已取得 NFO/图片/公开来源及验证报告，不含视频或凭据。generate 会恢复缺失的本地元数据，支持无网络重建；本轮快照约 68 MiB。
