# 《大运临头》PICO 商店登记表

适用版本 0.2.0（2） · 2026-12-14 整理 · 本地候选，尚未提交。先在开发者后台查找现有组织和包名，已有条目就沿用其应用 ID。本文没有登记凭证或个人信息。

## 一、账号与发行主体

在 [PICO 开发者平台](https://developer.picoxr.com/zh/distribute/) 核对[账号、组织和应用](https://developer.picoxr.com/zh/document/unity/create-a-developer-account-organization-and-app/)。账号认证资料只在平台或受控的私有渠道填写。

| 后台字段 | 已知内容或需补齐的资料 |
| --- | --- |
| 开发者类型和地区 | 待确认个人或企业、账号地区、拟发行市场。双语素材不代表已选定市场 |
| 组织、开发者和发行商 | 选用有权发行本作的已认证组织，核对展示名、主体全称和应用管理权限。项目维护者为 The TruckLuck Contributors，不能直接据此填写法定主体 |
| 认证信息 | 按后台要求提供联系人、手机、邮箱、身份资料，企业按需提供执照、统一社会信用代码及授权材料。不要把证件放入仓库或素材包 |
| 应用与组织 ID | 待后台确认或创建后取得。Android 包名、签名指纹都不能代替平台分配的 ID |
| 公开支持 | [MRNIU/TruckLuck Issues](https://github.com/MRNIU/TruckLuck/issues)。如表单单列客服、隐私或审核邮箱，需提供可收信的地址。勿用 Git 提交邮箱代填 |
| 发行选项 | 地区、售价、上线日期、审核通过后手动或自动上线均待发行方决定。无内购不代表已确定售价。按实际选择核对协议、结算和税务资料 |

## 二、创建应用与提交版本

| 字段 | 填写值 |
| --- | --- |
| 简体中文名 / 英文名 | 大运临头 / TruckLuck |
| 应用类别 | 游戏。建议子类为街机、休闲或反应类，以后台可选项为准 |
| 开发方式 / 运行形态 | Native Android（Kotlin），PICO Spatial SDK 6.3.4，Spatial Compose，Full Stage，全沉浸第一人称 |
| 目标设备 | PICO Space Pro，arm64-v8a，minSdk 35，targetSdk 35。仅模拟器验证，兼容机型待真机确认 |
| 包名 | `com.mrniu.truckluck` |
| 启动 Activity | `com.mrniu.truckluck.platform.LaunchActivity` |
| 版本名 / 版本号 | `0.2.0` / `2` |
| 上传安装包 | `TruckLuck-0.2.0-release.apk`，28,350,767 字节，已正式签名。安装包单独提供 |
| 证书 SHA-256 | `05:0B:4D:35:DB:55:60:28:A8:C4:5C:53:E1:F3:52:FF:9F:F3:BD:FD:C0:D4:2A:84:17:D1:75:59:BA:CE:53:11` |
| 语言 | 中文、英文。UI 跟随系统语言，非中文回退为英文 |
| 操作与空间 | 坐姿或原地站姿，手柄摇杆、按键和路牌点击。无需在现实中跑跳。未验证纯手势操作 |
| 玩家人数与联网 | 单人可离线，双人需两台头显和同一可信局域网。无公网匹配、账号登录、聊天或排行榜上传 |
| 商业化和内容 | 无广告、内购、订阅、抽奖、用户创作内容。名称中的“大运”指游戏玩法，无真钱投注或奖品 |
| 建议关键词 | 大运临头、街机、躲避、反应、重卡、局域网双人 / TruckLuck, arcade, dodge, reflexes, trucks, LAN duel |

应用名称、一句话介绍、版本介绍、完整简介分别复制[中文稿](listing.zh.md)或[英文稿](listing.en.md)各小节正文。模块名称、介绍、截图、隐私政策使用同一种语言。画面中的道路编号仅作装饰。

## 三、隐私、权限与数据说明

以下地址指向公开仓库的 main 分支。提审前分别用未登录窗口检查可访问性和适用版本，再填入后台。若平台要求独立网页，先部署合规页面并替换链接。

| 语言 | 本地稿 | 候选 URL |
| --- | --- | --- |
| 中文 | [隐私说明](privacy.zh.md) | `https://github.com/MRNIU/TruckLuck/blob/main/store/privacy.zh.md` |
| English | [Privacy notice](privacy.en.md) | `https://github.com/MRNIU/TruckLuck/blob/main/store/privacy.en.md` |

| 项目 | 用途及范围 |
| --- | --- |
| `android.permission.INTERNET` | 创建或加入双人房间时连接对方，房主监听 TCP 41786。双方可见对端地址。四位码、角色、对局配置、种子、输入、判定帧和结算确认以明文传输。退出即关闭 |
| `com.mrniu.truckluck.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | AndroidX 合并的应用私有签名级权限，保护动态广播接收器 |
| 本机存储 | 每模式最高分和累计成绩留在应用私有目录。关闭备份和设备迁移。清除数据或卸载可删除，不上传历史成绩 |
| 系统视点和手柄 | PICO Spatial SDK 用于空间画面、控制器和交互。游戏不保存原始姿态或手柄样本到成绩，不发送给对手 |
| SDK 与素材 | 主要组件为 PICO Spatial SDK、AndroidX 与 Compose。核对平台 SDK 的数据说明与目标地区表单。保留本项目模型、音效、图标、字体及宣传图的来源和许可资料 |

## 四、分地区补件与分级问卷

按 [PICO 发布前准备](https://developer.picoxr.com/document/distribute/app-publish-prepare/)与[首次提交指南](https://developer.picoxr.com/document/distribute/app-publish-first-version/)逐项核对，平台规则和具体表单可能调整。

| 发行范围 | 待核对和准备 |
| --- | --- |
| 中国大陆 | 软件著作权或平台认可的版权证明、APP 备案号及备案主体、发行授权链。核实本作发行方式对应的游戏审批或版号材料、实名与防沉迷、适龄提示等要求。当前版本没有账号或内购，不能据此判定豁免。参见[大陆内容审核](https://developer.picoxr.com/document/distribute/content-review-for-mainland-china/) |
| 全球商店 | 确定国家或地区、当地支持渠道及隐私页面，准备 IARC 联系邮箱、问卷与证书 ID（如已有），按实际区域补齐资料 |
| 所有地区 | 审核主体、公开隐私页、素材权利、分级及设备兼容范围未确认。年龄档由平台问卷结果确定 |

**分级事实**　街机风格公路交通碰撞。第一人称可被车辆撞飞，大运模式允许主动选择碰撞，双人能看到对手被撞。含视点升降、后移、火花、声音和振动，无血腥或肢解。可减弱腾空并关闭音效及振动。支持同一局域网的两人直接对战，无文字语音聊天、陌生人匹配、付费或广告。请如实申报多人互动与模拟碰撞。

## 五、可复制的审核说明

### 中文

无需账号。默认无尽模式点击“开局”或按 A/X，首车从中道驶来，向左或向右推一次摇杆即可躲避。B/Y 返回标题。通过“模式”选择“大运”，保持中道，落地后查看飞行距离与得分。“设置”可开启减弱腾空。

双人可选。两台同版本头显连接同一个允许设备互访的可信局域网，分别选择“模式 → 双人 → 返回 → 双人房间”。房主创建房间，另一台选加入，输入房主的局域网 IPv4 地址和本次显示的四位码。自动开局后房主不动，客机向左躲开，客机获胜。退出可返回标题。无需固定测试账号或预设房间码。

### English

No account is required. Select Play or press A/X in Endless. Flick either stick left or right to avoid the first truck in the center lane. Press B/Y to go back. Choose Launch under Mode and stay in the center to see the flight and score. Gentle flight is available in Settings.

For an optional duel, use two headsets with the same app version on a trusted LAN that allows direct connections. On both devices, choose Mode → Duel → Back → LAN room. Select Host on one device and Join on the other. Enter the host's local IPv4 address and the four-digit PIN shown for this room. The match starts automatically. Leave the host in the center and move the guest left to win as the guest. No fixed PIN or test account is needed.
