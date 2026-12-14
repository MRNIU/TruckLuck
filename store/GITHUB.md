# TruckLuck 发布签名与 GitHub Actions

本机可以独立构建正式包。仅在决定让 GitHub Actions 代签时，才需要将本项目的以下四项配置为 **Repository secrets**。上传后，GitHub 工作流可使用正式签名材料，密钥就不再仅保留在本机。

## 准备清单

[MRNIU/TruckLuck → Settings → Secrets and variables → Actions](https://github.com/MRNIU/TruckLuck/settings/secrets/actions) → New repository secret。使用 Secrets，勿填入 Variables、Deploy keys、仓库文件或 Issue。

| Secret 名称 | 本机值来源 | 填写注意 |
| --- | --- | --- |
| `ANDROID_KEYSTORE_BASE64` | `keystore/ANDROID_KEYSTORE_BASE64.txt` | 整个 `keystore/truckluck-release.jks` 的单行 Base64，去掉换行。不要填文件名、证书或指纹 |
| `KEYSTORE_PASSWORD` | 根目录 `keystore.properties` 的 `storePassword` | 仅取等号后的值 |
| `KEY_ALIAS` | 同文件的 `keyAlias` | `truckluck`，区分大小写 |
| `KEY_PASSWORD` | 同文件的 `keyPassword` | 仅取等号后的值。与库口令相同也要单独配置 |

2026-12-14 核对时本机四项齐备，远端仓库级四项均未设置。本次只备料，未上传。不要把任何其他项目的签名移到本仓库。

- 正式密钥库采用 PKCS12，RSA 4096，有效期 10000 天。后续更新使用同一证书，指纹见[发布清单](RELEASE.md)。
- Base64 可以还原密钥库，按私钥同级保护。目录权限仅限本人，配置与导出文件权限为 0600。不要把口令和密钥库一起发出。备份需覆盖密钥库及口令的独立保管和恢复验证，本机副本无法防止整机丢失。
- [普通 CI](../.github/workflows/ci.yml) 不使用上述密钥。[发布工作流](../.github/workflows/release.yml) 使用内置的 GitHub 令牌与 `contents: write` 生成 GitHub Release。无需额外 PAT、SSH 私钥、PICO API Key 或自定义 `GITHUB_TOKEN`。工作流不向 PICO 提审。

## 在本机核对

如果本地导出文件缺失，可在仓库根目录用以下命令从原密钥库生成。命令仅创建新文件，拒绝覆盖已有文件，不会输出密钥内容。

```bash
(
  set -euo pipefail
  set -C
  umask 077
  test -s keystore/truckluck-release.jks
  base64 < keystore/truckluck-release.jks | tr -d '\r\n' > keystore/ANDROID_KEYSTORE_BASE64.txt
)
```

使用[GitHub CLI](https://cli.github.com/manual/gh_secret_list)只查看仓库已配置的名称。名称存在不能证明口令、密钥或证书正确。

```bash
gh secret list --repo MRNIU/TruckLuck --json name --jq '.[].name'
```

## 触发边界

1. 配置前先确认允许将正式密钥交给 GitHub，复核可信分支中的工作流和执行权限。只在本机签名时跳过远端配置。
2. 如已启用远端签名，选择可信普通分支手动运行 Release APK，版本覆盖留空。分支运行只上传 `truckluck-release-apk`，保留 30 天。下载后核对包名、版本、证书与本机记录。
3. 推送 `v*` 标签会触发发布工作流，手动选择版本标签也可能创建 GitHub Release。标签名须与应用版本一致。未准备公开发布时不要推送标签。

参考 [GitHub Actions 使用 Secrets](https://docs.github.com/en/actions/how-tos/write-workflows/choose-what-workflows-do/use-secrets)。
