# Joyfin Jellyfin 测试库

真实作品元数据，合成测试视频；不下载影视视频或音乐。默认写入 D:/JellyfinTest/media/joyfin-seed-v1，保留原来的媒体样本。

要求 Python 3.12、PATH 中的 FFmpeg/ffprobe。使用环境变量 JOYFIN_PASSWORD 和可选的 JOYFIN_USER 认证；不要把密码或 token 写进文件。

依次执行：

1. python tools/jellyfin/seed.py generate
2. python tools/jellyfin/seed.py decode
3. python tools/jellyfin/seed.py import
4. 等待 Jellyfin 扫描完成，再执行 python tools/jellyfin/seed.py user-state
5. python tools/jellyfin/catalogue.py

generate 建立 32 部电影、20 个系列和 276 集，共 308 个有效媒体文件。重跑跳过已生成视频、保留丰富化 NFO。decode 对每个项目执行完整视频解码并保存 verification.json。模板位于根目录 templates，不注册为媒体库。manifest.json 记录稳定种子 ID、路径、编码模板和 synthetic 标记。

catalogue/ 固化本轮 NFO、图片及来源报告，不含视频或凭据。generate 在缺少本地元数据时从此目录恢复，重建不依赖网络。archive.py 可在检查元数据后更新快照。

import 注册或附加四个库并触发扫描。默认仅本地 NFO，避免外网刮削让逐集扫描长期阻塞。configure.py 为此专用测试服务调整续播阈值并关闭在线提供方；显式传 --online 才启用在线刮削。catalogue.py 固化服务端已有描述、评分、演职人员和图像。public_metadata.py 使用公开 Wikipedia 描述及海报补齐缺失项，记录来源并在 429 时停止，之后再重试。credits.py 提供真实演职人员姓名及类型；prototype_metadata.py 将用户提供的原型图片及文字用于对应七个系列，不拿无关图片冒充作品。

verify 仅检查流和时长；reset 仅接受末级名为 joyfin-seed-v1 且含 .joyfin-seed 标记的目录，执行前先停止扫描。它不删除原来的 movies、shows，也不自动删除 Jellyfin 数据库。重新生成后执行 import 并等待扫描完成。

本轮已验证：308 个文件 ffprobe 和完整视频解码通过。包含 H.264、HEVC、720p/1080p/4K SDR、双音轨、无音轨、内嵌与外挂 SRT、外挂 ASS，包含电影和剧集 12 分钟片段。音频为静音，不含影视声音。HDR、Dolby Vision 不是这些生成文件的能力。重跑 generate 跳过所有视频，仍为 308 个项目。媒体加模板约 122 MiB。

最终服务扫描完成：40 部电影、22 个系列、285 集（包含原有 8 部电影、2 个系列、9 集）。新增库的 52 个作品均有描述和演职人员，49 个有海报，42 个有来源评分；缺失数据留空。钢之炼金术师FA、进击的巨人、雾山五行暂缺海报，多数新增演员没有头像。部分季度/集数专用于测试，不表示作品真实发行规模。原型中的评分仅作为用户提供的演示数据，公开补充数据记录于 public-metadata-sources.json。

后续修复：Jellyfin 服务已配置本地 FlClash 代理，TMDb 请求恢复；雾山五行 ID 改为 102788，种子路径保留原稳定 ID。52 个作品现全部有海报/背景。set-service-proxy.ps1 需管理员运行，-Remove 撤销；refresh-metadata.py 和 fill-missing-images.py 只补缺，不替换已有视频/素材。详见 docs/prototype-polish.md。
