# 大运临头 · TruckLuck

[![CI](https://github.com/MRNIU/TruckLuck/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/MRNIU/TruckLuck/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-14785F)](LICENSE)

**国道上，走大运靠躲。** 一款面向 PICO Space Pro 的第一人称 VR 街机游戏。

[试玩原型](#试玩原型) · [操作](#操作) · [后续计划](#后续计划) · [贡献指南](CONTRIBUTING.md) · [反馈问题](https://github.com/MRNIU/TruckLuck/issues/new/choose)

![第一人称站在 G318 中间车道，红色重卡正对玩家，路牌上显示游戏名和开局按钮](.github/screenshots/title.png)

第一辆重卡正冲你驶来。你有三秒钟决定，往左还是往右？

躲过一辆得一分。之后每辆车随机选道，车速逐步提高。慢了一步，你会被撞得向后腾空，落地结算。

| 换到左道，拿下第一分 | 没躲开，起飞了！ |
| :---: | :---: |
| ![玩家在左道，路牌显示躲过一辆，下一辆从右道驶来](.github/screenshots/dodge.png) | ![撞击后视点升高，能看到红色重卡的车顶](.github/screenshots/flight.png) |

*以上画面均截自 PICO 模拟器。当前为单人原型，真机手柄响应和 VR 舒适度尚待验证。*

## 操作

头显控制观察方向，摇杆或路牌控制换道。坐着或站在原地即可操作。撞飞时视点向上和向后移动，画面不强制翻滚。

| 操作 | 效果 |
| --- | --- |
| A / X 或点选路牌按钮 | 开局、结算后重玩 |
| 任一摇杆横推或点选路牌上的左右箭头 | 向左或向右换一条道，摇杆回中再推可继续换道 |
| B / Y 或路牌上的返回、退出 | 回标题，在标题退出 |

路牌上的红色标记表示来车车道。车头抵达判定线时，和来车处在同一车道就会被撞。分数只保留在本局内。

## 试玩原型

目标设备为支持 PICO Spatial SDK 6.3 的 arm64-v8a 头显。应用使用 Full Stage，包名为 `com.mrniu.truckluck`。

**下载测试包**　登录 GitHub，在 [CI 构建记录](https://github.com/MRNIU/TruckLuck/actions/workflows/ci.yml?query=branch%3Amain) 中打开最近一次成功的运行，从 **Artifacts** 下载 `truckluck-debug-apk` 并解压。测试包保留 14 天。

**从源码构建**　准备 JDK 21、Android SDK 35 和 Build Tools 36.0.0，在仓库根目录执行以下命令。

```bash
./gradlew :app:assembleDebug
```

安装包位于 `app/build/outputs/apk/debug/app-debug.apk`。安装、启动和截图步骤见[模拟器与设备指南](CONTRIBUTING.md#pico-模拟器与设备)。

## 后续计划

以下功能尚未实现。

- [ ] **场景选择**。开局前预览并选择国道路段。
- [ ] **车型选择**。选择迎面驶来的车辆，预览外观并说明车型对玩法的影响。
- [ ] **人物模型选择**。提供角色预览，让玩家选择自己的形象，游玩时保持第一人称。
- [ ] **多人游戏**。支持多人加入同一局，同步来车、玩家位置、碰撞与结算，并展示其他玩家选择的模型。

## 开发入口

| 文件 | 修改内容 |
| --- | --- |
| [Round.kt](app/src/main/java/com/mrniu/truckluck/core/Round.kt) | 车速、车道、计分、碰撞和结算 |
| [ControllerInput.kt](app/src/main/java/com/mrniu/truckluck/content/input/ControllerInput.kt) | 摇杆回中和按键边沿 |
| [GameStage.kt](app/src/main/java/com/mrniu/truckluck/content/GameStage.kt) | 输入分发、帧时钟、路牌 |
| [Highway.kt](app/src/main/java/com/mrniu/truckluck/content/scene/Highway.kt) | 国道、重卡及场景变换 |
| [FirstPersonView.kt](app/src/main/java/com/mrniu/truckluck/content/scene/FirstPersonView.kt) | 玩家车道、飞行轨迹与车头位置 |
| [Strings.kt](app/src/main/java/com/mrniu/truckluck/content/i18n/Strings.kt) | 中英文文案 |

TruckLuck 使用 Kotlin 和 Spatial Compose 构建，场景由程序化几何生成，无需外置模型。工程约定见 [AGENTS.md](AGENTS.md)，版本记录见 [CHANGELOG.md](CHANGELOG.md)，分发前检查见 [store/RELEASE.md](store/RELEASE.md)。

[MIT License](LICENSE)
