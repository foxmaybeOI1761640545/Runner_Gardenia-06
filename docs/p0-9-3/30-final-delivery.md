# Runner Gardenia · P0.9.3 交付

**自动化回归通过，真机与正式签名待验收。** 版本 v0.1.0-p0.9.3（6787），[草稿 PR #12](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/pull/12)，[受测产品提交](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/commit/a566a8e82eb4922bc59c4765149eeaa7a0c3e289) `a566a8e82eb4922bc59c4765149eeaa7a0c3e289`， [Actions 50350986824](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/50350986824)，Asia/Singapore。APK 与 XML 都来自同一产品提交。此后的证据提交仅更新文档。

## 下载与校验

| 下载原文件 | 包名 | 字节数 | 状态 |
|---|---|---:|---|
| [Diagnostic APK](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/50350986824/artifacts/17250064474) | com.fox.runner.diagnostic | 14,775,268 | Android 调试证书，含 GNSS Diagnostics 和 Offline Routing Lab |
| [Debug APK](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/50350986824/artifacts/17250588177) | com.fox.runner.debug | 14,762,376 | Android 调试证书 |
| [Release Candidate APK](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/50350986824/artifacts/17252320478) | com.fox.runner | 3,476,349 | unsigned，不可直接安装 |

GitHub Actions 可能要求登录。三份独立文件无需解压，当前到期时间为 2027-03-18T17:35:12Z。诊断包面向 Android 8.0 及以上，数据与正式包隔离。旧诊断包签名不同，请使用没有旧诊断包的测试设备或独立用户环境，保留旧数据。

[SHA256SUMS.txt](SHA256SUMS.txt) · [build-manifest.json](build-manifest.json) · [version-audit.json](version-audit.json) · [CI 构建与日志归档](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/50350986824/artifacts/17251750866) · [原始 JUnit 和 Lint](evidence/raw-JUnit-and-lint.zip)

独立下载各文件和 CI 大包，比较 GitHub 的 SHA-256、CI 原始清单和各 APK 字节。通过 zipalign、aapt、调试签名 apksigner 及 [独立只读检查](evidence/verify-apks.py)复核 ZIP、清单、网络权限、实验入口和 v2 签名证书。候选包未签名。命令在三份 APK 与校验文件所在目录运行。

```sh
sha256sum --check SHA256SUMS.txt
python3 verify-apks.py .
```

诊断包 SHA-256 为 `72583982d6748dda6f6514b6826fefa4d205abd6cb4cbc68582c1ccadf736d98`。调试证书 SHA-256 为 `3393da51ddf7639516ca67f701fc8d734cd0b874904fc833238754572af0d532`，与旧诊断版 `60398e50807af28f6bb5040727a367618db6810ae10c4ddf6c5931ecbfd5c6fc` 不同。正式签名须另行批准，预计证书为 `E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22`。

## 结论与复核路径

* JUnit XML 共 1353 项，实际执行 1352 项，全部通过，0 失败，0 错误，保留 1 个既有跳过。 [用例及 Lint](09-automated-test-results.md)包含 30 个指定用例和回归失败修复经过。两个变体均无 Lint Error 或 Fatal，仍有警告和提示。
* [基线](00-baseline-audit.md)与[根因](01-root-cause-analysis.md)记录了 PR 和编号核验。P0.9.2 为内部测试版本，6786 保留。没有修改 #11、合并、打标签、正式签名或公开发布。
* [真实 GPX](02-real-gpx-analysis.md)的 8799 个已保存点按 15 个原始段回放，缺失点不补造。[速度阈值](03-gps-filter-audit.md)的独立驾驶模拟 22 档均为 60/60。另见[驾驶模式](04-driving-mode-design.md)及[卫星诊断](05-gnss-diagnostics.md)。
* [结束故障注入](06-recording-state-repair.md)复现旧版状态冲突。[导出](07-gpx-export-repair.md)包含即时分享保存、ZIP、取消、重启和保护验证。未从录屏臆测具体设备异常。
* [道路矩阵](08-offline-routing-repair.md)使用公开真实地图样本。本地 432 组中 378 组成功，54 组单候选失败按原样保留。独立 PBF 的原始节点图可连通。用户精确失败路线尚未复现。
* [真机与原位升级清单](10-device-validation.md)均保留 NEEDS_DEVICE_VALIDATION，正式升级首选 6785 → 6787。参阅[从 P0.9.1 起的用户更新](11-release-notes.md)。
