# P0.8.1 正式 Stable 发布记录

2026-12-12按用户明确新指令，先将已验证的同一个P0.8.1 Release提升为Stable／Latest，再创建用户真机测试清单。真机尚未测试不阻止本次正式发布；没有把待测硬件项目写为通过。

## 当前正式发布身份

|项目|实际值|
|---|---|
|Release|[Runner Gardenia v0.1.0-p0.8.1 — P0.8.1 Stable Release](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/tag/test-p0-v0.1.0-p0.8.1)|
|Release ID|479485326，沿用现有Release|
|Draft / Prerelease / Latest|false / false / true|
|匿名 `/releases/latest`|返回P0.8.1，ID479485326|
|Application ID|com.fox.runner|
|Version Name / Full|v0.1.0-p0.8.1|
|Version Code|6783，未重新分配|
|产品源码／APK构建|89d5f80b766ec53e79bd2a30212ca37ece697889|
|PR #8 正常合并|990f02dd7ae1d9b92874d6cd4780c61975ebec0d，原目标feature/p0-8-0-gpx-route-follow|
|开发分支冻结HEAD|8a86ae104551aa063f5bae797f09c366efc267c3|
|原Tag|test-p0-v0.1.0-p0.8.1|
|原annotated Tag对象|d601627673e9d8ed746f901281690d53f88f8a5d|
|Tag解引用|89d5f80b766ec53e79bd2a30212ca37ece697889，未移动|
|APK资产名|RunnerGardenia-P0-Release.apk，未改名|
|大小|3365272 bytes|
|APK SHA-256|ae0e25be34d9aa8bc70aa8f75b9082640c6d118f0d30d2eae428ce7780027ae2|
|固定证书 SHA-256|E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22|
|原P0.8.1资产|20项全部保留，ID／名称／大小／摘要／更新时间不变|
|原P0.8.0|Release478981825及全部19项资产保持不变|
|文档分支|release/p0-8-1-stable-publication，只有发布记录／收据／测试说明|

[原APK直接下载](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.8.1/RunnerGardenia-P0-Release.apk)

## Phase A 实际操作和验证

读取实际GitHub API状态、工作流job和源码SHA，重新核验原不可变测试Artifact的大小、SHA、所有ZIP CRC及原始JUnit／Lint／Python收据；没有重新执行或伪造一套新测试。重新读取原固定签名、API35升级和独立公开验签收据，并以刚下载的相同APK字节绑定这些密码学与升级证据。

|原工作流|当前实际状态|原始证据结果|
|---|---|---|
|[完整测试48971744233](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48971744233)|completed / success；debug-and-api35成功|JVM343/343；API35 Tests600、Executed599、Passed599、Failures0、Errors0、Skipped1；Python250/250；Lint0 Error/Fatal、1125 Warning、191 Hint|
|[固定签名／覆盖升级48976540285](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48976540285)|completed / success；signed成功|原JKS Release签名、身份、apksigner/aapt/zipalign通过；真实公开P0.8.0在API35 install-r升级到P0.8.1，未卸载／清数据；数据库及关键文件保留|
|[公开下载48978083581](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48978083581)|completed / success；publish及independent-public-verification成功|新Runner匿名下载APK，与构建字节、身份、固定签名和alignment一致|

唯一原有Skip为 `TrackRecordingServiceStateMachineTest.recording_stopGPS_noop`，没有计为通过；专项9/9单独执行，不重复累计。没有修改测试、增加Skip或屏蔽Lint告警。

原P0.8.0专用工作流48977841532因固定P0.8.0/6782身份拒绝P0.8.1，未运行Gradle/JUnit，是原保护行为；按用户本轮明确指令不作为P0.8.1门禁失败，不修改旧保护。

在上述检查全部成立后，仅PATCH同一个Release的标题、说明、draft=false、prerelease=false、make_latest=true。没有重建、重签、改APK名、上传／删除／替换资产、移动Tag、创建新Tag、改版本或改产品源码。

提升后重新通过匿名GitHub API查询正式Release和`/releases/latest`，均返回479485326，Draft=false、Prerelease=false；Latest指向P0.8.1。再次匿名HTTP200下载APK，3365272字节、SHA／ZIP／包名／版本／证书与提升前完全一致；重新提取APK证书指纹，密码学签名仍由相同字节的原成功Actions验签证据支持，不把本地提取冒充新apksigner执行。原Tag引用／对象完全不变，原20资产与P0.8.0 Release／19资产逐项对照不变。

机器收据：[stable-publication-receipt.json](stable-publication-receipt.json)；[原始自动化重新核验](automation-revalidation.json)；[资产与Tag保护](assets-preservation.json)。具体完成时间在收据`completedAt`中记录。

原20项附件保留为当时构建和预发布验证的历史证据，其Pre-release／非Latest措辞不重写。当前Stable状态以正式Release、`/releases/latest`和本次收据为准。`release-ledger.json`既有6783分配、Tag及源提交绑定沿用，不新增或改写历史分配；本次实际Stable的Tag／Commit／APK SHA／Release URL记录在上述收据中。

## Phase B：发布确认成功之后创建的手工清单

- [用户真实设备测试清单](../device-validation/USER-DEVICE-TEST-CHECKLIST.md)：43项顺序操作，每项包含目的、准备、步骤、预期、实际结果、状态、证据和失败处理。
- [设备结果记录](../device-validation/DEVICE-TEST-RESULTS.md)：全部初始NOT RUN，PASS0、FAIL0、NOT RUN43。
- [已知验证范围与限制](../device-validation/KNOWN-LIMITATIONS.md)。

Phase A机器收据完成后才创建这些文件。用户第一项是A1：从正式Release下载原APK，**暂不安装**；已有P0.8.0时先做A2记录数据，再做A3覆盖升级。不要求用户公开坐标、IMEI、序列号或蓝牙MAC，不需要Root或开发工具。

## 最终状态

- SOFTWARE_RELEASE: PUBLISHED
- AUTOMATED_VALIDATION: PASSED
- SIGNATURE_AND_UPGRADE: PASSED
- PUBLIC_DOWNLOAD: VERIFIED
- PHYSICAL_DEVICE_VALIDATION: PENDING_USER_TESTING

真实手机GNSS、BLE射频、OEM后台、真实系统手势、60分钟／可选2小时稳定性和真实第三方GPX接收应用均等待用户实际执行。Stable已经发布，硬件状态没有写成通过。本轮不合并main、不启动P0.9、不新增功能或修改正式APK。
