# GitHub 自动构建与发布

从 guhh110/Joyfin-1 迁移 release.yml、签名预检及 APK 校验，适配 com.guhh.joyfin、minSdk 26 和当前单模块 Gradle 项目。

## 日常 CI

推送 main、向 main 提 PR 或手动运行 Android CI：JDK 21，SDK 37.0 / Build Tools 37.0.0，执行 Debug、JVM、Lint 与 R8 Release 构建。CI 无正式签名 Secrets，仅 Debug APK 与 SHA256SUMS 保留 7 天；未签名 Release 不作为可安装版本发布。不在云端运行依赖本机 Jellyfin 的设备测试。

## 正式发布

在 app/build.gradle.kts 修改 versionName 和递增 versionCode，提交并推送；创建与 versionName 严格对应的 vX.Y.Z 标签并推送。也可在 Publish Android release 手动输入已存在的标签。标签必须包含本次迁移后的工作流与 build.sh。当前工程版本 0.2.0，不自动继承旧包 dev.joyfin 的 0.2.16；新包属于独立 Android 应用。

流程先确认签名配置，随后安装工具链、检查 keystore/alias/密码/证书，运行 JVM 与 Lint，构建签名 Release。校验 APK 实际包名、版本、最低 SDK、非 debug、单签名、四 ABI 和 SHA-256。先创建 draft Release，上传 Joyfin-X.Y.Z.apk、SHA256SUMS.txt、SIGNING-CERT-SHA256.txt 与 output-metadata.json，再公开。已存在的 Release 拒绝覆盖。签名文件仅写入 runner 临时目录，退出与失败均清理，不上传构建日志或签名材料。

## 需要配置的签名 Secrets

新仓库 Settings → Secrets and variables → Actions → Repository secrets：

- JOYFIN_KEYSTORE_BASE64
- JOYFIN_STORE_PASSWORD
- JOYFIN_KEY_ALIAS
- JOYFIN_KEY_PASSWORD
- JOYFIN_SIGNING_CERT_SHA256

Secret 名称沿用旧仓库；GitHub 无法导出旧值，必须从原始签名备份重新填入。不要在 issue、提交、日志或聊天中粘贴私钥与密码。新包发布后更新必须持续使用同一证书；工作流不会自动新建或替换签名。

本地使用 bash build.sh（Debug），或在四个签名环境变量就绪时 bash build.sh --release；--offline 可复用缓存，--dry-run 不构建。输出 dist/ 已忽略。版本读取 AGP output-metadata.json，不从文件名猜测。

## 发布边界

迁移不等于已正式发版。签名 Secrets 尚未配置时 Release 会提前失败；不创建演示 tag/Release。原生字幕组件包含 LGPL 依赖，公开二进制发布前需准备匹配源码、构建与重链接材料，见 app/src/main/assets/licenses/ASS-NOTICE.txt。
