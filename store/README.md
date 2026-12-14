# 大运临头 · 商店与发布资料

0.2.0（2）为本地候选，尚未提审。项目名称与登记信息以本项目 APK、源码和工作流为准。

| 要做的事 | 打开 |
| --- | --- |
| 选择账号、创建应用、填写后台资料、准备分级和审核说明 | [商店登记表](REGISTRATION.md) |
| 逐段复制名称、一句话介绍、版本介绍和完整简介 | [中文](listing.zh.md) · [English](listing.en.md) |
| 发布隐私说明 | [中文](privacy.zh.md) · [English](privacy.en.md)，候选公开地址见登记表 |
| 配置可选的 GitHub 远端签名 | [四个 Actions Secrets 及取值位置](GITHUB.md) |
| 核对签名、构建和验收状态 | [发布检查清单](RELEASE.md) |

## 本机交付目录

仓库根目录的 `store-assets/` 已忽略。安装包、商店素材和签名资料分开保管。

- `TruckLuck-0.2.0-release.apk` 为正式签名安装包，单独上传到版本管理。
- `TruckLuck-0.2.0.zip` 是下表所列的素材和填表资料，先解压再按栏目选用。压缩包没有 APK、密钥、口令、主体证件或后台凭据。
- `TruckLuck-0.2.0-details.jpg` 为详情图预览，左中文、右英文，仅供选图。
- `TruckLuck-0.2.0/` 为解压后的目录。以下路径以该目录为起点，语言目录 `zh` 和 `en` 分别对应中文和英文。

| 目标栏目 | 文件 | 规格和用途 |
| --- | --- | --- |
| 图标 | `icon/ic_launcher.png` | 1024×1024 PNG，来自 APK 的图标资源 |
| 空间图标 | `icon/icon_3d_layer_0.png`、`icon/icon_3d_layer_1.png` | 背景、前景各一张。距离场仅供应用启动器使用 |
| 横版海报 | `posters/{zh,en}/poster-wide-2560x1440.jpg` | 每种语言 1 张 |
| 方版海报 | `posters/{zh,en}/poster-square-1024x1024.jpg` | 每种语言 1 张 |
| 游戏截图 | `screenshots/{zh,en}/*.png` | 每种语言 6 张原始 2560×1440 截图，来自正式签名包在 PICO 6.3.0 模拟器上的运行画面 |
| 详情图 | `details/{zh,en}/detail-01…06-2560x1440.jpg` | 每种语言 6 张，含说明文字。仅供允许排版的详情栏目使用 |
| 资料 | `copy/` | 登记表、双语文案与隐私说明 |
| 设计源文件 | `art/`、`source/` | PNG 海报母版、海报 HTML、图标 SVG 和详情图模板 |

推荐截图顺序为 `title` 山间国道、`bridge` 桥上避让、`wide` 隧道超宽车、`flight` 夜路起飞、`result` 大运结算、`duel` 局域网对战。每种语言单独选取，不混合提交。需要实际设备截图时按[设备指南](../CONTRIBUTING.md#pico-模拟器与设备)重拍。不要用宣传图替代运行截图。未提供可选宣传视频，旧版开发录像不用于提审。

准备口径为名称不超过 50 字符，一句话不超过 60 字符，两段长文各不超过 8000 字符。每张图片按 4 MB 以内准备。提交时再对照 [PICO 发布前准备](https://developer.picoxr.com/document/distribute/app-publish-prepare/)和目标地区控制台核对字段、格式与截图来源。

## 重做宣传图和详情图

保留[海报母版](art/)和上述截图目录。使用已安装 Chrome 或 Chromium、FFmpeg、Noto Sans CJK SC 和 DejaVu Sans 的环境，在仓库根执行以下命令。可用 `CHROME` 指定浏览器可执行文件。

```bash
./store/assets/render.sh
```

[脚本](assets/render.sh)按 `gradle.properties` 中的版本号定位素材目录。它从应用资源复制图标，从母版导出 JPG 海报，用[双语模板](assets/detail.html)和原始截图生成详情图。脚本不会抓图、签名、更新压缩包或上传文件。更改文案与图片后须同步更新交付目录和压缩包。
