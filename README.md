# 大运临头 · TruckLuck

**国道上，走大运靠躲。**

你站在 G318 国道的中间车道，一辆红色重卡迎面驶来。第一辆车三秒后抵达，往左或往右躲过就得一分。之后每辆车随机选道，车速逐步提高。慢了一步，你会被撞得向后腾空，落地结算。

这是面向 PICO Space Pro 的单人第一人称 VR 原型。头显控制观察方向，摇杆或路牌控制换道。坐着或站在原地即可操作。撞飞时视点会向上和向后移动，画面不强制翻滚。

## 操作

| 操作 | 效果 |
| --- | --- |
| A / X 或点选路牌按钮 | 开局、结算后重玩 |
| 任一摇杆横推或点选路牌上的左右箭头 | 向左或向右换一条道，摇杆回中再推可继续换道 |
| B / Y 或路牌上的返回、退出 | 回标题，在标题退出 |

路牌上的红色标记表示来车车道。车头抵达判定线时，和来车处在同一车道就会被撞。分数只保留在本局内。

## 后续计划

以下功能尚未实现。

- [ ] **场景选择**。开局前预览并选择国道路段。
- [ ] **车型选择**。选择迎面驶来的车辆，预览外观并说明车型对玩法的影响。
- [ ] **人物模型选择**。提供角色预览，让玩家选择自己的形象，游玩时保持第一人称。
- [ ] **多人游戏**。支持多人加入同一局，同步来车、玩家位置、碰撞与结算，并展示其他玩家选择的模型。

## 运行

使用 JDK 21、Android SDK 35 和 Build Tools 36.0.0。在 Android Studio 打开本目录，或从仓库根目录运行以下命令。

```bash
./gradlew :app:assembleDebug
```

生成的安装包位于 `app/build/outputs/apk/debug/app-debug.apk`。目标为 PICO Spatial SDK 6.3 系列、arm64-v8a 的 Full Stage，包名 `com.mrniu.truckluck`。模拟器与真机部署见 [贡献指南](CONTRIBUTING.md)。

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
