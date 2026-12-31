# Joyfin

面向 Android TV 的 Jellyfin 客户端，使用 Kotlin、Compose for TV 和 Media3。当前为开发测试阶段，包名 com.guhh.joyfin，支持 Android 8.0（API 26）及以上版本。

## 当前功能

- 连接自己的 Jellyfin 服务器、密码登录和会话恢复。
- 推荐、继续观看、真实媒体库、筛选排序、搜索、电影/系列详情和季度选择。
- 真实播放、进度回写、续播、选集与跨季下一集、音轨/字幕/倍速切换。
- 基于 libass 的内嵌/外挂 ASS 渲染，以及普通字幕显示。
- D-pad 遥控器导航、点按/长按跳转和独立侧栏。

Joyfin 不提供影视内容。开发测试库使用真实作品元数据与静音合成视频，不代表收录实际影视资源。

## 安装与使用

正式发版后从 [Releases](https://github.com/guhh110/Joyfin/releases) 下载 APK。Debug APK 可在 [Actions](https://github.com/guhh110/Joyfin/actions) 的成功任务中下载，保留 7 天。调试与正式签名不同，不能相互覆盖；卸载会删除本地登录与偏好。

## 构建与验证

单 Activity、单 app 模块，Hilt、ViewModel、Repository、Flow 和 Navigation 3。使用与当前 AGP/Gradle 兼容的 JDK（CI 为 21）、Android SDK 37 与 Build Tools 37.0.0。依赖版本见 gradle/libs.versions.toml；本机 SDK 路径放在忽略的 local.properties。

构建检查：bash ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug

本地打包：bash ./build.sh

GitHub 只保留 Release 工作流：main 推送和 PR 自动构建检查；手动模式 check 执行无密钥检查，verify 验证正式签名但不发布，publish 发布已存在且与应用版本一致的 vX.Y.Z 标签。手动默认 check；verify/publish 仅允许从 main 运行。推送 vX.Y.Z 标签仍会自动发布。
