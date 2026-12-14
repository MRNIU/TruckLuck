# 大运临头 · TruckLuck

[![CI](https://github.com/MRNIU/TruckLuck/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/MRNIU/TruckLuck/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-14785F)](LICENSE)

**国道上，走大运靠躲。** 一款面向 PICO Space Pro 的第一人称 VR 街机游戏。

[试玩](#试玩原型) · [操作](#操作) · [玩法](#六种模式) · [双人对战](#局域网双人对战) · [贡献指南](CONTRIBUTING.md) · [反馈问题](https://github.com/MRNIU/TruckLuck/issues/new/choose)

![山间国道上的重卡与开局路牌](.github/screenshots/title.png)

默认开局时，第一辆重卡从中道驶来。你有三秒钟决定往哪边躲。下一波可能是并排的两辆车，也可能有车打灯变道。看一眼更远的车流，再决定下一步。

| 左右两道都有车，赶快回中道 | 夜路上慢了一步，起飞了！ |
| :---: | :---: |
| ![桥上两辆重卡并排驶来，路牌标出中道空档](.github/screenshots/dodge.png) | ![被撞后第一人称视点向上和向后移动](.github/screenshots/flight.png) |

*截图来自 PICO 6.3.0 模拟器上的 0.2.0 Release 包。实机手柄、振动、声音、双眼可读性、VR 舒适度和无线联机体验待验证。*

## 操作

坐着或站在原地即可。用头显观察，用手柄或路牌换道。撞飞只改变视点位置，视线始终跟随头显。设置里可以选择轻松、标准或困难，切换画风，开关音效、振动和减弱腾空。减弱腾空会缩小视点位移并关闭火花和碎片，飞行成绩保持相同。

| 操作 | 效果 |
| --- | --- |
| 点选路牌菜单 | 预览路段、车型和角色，选择模式、难度，查看成绩。选好后点返回 |
| A / X 或开局按钮 | 开局。单人躲避期间按 A / X 暂停，再按继续 |
| 任一摇杆横推或点选左右箭头 | 每次换一条道，两手摇杆回中再推可继续换道 |
| 暂停页 | 继续、重新开始或返回标题 |
| 结算后按 A / X 或点击按钮 | 再来一局。闯关成功可以进入下一关，双人对战可以重新建房或加入 |
| B / Y 或路牌返回 | 从子菜单、游戏或结算回标题，在标题退出。飞行期间也可返回 |

“来车”和“随后”各有三个格子，从左至右对应三条车道。**带白色横杠的红格是这波车抵达时占用的车道，黄线是你的位置。** 遇到变道车，注意转向灯和路牌箭头。车头抵达判定线时才检查所在车道。

## 六种模式

| 模式 | 目标 |
| --- | --- |
| 无尽 | 躲开越来越密集的车流，撞飞落地结算 |
| 闯关 | 三关分别有 6、8、10 波固定车流，可直接选关 |
| 限时 | 60 秒内抢分。撞车扣 2 分，最低 0 分。腾空时路牌保留倒计时和返回键，落地后恢复换道和暂停 |
| 极限 | 从高速开始，隐藏路牌上的车道和转向提示 |
| 大运 | 在 8 波车中挑一辆把自己撞飞。飞行距离每 0.1 米计 1 分，四舍五入。全部躲过得 0 分 |
| 双人 | 两人面对相同的车流。先被撞者落败，同时被撞为平局 |

无尽、闯关、限时、极限每躲过一辆得 1 分。进入最后 0.35 秒时还在来车道，在车头抵达前闪到空道就算擦肩。连续擦肩让本波得分从 2 倍递增到 5 倍，提前避让会结束连击。双人按各自躲过的车辆数计分，胜者也计入最后一波，胜负由生存决定。

## 挑选路段、车型和角色

在「路段」「车型」「角色」或「设置」顶部点 **二次元** 或 **写实**，可以直接对照同一场景。默认二次元，采用明亮分色。写实版保留低多边形轮廓，使用光照材质、实景天空和路面贴图。

- **路段**有国道、高速、隧道、夜路、雪山、沙漠、上海、月球、太平洋和极光湾。试试在上海看落日，或在月球上看地球升在路旁。
- **车型**可选混合或固定车辆。轿车最快，面包车次之，重卡撞飞距离较远，超宽运输车较慢但占相邻两道。解放、东风按重卡规则行驶，特斯拉、小米按轿车规则行驶。四款为原创无厂标造型。固定超宽车开局要向右躲。
- **角色**有快递员、赛车手、航天员、飞行员、向导，以及 DeepSeek 潜水员、GPT 机器人、Claude 星狐、桃桃螈和咕咕嘎嘎企鹅。选角时预览全身，对战时对方能看到你的角色，自己保持第一人称。

撞击时，PICO 3D 物理引擎模拟碎片旋转、着地和回弹。月球上碎片下落得更慢，同一辆车撞飞玩家的轨迹和得分与地球相同。

![开发版六条新路段，依次为上海、雪山、沙漠、月球、太平洋、极光湾](.github/screenshots/expedition.png)

*上图为 PICO 6.3.0 模拟器开发版截图。写实月球使用 [Solar System Scope](https://www.solarsystemscope.com/textures/) 的地球、云层和银河贴图，已合成、调色和重新投影，适用 [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)。[完整素材署名](app/src/main/assets/ART-CREDITS.txt)*

| 隧道里预览超宽运输车 | 夜路上与赛车手对战 |
| :---: | :---: |
| ![带警示条的黄色运输车，背后装有两段钢管](.github/screenshots/wide.png) | ![两人同在中道，右前方显示对手的赛车手模型](.github/screenshots/duel.png) |

## 局域网双人对战

两台设备使用同一版本，连接同一个允许互访的可信局域网。各自选择角色，进入「模式 → 双人 → 返回 → 双人房间」。

1. 房主选「创建房间」，把显示的 IPv4 地址和四位房间码告诉同伴。如果只显示回环地址，先检查局域网连接。
2. 同伴选「加入房间」，用数字键盘输入房主地址，点「房间码」，输入四位数字后点「加入房间」。
3. 连上后自动开局。路段、车型和难度由房主决定。画风和减弱腾空按各自的设置显示。对战不能暂停，任意一方退出或断线会结束本局。连接失败后重新建房。

默认单机离线。只有建房或加入时使用网络，双方直接交换房间码、角色、对局规则、随机种子、车道输入、判定时间和结算确认。连接不加密，仅用于可信局域网。没有公网匹配或成绩上传。详见[隐私说明](store/privacy.zh.md)和 [Privacy notice](store/privacy.en.md)。

新路段、车型和角色使用双人协议第 3 版，双方须安装同一开发版，无法和 0.2.0 候选包联机。房主可连续发送多帧，客机按顺序重放。网络持续拥堵时游戏会放慢，已连接的对手长时间无响应时对局中止。建房后等待玩家加入不受此超时限制。

「成绩」按模式保留最高分，另存总局数、躲过车辆、最长擦肩连击、最远飞行和对战胜场。仅完成结算的对局计入统计。成绩存放在应用私有目录，已关闭系统备份，清除应用数据会删除成绩。

## 试玩原型

目标设备为支持 PICO Spatial SDK 6.3 的 arm64-v8a 头显。应用使用 Full Stage，包名为 `com.mrniu.truckluck`。

**下载测试包**　登录 GitHub，在 [CI 构建记录](https://github.com/MRNIU/TruckLuck/actions/workflows/ci.yml?query=branch%3Amain) 中打开最近一次成功的运行，从 **Artifacts** 下载 `truckluck-debug-apk` 并解压。测试包保留 14 天。

**从源码构建**　准备 JDK 21、Android SDK 35 和 Build Tools 36.0.0，在仓库根目录执行以下命令。

```bash
./gradlew :app:assembleDebug -Ptruckluck.versionName=0.3.0-dev
```

安装包位于 `app/build/outputs/apk/debug/app-debug.apk`。安装、启动和截图步骤见[模拟器与设备指南](CONTRIBUTING.md#pico-模拟器与设备)。

## 后续计划

- [ ] 在 PICO Space Pro 真机验证输入响应、视点舒适度、声音与振动。
- [ ] 使用两台头显在同一 Wi-Fi 下验证双人对战、超时和断线。
- [x] 用固定车流校准变道提示，验证客机延迟、超时、断局重建和升级保留成绩。
- [ ] 在真机复核高速变道节奏、帧耗时和发热，再按试玩反馈调整模型细节。

## 开发入口

| 文件 | 修改内容 |
| --- | --- |
| [Round.kt](app/src/main/java/com/mrniu/truckluck/core/Round.kt) | 回合时钟、计分、碰撞和结算 |
| [Traffic.kt](app/src/main/java/com/mrniu/truckluck/core/Traffic.kt) | 车流组合、车型、车速、变道与关卡 |
| [ControllerInput.kt](app/src/main/java/com/mrniu/truckluck/content/input/ControllerInput.kt) | 摇杆回中和按键边沿 |
| [GameStage.kt](app/src/main/java/com/mrniu/truckluck/content/GameStage.kt) | 输入分发、帧时钟与生命周期 |
| [RoadSign.kt](app/src/main/java/com/mrniu/truckluck/content/RoadSign.kt) | 菜单、预警、房间和结算 |
| [GameSession.kt](app/src/main/java/com/mrniu/truckluck/content/GameSession.kt) | 菜单操作、对局和本地成绩 |
| [lan/](app/src/main/java/com/mrniu/truckluck/content/lan/) | 双人房间、帧同步和断线 |
| [Highway.kt](app/src/main/java/com/mrniu/truckluck/content/scene/Highway.kt) | 路段、角色、车辆及场景变换 |
| [ImpactDebris.kt](app/src/main/java/com/mrniu/truckluck/content/scene/ImpactDebris.kt) | 撞击碎片、重力与路面碰撞 |
| [FirstPersonView.kt](app/src/main/java/com/mrniu/truckluck/content/scene/FirstPersonView.kt) | 玩家车道、飞行轨迹与车头位置 |
| [Strings.kt](app/src/main/java/com/mrniu/truckluck/content/i18n/Strings.kt) | 中英文文案 |

TruckLuck 使用 Kotlin 和 Spatial Compose 构建，[GLB 模型](app/src/main/assets/models/) 和 [音效](app/src/main/res/raw/) 随包提供。外部贴图和基础网格分别遵循[素材署名与许可](app/src/main/assets/ART-CREDITS.txt)。工程约定见 [AGENTS.md](AGENTS.md)，版本记录见 [CHANGELOG.md](CHANGELOG.md)，分发前检查见 [store/RELEASE.md](store/RELEASE.md)。

[MIT License](LICENSE)
