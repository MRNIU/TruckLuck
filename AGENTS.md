# TruckLuck 工程约定

《大运临头》是一款面向 PICO Space Pro 的第一人称 VR 街机游戏。玩家从自己的视点观察国道并躲避来车。当前为单人原型，玩法与[后续计划](README.md#后续计划)写在 README，构建、运行与提交见 [CONTRIBUTING](CONTRIBUTING.md)。

## 工程边界

- TruckLuck 采用单模块 `:app`、Kotlin、Spatial Compose 与 PICO Spatial SDK 6.3。`SpatialApplication.onCreate()` 调用 `launch(::mainApp)`，再由 `DefaultStage`、`PicoTheme` 进入 `GameStage`。Manifest 使用 `TruckLuckStage` 和 Full 样式 3。
- 包名与 namespace 统一为 `com.mrniu.truckluck`。改变包名、签名方案、窗口形态、SDK 版本或增加第三方依赖前，先说明影响并确认范围。扩展模块要有具体调用者。
- 版本目录为 `gradle/libs.versions.toml`，应用标识与版本在 `gradle.properties`。保留 Spatial Compose 的依赖排除项。Gradle Wrapper 由 Gradle 更新，禁止手改生成文件。
- 新 Kotlin 文件首行写 `// Copyright The TruckLuck Contributors`，XML 用对应注释。改编文件保留原版权行。工程决策、玩家说明和构建步骤分别写入本文件、README 和 CONTRIBUTING，沿用根目录文档布局。
- 本机优先用 devbox。Android Studio、PICO 模拟器及设备工具使用具备对应 SDK 的环境。需要安装依赖时在 devbox 内完成。

## 代码与数据流

以下目录相对 `app/src/main/java/com/mrniu/truckluck/`。

| 目录 | 责任 |
| --- | --- |
| `platform/` | Android 生命周期、进程入口、系统返回 |
| `core/` | 纯 Kotlin 的回合、计时与判定。不得引入 Android、Compose 或 PICO 类型 |
| `content/input/` | 采样转为 Command，处理按键边沿和摇杆回中 |
| `content/` | GameStage 在主线程消费命令，推进 Round，更新空间实体与计分牌 |
| `content/scene/` | 根据回合状态摆放模型，管理 ECS 资源 |
| `content/i18n/` | UI 文案，系统语言 zh 用中文，其余用英文。应用名称同步两份 strings.xml |

### 玩法约定

- `Round` 是回合状态的唯一写入者。车道从左到右为 -1、0、1。标题启动与重玩都重置玩家车道、分数、时钟和首车位置。
- 车头抵达时同道触发一次撞飞，异道计一分并生成下一辆。一次时间推进跨越边界时把余量计入下一阶段。来车速度由 `Round` 计算，渲染使用同一进度。
- 控制器线程只投递命令。一次横推只换一条道，两手回中才可再触发。路牌箭头每次点击发送相同的换道命令。同时按键优先返回。B/Y 直接读控制器状态，另保留系统返回回调。
- 全程第一人称。玩家站位是车道判定的参照，眼高和朝向来自头显。换道和撞飞由 `firstPersonView` 计算位置，公路和重卡一起反向平移，路牌保持独立。禁止强制翻滚、改写头显姿态或要求玩家在现实中跑跳。
- 飞行期间锁定换道与重开，返回仍有效。落地后保留后退距离，回标题或重开时恢复起点。
- 按帧时钟计算经过时间。原型对长帧作上限处理，避免恢复时回放整个后台时段。成绩只在内存中保存，默认离线，关闭系统备份。

### PICO 实践

- Full Stage 原点在脚下，前方是负 Z，场景按米布置。路牌用 `attachmentPanelComponent`，以 dp 明确尺寸。面板裁切、远近遮挡和双眼可读性要在目标设备观察。
- SDK 6.3 的本地示例和 API 参考通常位于 `~/Library/PICO/sdk/6.3/agent-vault/spatial/`。不要拷贝 SDK 本地知识库、插件缓存或机器绑定信息到仓库。
- 共用网格与材质，逐帧更新变换。退出时移除监听、停止 provider、销毁实体，再释放自持材质及网格。遵循 SDK 的资源所有权约定。

## 验收与交付

1. 改规则先列出能复现的输入和期望，覆盖命中、躲过、边界和重开。纯逻辑测试放在同包的 `app/src/test/java/`。随机选择用固定种子验证。
2. 对应的 JVM 测试、Lint、Debug 构建和设备流程见贡献指南。涉及画面、输入或舒适性的结论须注明设备、版本、执行步骤和未验证项。安装成功只证明包可安装。
3. 使用中文 Conventional Commits 与 `git commit -s`，一次提交只做一件事。实现和独立文档分开提交。版本或发布行为改变时同步 CHANGELOG 和发布清单。
4. 不提交本地路径、密钥、签名配置、设备绑定、IDE 缓存、插件生成文件或构建产物。禁止沿用其他应用的签名材料、商店链接与验收记录。
