# Joyfin

Joyfin 是一款面向 Android TV、Google TV 和 Android 手机的 Jellyfin 客户端。连接自己的 Jellyfin 服务器，即可浏览媒体库、播放电影与剧集，并延续观看进度。

应用采用深色界面，分别适配电视遥控器和手机触摸操作。一个 APK 同时支持 Android 9 及以上的手机与 TV，包含 ARM32、ARM64、x86 和 x86_64 架构。

## 功能

- 手动连接或查找同一局域网中的 Jellyfin 服务器，使用账号或 TV 快速登录。
- 浏览媒体库、搜索作品、查看电影与剧集详情。
- 收藏整部剧即可加入独立追剧页，查看下一集、未看集数与追平状态；同一 Jellyfin 服务器和用户下共享收藏及观看进度，刷新后同步。
- TV 首页首屏采用全屏主视觉与最多六个候选：默认三部续看、三部最近加入作品交错排列，缺额互补。同剧去重，优先最近观看活动，发现位排除完整续看池。下方继续观看、最近加入和媒体库栏目沿用原有顺序与设置；手机保留原有轮播。
- TV“继续观看”栏目每部剧只显示最近观看的一集，电影独立展示，按观看时间排序；长按操作仍只作用于当前显示的分集。
- TV 首页与详情、媒体库、追剧、搜索、人物、设置、片库体检复用 Cinerama 全局导航栏；登录界面沿用同一深色样式。播放器控制直接叠加在画面上，不显示独立黑色底板，保留边缘渐变及统一选择面板。
- 查看剧集、演职人员和相似作品，管理收藏与继续观看。
- 切换媒体版本、画质、音轨、字幕与播放速度。
- 播放控制栏使用纯图标，TV 聚焦或手机长按可查看名称；底部“更多”统一提供播放设置，技术状态与自动兼容说明收录于播放诊断。
- 普通控件以 1.5dp 银灰细框表示聚焦，主按钮始终白底深字、聚焦时绘制层居中放大至 1.06 倍，不叠加边框或改变占位；已生效值以灰底表示选中。顶部导航与播放器快捷栏使用 20% 选中灰底，聚焦时横向展开并提亮图标和名称，不叠加勾选、圆点或短线；组件规范见 [交互状态](app/INTERACTION_STATES.md)。
- 遥控器左右键或快进／快退键短按预览 10 秒，长按以 10／30／60 秒逐级加速；松开 600ms 后统一跳转，确认可立即跳转、返回取消。手机双击或按钮立即跳转 10 秒，连续操作累计反馈；滑动与拖动在松手时提交。时间提示靠近进度区，不再显示操作教程。
- 播放器内在线搜索、下载并应用字幕，支持来源配置、文件选择与字幕偏移；不再提供独立字幕管理页。

播放器基于 Media3 与 libass，使用系统音频解码／直通，并通过 [Jellyfin FFmpeg 音频扩展](https://github.com/jellyfin/jellyfin-androidx-media)补充 DTS、DTS-HD 和 TrueHD 等格式的解码能力。默认使用不限码率的原画设置，实际播放方式取决于设备能力、音视频格式、网络条件与 Jellyfin 服务端协商结果。

## 下载与安装

安装包见 [GitHub Releases](https://github.com/guhh110/Joyfin/releases)。手机与 TV 使用同一通用 APK。覆盖升级需要与已安装版本使用相同的签名证书。

## 从源码构建

构建环境：

- JDK 21
- Python 3
- Android SDK 37（平台包名为 `platforms;android-37.0`）

通过 `JAVA_HOME` 指定 JDK，通过 `ANDROID_HOME` 或 `local.properties` 中的 `sdk.dir` 指定 Android SDK。项目包含 Gradle Wrapper，首次构建需要下载 Gradle 和依赖；也可通过 `GRADLE_BIN` 指定 Gradle 可执行文件。

Android 17 的 API 37 平台从次版本号开始命名，SDK 仓库里只有 `platforms;android-37.0`（以及 `37.1`、`37.2`），没有 `platforms;android-37`。安装组件：

```bash
sdkmanager 'platforms;android-37.0' 'build-tools;37.0.0'
```

在项目根目录执行：

```bash
./build.sh                   # 构建使用开发签名的 Preview APK
./build.sh --offline         # 使用已缓存的依赖构建
./build.sh --dry-run         # 查看构建命令
```

Preview 构建启用 R8 和资源优化，并包含 UI 场景预览入口。正式 Release 构建不包含该入口。设置以下签名环境变量后，可运行 `./build.sh --release` 构建正式 APK：

| 环境变量 | 说明 |
| --- | --- |
| `JOYFIN_KEYSTORE_PATH` | 签名密钥库路径 |
| `JOYFIN_STORE_PASSWORD` | 密钥库密码 |
| `JOYFIN_KEY_ALIAS` | 签名密钥别名 |
| `JOYFIN_KEY_PASSWORD` | 签名密钥密码 |

构建产物输出到 `dist/`，包括 `Joyfin-版本号.apk`、`SHA256SUMS.txt`、构建日志和 Gradle 输出元数据。版本号读取自本次构建元数据。

## 自动发布

GitHub Actions 发布工作流位于 `.github/workflows/release.yml`。推送与应用版本一致的 `v主版本.次版本.修订号` 标签时，工作流构建正式通用 APK，校验版本、签名证书和架构后发布 GitHub Release。签名凭据通过仓库的 Actions Secrets 配置。

## 代码结构

- `ui/features/`：按功能组织的页面，TV 与手机布局分别位于各功能的 `tv/`、`mobile/` 目录。
- `ui/components/`：共享界面组件。
- `data/`、`session/`：数据访问与会话管理。
- `playback/`：播放控制、能力检测与播放诊断。

以上路径均相对于 `app/src/main/java/dev/joyfin/`。网络请求使用 Retrofit 与 OkHttp，数据序列化使用 Kotlin Serialization。

页面布局优先把高度留给内容。导航和页面标题栏各保持单行，标题使用统一字号并在过长时省略；数量、排序、筛选和常用操作尽量放在同一条紧凑工具栏。窄屏或大字体下，工具横向滚动，避免自动堆成多行。人物介绍等完整说明通过正文或信息弹层查看。

## 第三方组件

Jellyfin FFmpeg 音频扩展发布包采用 GPL-3.0 许可证，其源码和许可证见[上游仓库](https://github.com/jellyfin/jellyfin-androidx-media)。
