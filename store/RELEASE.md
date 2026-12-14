# 发布检查清单

当前为开发原型。发布前逐项落实以下内容，保存与候选包对应的证据。

## 候选包

- [ ] 核对 [gradle.properties](../gradle.properties) 中的应用标识、版本名与递增版本号，更新 [CHANGELOG](../CHANGELOG.md)。
- [ ] 完成 [贡献指南](../CONTRIBUTING.md) 的测试、构建和目标头显验收。记录 PICO 系统版本、SDK 版本和实际支持的设备。
- [ ] 检查合并后的 Manifest、权限、arm64-v8a 打包及独立安装。若变更持久化、联网或跟踪数据用途，更新隐私说明并复核用户告知。
- [ ] 验证离线单机、已完成对局的本机成绩、进程重启与升级保留。确认关闭系统备份，排除成绩的云备份和设备迁移。
- [ ] 检查 `INTERNET` 权限及房间提示。双人对战限可信局域网，连接不加密。确认不会传送历史成绩或头显姿态。
- [ ] 两台头显验证同局车流、角色、胜负与平局、错误房间码、断线及返回重建。实测声音、振动和两档腾空幅度。

## 签名与自动化

发布时使用本项目独立的签名密钥，单独备份。不要提交签名文件、口令或导出的签名材料。仅在本机配置根目录的 `keystore.properties`，字段名为 `storeFile`、`storePassword`、`keyAlias`、`keyPassword`。路径相对于根目录，例如 `keystore/truckluck-release.jks`。

```bash
./gradlew :app:assembleRelease
"$ANDROID_HOME/build-tools/36.0.0/apksigner" verify --print-certs app/build/outputs/apk/release/app-release.apk
```

缺少签名配置时产生的未签名包不能分发。Debug 包仅供测试。

[Release 工作流](../.github/workflows/release.yml) 使用独立配置的 `ANDROID_KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`、`KEY_ALIAS` 和 `KEY_PASSWORD`。在普通分支上手动触发可构建签名产物。以 `v` 开头的标签会触发 GitHub Release，使用前核对标签、包版本和发布授权。

## 商店准备

- [ ] 复核[中文简介](listing.zh.md)与[英文简介](listing.en.md)。路牌 G318、G50 是场景装饰，不宣称还原真实路线或得到车辆品牌授权。
- [ ] 按提交时平台要求准备独立图标、宣传图、游戏截图、适用分级与中英文隐私声明。用实际发布包重新拍摄标题、躲避、撞飞和结算。
- [ ] 在目标设备上验证全新安装、升级及退出。候选包验收完成后再填写商店兼容范围。
