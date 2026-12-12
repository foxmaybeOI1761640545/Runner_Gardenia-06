# Runner Gardenia v0.1.0-p0.8.1 — P0.8.1 Stable Release

P0.8.1 现作为正式 Stable Release 发布，并设为 Latest。沿用已验证的同一 APK、版本号和原有 Tag；没有重新构建、重新签名或替换资产。真实设备测试由用户在正式发布后逐项执行。

## P0.8.1 更新内容

- 历史运动记录增加真实 GPS 轨迹可视化。
- 优先使用已经安装且完整覆盖轨迹的离线地图，不改变用户全局地图选择。
- 没有适用地图时，使用独立 Canvas 显示完整轨迹，不依赖网络。
- 保留轨迹起点、终点及暂停、恢复、GPS 中断产生的断点。
- 增加按运动累计时间显示的历史速度变化曲线，支持现有单位设置；GPS 估算速度有明确说明。
- 保留原有心率曲线、运动统计、历史列表及 GPX 保存／分享。
- 保持原有历史数据、SQLite schema43、地图、路线库与设置兼容；不新增数据库结构、定位服务或权限。

## 构建与身份

|项目|实际值|
|---|---|
|Application ID|`com.fox.runner`|
|Version Name / Full|`v0.1.0-p0.8.1`|
|Version Code|`6783`|
|产品源码与 APK 构建提交|`89d5f80b766ec53e79bd2a30212ca37ece697889`|
|PR #8 正常合并提交|`990f02dd7ae1d9b92874d6cd4780c61975ebec0d`，目标保持 `feature/p0-8-0-gpx-route-follow`|
|原 Tag|`test-p0-v0.1.0-p0.8.1`|
|原 annotated Tag 对象|`d601627673e9d8ed746f901281690d53f88f8a5d`，仍解引用至上述构建提交|
|APK 文件|`RunnerGardenia-P0-Release.apk`，3365272 bytes|
|APK SHA-256|`ae0e25be34d9aa8bc70aa8f75b9082640c6d118f0d30d2eae428ce7780027ae2`|
|固定证书 SHA-256|`E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22`|

[直接下载 APK](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.8.1/RunnerGardenia-P0-Release.apk)

## 自动化与固定签名升级验证

本次提升前重新读取 GitHub Actions 实际状态，并核对不可变 Artifact 摘要、原始 JUnit、Lint 和辅助测试收据；没有把历史结果当作新执行，也没有重新构建 APK。

|集合|Tests|Executed|Passed|Failures|Errors|Skipped|
|---|---:|---:|---:|---:|---:|---:|
|JVM|343|343|343|0|0|0|
|API35 全量|600|599|599|0|0|1|
|Python|250|250|250|0|0|0|

- 唯一原有 Skip：`TrackRecordingServiceStateMachineTest.recording_stopGPS_noop`，没有计为通过。
- API35 专项 9/9，独立执行，不重复累计到600项全量结果。
- Lint：0 Error/Fatal、1125 Warning、191 Hint；未通过屏蔽规则制造零告警。
- 四套主题 × Light/Dark 的实际截图已检查：Debug 32 张及签名升级 APK 另32张。
- 原固定 JKS Release 签名、apksigner、aapt、ZIP 完整性、alignment 与 APK 身份验证通过。
- 使用真实公开 P0.8.0 正式签名 APK，在 API35 模拟器执行 `adb install -r`，未卸载或清除应用数据。schema43、受控历史记录、GPS／心率、设置、离线地图、路线库／已选路线和 GPX 数据保留；升级后的地图、Canvas、速度、原心率及实际 GPX 导出验证通过。
- 独立 Runner 匿名公开下载验证通过；提升前又匿名下载同一 APK，大小、SHA、身份与证书一致。

[完整测试 48971744233](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48971744233) · [固定签名与覆盖升级 48976540285](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48976540285) · [独立公开下载验证 48978083581](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48978083581)

原 P0.8.0 专用工作流48977841532按P0.8.0/6782版本锁定拒绝P0.8.1，未执行Gradle/JUnit。这是原保护行为，不属于P0.8.1发布门禁失败；没有修改旧保护或测试。

## 已知验证范围限制

本版本已经通过 GitHub 自动化测试、API35 模拟器验证、固定签名构建、覆盖升级及公开下载验证。

**PHYSICAL_DEVICE_VALIDATION: PENDING_USER_TESTING**：真实手机GNSS、真实BLE心率带射频、OEM后台运行、真实系统返回手势、长时间稳定性和真实第三方GPX接收应用仍需用户亲自测试。这些硬件及真实接收应用项目尚未通过，不宣传为已完成硬件验收，也不作为本次Stable发布的前置条件。

本轮不启动P0.9，不新增功能。原20项附件保留为当时的原始构建／预发布验证证据，其中历史文件中的Pre-release/非Latest描述反映当时状态；当前正式状态以本Release页面和后续正式发布收据为准。P0.8.0 Release、旧Tag及全部历史资产不修改。

## 用户真实设备测试（正式发布后）

[中文逐项测试清单](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/blob/release/p0-8-1-stable-publication/docs/p0-8-1/device-validation/USER-DEVICE-TEST-CHECKLIST.md) · [结果记录空表](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/blob/release/p0-8-1-stable-publication/docs/p0-8-1/device-validation/DEVICE-TEST-RESULTS.md) · [已知验证范围与限制](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/blob/release/p0-8-1-stable-publication/docs/p0-8-1/device-validation/KNOWN-LIMITATIONS.md)。所有43项初始为NOT RUN；用户先做A1下载原APK，已有P0.8.0时先A2记录旧数据，再A3覆盖升级。真机状态保持PENDING_USER_TESTING，不改变本版本已正式发布的状态。
