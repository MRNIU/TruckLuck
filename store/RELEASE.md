# 发布检查清单

当前候选为 **0.2.0（2），已在本地正式签名，未发布**。以下软件检查记录于 2026-12-14。真机验收与商店审核尚未进行。

## 候选包

- [x] 核对 [gradle.properties](../gradle.properties) 与 APK，包名 `com.mrniu.truckluck`，版本从 0.1.0（1）升至 0.2.0（2）。已更新 [CHANGELOG](../CHANGELOG.md)。
- [x] JVM 单测 44 项全部通过，无跳过。Debug 与 Release 构建通过，两个变体的 Lint 各有 7 条警告，均无错误。
- [x] 检查 Release Manifest 和 APK 资源。最低及目标 API 均为 35，仅打包 arm64-v8a，Spatial SDK 6.3.4，含两层启动图标及对应距离场，系统备份与成绩迁移已排除。
- [x] 检查 `INTERNET` 权限、房间明文提示和双人报文。双方不交换历史成绩或头显姿态。
- [x] 两台 PICO 6.3.0 模拟器（Android 16，swan_arm64，关闭音频）全新安装正式签名包。验证中英文菜单、桥上避让、隧道超宽车、闯关第三关并排车和夜路大运撞飞 6 米得 60 分。
- [x] 正式签名包经 ADB 转发联机。中文房主不动，英文客机左移，房主落败得 0 分，客机获胜得 1 分。强制停止客机后重启，保留 3 局、躲过 2 辆、对战 1 胜，闯关、大运、双人最高分分别为 1、60、1。
- [x] Debug 从 0.1.0 覆盖升级保留 1 局及 6 米记录。双模拟器另测平局、对局中停止客机后双方局数不变、房主重建及退出释放端口。建房后让模拟器休眠，应用停止时端口已关闭。不同签名的安装包不能互相覆盖。
- [ ] 按[贡献指南](../CONTRIBUTING.md)在目标头显验收，记录 PICO 系统版本、SDK 版本和实际支持的设备。
- [ ] 两台头显验证同局车流、角色、胜负与平局、错误房间码、断线及返回重建。实测声音、振动和两档腾空幅度。

### 首轮性能与节奏对照

| 条件 | 0.1.0 | 0.2.0 初版 |
| --- | --- | --- |
| devbox JVM 回环，每 11 ms 提供一帧，共 180 帧。模拟客机独立延迟每条回复 0 / 40 / 80 ms | 推进 1980 / 528 / 286 ms | 推进 1980 / 1980 / 1980 ms |
| JVM 预热后重复读取同一避让路牌 20 万次，强制快照逃逸 | 80 字节/次 | 0 字节/次 |
| 固定种子 57、极限、困难、轿车，前 150 波中成为首车前已开始横移的变道车 | 50/50 | 0/50 |
| 同一模拟器 Debug，限时保持中道，14 秒 `atrace` 主线程 `Choreographer#doFrame` 回调次数 | 840 | 840 |
| 同次回调耗时 P95 / P99，间隔超过 25 ms 的次数 | 9.74 / 10.19 ms，1 次 | 7.75 / 15.12 ms，3 次 |

首轮每版各采一次。另用 `pico-cli perf live run` 采样 16 秒，空间运行时平均为 65.93 / 66.13 FPS，两次均报 SPR 未达标，应用 CPU 均值为 9.71% / 11.39%。初版最慢的三次回调出现在限时模式落地复活时，耗时约 29.3、27.6、25.1 ms，涉及路牌重建与布局。

### 0.2.0 路牌及场景调整前后

限时腾空与落地复用同一路牌布局，场景减少重复变换。沿用上述 14 秒模拟器 Debug 流程，重新采集调整前后的主线程回调。

| 版本 | 回调次数 | P95 | P99 | 最长回调 | 间隔超过 25 ms |
| --- | ---: | ---: | ---: | ---: | ---: |
| 本轮调整前 | 840 | 5.35 ms | 10.17 ms | 20.93 ms | 0 次 |
| 最终代码，含四条道路更新 | 840 | 1.13 ms | 8.75 ms | 10.11 ms | 0 次 |

最终样本中，三次落地复活回调约为 9.5、9.5、8.6 ms。每组仅一次采样，轮次间有波动。回调耗时无法说明头显呈现帧率，模拟器也缺少应用 FPS 和有效温度数据。SPR、长帧、发热和 Wi-Fi 输入延迟需在目标设备复核。

## 签名与自动化

发布时使用本项目独立的签名密钥，单独备份。不要提交签名文件、口令或导出的签名材料。仅在本机配置根目录的 `keystore.properties`，字段名为 `storeFile`、`storePassword`、`keyAlias`、`keyPassword`。路径相对于根目录，例如 `keystore/truckluck-release.jks`。

```bash
./gradlew :app:testDebugUnitTest :app:lintRelease :app:assembleRelease
"$ANDROID_HOME/build-tools/36.0.0/zipalign" -c -P 16 4 app/build/outputs/apk/release/app-release.apk
"$ANDROID_HOME/build-tools/36.0.0/apksigner" verify --print-certs app/build/outputs/apk/release/app-release.apk
```

缺少签名配置时产生的未签名包不能分发。Debug 包仅供测试。

[Release 工作流](../.github/workflows/release.yml) 使用独立配置的 `ANDROID_KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`、`KEY_ALIAS` 和 `KEY_PASSWORD`。普通分支手动触发可构建签名产物。标签须与有效版本匹配，例如 `v0.2.0`。在版本标签上运行会触发 GitHub Release，事先核对发布授权。

- [x] 本地隔离演练确认版本标签不符和密钥缺失时会失败。未配置远端签名密钥，未运行远端发布工作流。
- [x] 正式包通过 16 KiB 对齐检查与 APK 验签。签名证书与 TruckLuck 独立密钥匹配，证书 SHA-256 为 `050b4d35db556028a8c45c53e1f352ff9ff3bdfdc0d42a8417d17559bace5311`。
- [ ] 密钥库及加密副本均只在本机，副本不含口令配置。分发前安排独立备份和恢复验证。后续升级沿用同一签名。

## 商店准备

- [x] 复核[中文简介](listing.zh.md)和[英文简介](listing.en.md)。路牌 G318、G50 是场景装饰，不宣称还原真实路线或得到车辆品牌授权。
- [x] 准备[完整及分层图标](../app/src/main/res/drawable-nodpi/)、[双语横版和方版宣传图](art/)、[中文隐私说明](privacy.zh.md)和[英文隐私说明](privacy.en.md)。正式签名包在模拟器上拍摄中英文各 6 张 2560×1440 截图，涵盖标题、桥上避让、隧道超宽车、夜路撞飞、结算和双人对战。
- [x] 双语隐私说明列出项目维护者 The TruckLuck Contributors 和[项目反馈页](https://github.com/MRNIU/TruckLuck/issues)，提醒玩家不要提交个人资料。
- [ ] 按 [PICO 首次发布指南](https://developer.picoxr.com/document/distribute/app-publish-first-version/) 和目标地区控制台复核素材与截图。填写分级问卷，说明第一人称交通碰撞、模拟腾空、无血腥画面、局域网双人，无聊天或付费项目。由平台确定分级。
- [ ] 核对发布账号主体和联系渠道，复核平台 SDK 数据用途，提供公开可访问的隐私链接。
- [ ] 在目标设备上验证全新安装、升级及退出。候选包验收完成后再填写商店兼容范围。
