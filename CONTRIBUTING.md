# 参与开发

开发规则见 [AGENTS.md](AGENTS.md)，操作与玩法见 [README](README.md)。本项目使用单模块 Gradle 工程，在 Android Studio 中打开仓库根目录即可。

## 构建

优先使用 devbox。构建需要 JDK 21、Android SDK Platform 35、Build Tools 36.0.0、platform-tools。仓库带有 Gradle Wrapper。PICO Spatial BOM 与插件版本见 [版本目录](gradle/libs.versions.toml)，仓库地址见 [settings.gradle.kts](settings.gradle.kts)。首次构建需能访问依赖仓库。

在已有这些工具的 macOS 环境中可直接运行以下命令。

```bash
export JAVA_HOME="$(/usr/libexec/java_home -v 21)"
export ANDROID_HOME="$HOME/Library/Android/sdk"
export PATH="$ANDROID_HOME/platform-tools:$PATH"
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug -Ptruckluck.versionName=0.3.0-dev
```

`0.3.0-dev` 仅用于区分这次开发构建和 `v0.2.0` 候选包，命令行覆盖不会修改工程版本号。Debug 与正式签名包不能相互覆盖。

SDK 路径也可写入本机 `local.properties` 的 `sdk.dir`。不同环境不要共用其中的绝对路径。依赖已缓存时可加 `--offline`。有需要时，在配置好 JDK 和 SDK 的 devbox 中使用 `docker exec -w /workspace/MRNIU/TruckLuck devbox ./gradlew :app:assembleDebug -Ptruckluck.versionName=0.3.0-dev`。

## PICO 模拟器与设备

需要 PICO Spatial 系统镜像。先运行 `pico-cli emulator doctor` 和 `pico-cli emulator list --managed-only`，优先复用现有兼容实例。也可用 Android Studio 的 PICO 工具窗口。独立创建实例时仅执行一次 create。

```bash
AVD=TruckLuck_PICO_6_3
PICO_BUNDLE="$HOME/Library/PICO/sdk/6.3/emulator"
pico-cli emulator create --avd "$AVD" --location "$PICO_BUNDLE"
pico-cli emulator start --avd "$AVD" --location "$PICO_BUNDLE"
```

本机 6.3.1 图形版还有一条启动路径。CLI 版本匹配失败或脚本清除 AVD 路径时，可把 `AVD` 设为实际名称，在端口 5580 空闲时运行下面的命令。这种临时方式不保存应用安装与快照。当前安装没有无窗口可执行文件。

```bash
env ANDROID_AVD_HOME="$HOME/.pico/avd" \
    ANDROID_SDK_ROOT="$PICO_BUNDLE/system-images" \
    "$PICO_BUNDLE/emulator" -avd "$AVD" -read-only -no-snapshot -no-boot-anim -no-audio -port 5580
```

在另一个终端通过 `adb devices -l` 找出目标。以下示例使用本次临时端口对应的 serial。核对模拟器名称、连接状态和 `sys.boot_completed` 为 1 后再安装。真机部署改用真机 serial，跳过 `emu` 命令。

```bash
SERIAL=emulator-5580
adb -s "$SERIAL" emu avd name
adb -s "$SERIAL" get-state
adb -s "$SERIAL" shell getprop sys.boot_completed
adb -s "$SERIAL" install -r app/build/outputs/apk/debug/app-debug.apk
adb -s "$SERIAL" shell am start -W -n com.mrniu.truckluck/.platform.LaunchActivity
```

## 操作验收

| 路径 | 预期 |
| --- | --- |
| 开局后保持中道 | 从路面看见卡车正对自己驶来，被撞后第一人称视点向上、向后移动再落地，路牌显示零分，地平线不翻滚 |
| 重开后在首车抵达前点左箭头 | 视点回到中道起点再切到左道，首车位于自己右侧，提前躲过得一分，能看到后续车流 |
| 摇杆横推并保持，再回中横推 | 每次只移动一条道，最外侧不越界 |
| 游戏中、飞行中、结算时点返回或按 B / Y | 回到标题，再次返回退出 |
| 切换系统语言 | 应用名称、路牌、选项、房间和结算页使用同一语言 |
| 默认无尽，首车在 2.65 秒前后分别换道 | 提前躲得 1 分。最后 350 ms 才躲得 2 分，连击倍率最多 5 倍 |
| 轻松、固定重卡、闯关第一关 | 六波依次站在右、右、中、右、中、左道。提前换道得 9 分，下一关从 0 分、第 1/8 波开始 |
| 轻松、固定重卡、第三关 | 第 2 波左右两道同时来车，第 5 波从中道向左变道，检查转向灯、路牌、车头与判定一致 |
| 极限、固定轿车，观察第 3 波 | 第 3 波成为首车时仍在原车道。轻松、标准、困难分别再等 320、160、0 毫秒开始横移，横移持续 600 毫秒。极限模式只看车灯，不显示路牌方向 |
| 选择超宽车 | 首车占左、中道，只有右道安全。下一波仍有可达的安全车道 |
| 限时、轻松、固定重卡，全程保持中道 | 撞车后继续计时，60 秒截止时完成当前飞行再结算，得分不低于 0 |
| 标准难度、混合车型、大运 | 不换道时首车撞飞 6 米，得 60 分。开启减弱腾空只缩小视点移动，不改变分数 |
| 极限，暂停再继续 | 不显示车道提示，暂停时不走时、不响应换道。重开回中道起点 |
| 切换路段、车型和角色 | 所选项与场景一致，人物预览全身，开始单机后回到第一人称 |
| 在雪山、上海和太平洋的预览页切换画风，再选车和角色 | 道路、车辆和角色使用同一画风，切回后无残留实体，转向灯方向与车道提示一致 |
| 标准难度、大运、固定东风重卡，国道与月球各保持中道 | 碎片在国道落地回弹，在月球下落更慢。两次均飞行 6 米、得 60 分。打开减弱腾空后无碎片或火花，得分保持相同 |
| 结算后关闭进程再打开，另一次中途返回 | 已完成对局的最高分和统计保留，中途退出未计入总局数 |

模拟器注入 `KEYCODE_BACK` 时，Stage 可能会拦截事件。请分别验证路牌、实体手柄和系统回调。检查进入 Full Stage 时，可在日志中查找 `TruckLuckStage`、`stageStyle=3` 和 `immersion=100`。Spatial 画面使用专用截图工具，普通 `adb screencap` 可能拿不到独立合成层。示例命令如下。

```bash
pico-cli capture screenshot --device "$SERIAL" --spatial --size 1600x900 --out captures/round.png
```

使用前在本机建好 `captures/` 目录。模拟器截图只说明该视角下的画面。真机还要检查两眼融合、坐姿与站姿眼高、摇杆响应、转头跟踪，以及换道和腾空落地时的舒适度。提交问题附设备型号、系统与应用版本、动作顺序、期望和实际行为。日志中移除个人信息。

## 双人复现

两台头显按 [README 双人步骤](README.md#局域网双人对战) 连接同一可信局域网。房主监听 TCP 41786，客机输入房主私网 IPv4 和四位房间码。双方须运行同一版本，使用不同角色便于辨认。房主可选夜路，客机选国道，入局后应同时看到夜路和对方的角色。

开发版使用协议 3，连接 0.2.0（协议 2）时在开局前断开。房主按帧发送判定前的双方车道、经过毫秒和末帧标志。客机按 TCP 顺序回复一次输入或零。房主最多允许 10 帧等待回复，队列满后暂停推进，恢复时不追算阻塞期间的时间。已连接时连续 5 秒读不到下一次响应会断局。等待首位玩家加入没有倒计时。

客机主线程确认末帧与本地结算一致后回复，房主收到回复后发回结算确认。各端只在本地回合和本端通信都正常结束后保存一次。连接在最后一次确认传送期间中断时，两台设备不能保证同时落盘。

- 混合车型下客机向左，房主不动。首车命中房主，客机胜利得 1 分，房主落败得 0 分。交换操作再试一次。
- 双方都不动，首车后同时平局。双方都躲过时检查后续车道和分数同步。
- 房主选写实、月球、东风和 Claude，客机选二次元、国道和咕咕嘎嘎。双方应看到月球与东风重卡，各自保留画风，能看到对方选的角色。
- 测试错误房间码、建房后返回、主动离开和中断连接。断局不写入成绩，双方可重新建房或加入。
- 确认退出后没有遗留监听连接，单机在无网络时可玩。

两台只有回环网卡的模拟器可使用 ADB 转发验证应用层。用两个独立端口启动临时实例，核对名称和启动状态，分别安装同一 APK。以下示例中房主和客机均为模拟器。确认目标没有同端口的既有转发，再运行以下命令。

```bash
HOST=emulator-5580
GUEST=emulator-5582
PORT=$(adb -s "$HOST" forward tcp:0 tcp:41786)
adb -s "$GUEST" reverse --no-rebind tcp:41786 "tcp:$PORT"
```

在房主上创建房间，客机输入 `127.0.0.1` 和房主显示的房间码。测试结束移除本次转发。

```bash
adb -s "$GUEST" reverse --remove tcp:41786
adb -s "$HOST" forward --remove "tcp:$PORT"
```

转发只能验证双端应用行为。Wi-Fi 下设备间的可达性、实际延迟、设备休眠、发热及网络切换要用两台真机单独验证。使用 `-no-audio` 的模拟器无法验证声音。

## 工程习惯

- 仓库内按 [EditorConfig](.editorconfig) 编辑。分支用 `feat/`、`fix/`、`docs/`、`chore/`。
- 新克隆执行 `git config --local commit.template .gitmessage`。用中文 Conventional Commits，例如 `feat(core): 增加连续避让计分`。每个提交用 `git commit -s` 附 DCO 签署，一次提交只做一件事。
- 变更规则时同步对应的纯 Kotlin 测试。PR 记录实际执行的检查及未覆盖项，遵守 [行为准则](CODE_OF_CONDUCT.md)。
- CI 在主分支、PR 或手动触发时跑单测、Lint 和 Debug 构建。发布签名与商店资料见 [发布清单](store/RELEASE.md)。

## 本地资料

PICO SDK 6.3 的本地资料目录下有 `documentation/`、`api-reference/` 和 `sample-snippets/`。原生 API 还可查 Gradle 缓存中对应版本的 sources JAR。需要 PICO 的本地 AI 工具集成时，可在本仓库独立执行 `pico-cli project configure`，按当前环境选择工具。构建本身无需旧工程的插件文件。
