# P0.8.1 — History Visualization

当前状态更新：P0.8.1 已按用户明确新指令提升为 **Stable / Latest**，沿用同一Release479485326、Tag和原APK，20资产未变。[正式发布记录](stable-release/STABLE-PUBLICATION.md) · [用户真机测试清单](device-validation/USER-DEVICE-TEST-CHECKLIST.md) · [结果空表](device-validation/DEVICE-TEST-RESULTS.md)。真实设备验证为 **PENDING_USER_TESTING**。以下原交付段落保留当时Pre-release历史，不代表当前正式状态。

P0.8.1 最终交付已完成：`v0.1.0-p0.8.1 / 6783`，固定JKS签名，公开正式P0.8.0实际install-r升级，原目标PR #8普通合并，独立Tag和非Latest [GitHub Pre-release](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/tag/test-p0-v0.1.0-p0.8.1)，独立Runner及交付端两次匿名下载验证通过。产品源码/构建/Tag为 `89d5f80b766ec53e79bd2a30212ca37ece697889`，合并为 `990f02dd7ae1d9b92874d6cd4780c61975ebec0d`。完整身份、文件清单、真实测试、失败历史和签名升级收据见 [最终交付报告](30-final-delivery.md)。

本轮最终测试：JVM343/343，API35 599通过/1原Skip，专项9/9独立执行不重复累计，Python250/250（原231+19发布保护/驱动回归），Lint0 Error/Fatal、1125 Warning、191 Hint；Debug32图及升级后的实际签名APK另32图均实际检查八主题通过。APK3365272字节，SHA-256 `ae0e25be34d9aa8bc70aa8f75b9082640c6d118f0d30d2eae428ce7780027ae2`。原P080专用工作流合并后按6782身份拒绝P081，保留真实失败、未执行JUnit，不计为通过；独立P081必要门禁全部通过，原保护不变。

`NEEDS_DEVICE_VALIDATION`：真实GNSS、BLE心率带射频、OEM后台、真实手机返回手势、长期稳定性及真实接收应用。全部设备证据为API35模拟器/受控数据。本版本开发冻结，不启动P0.9或增加功能。本地CLI附件上传接口401后，采用独立 `delivery/p0-8-1-final-evidence` 报告传输分支，只追加固定报告附件，不改原APK/Tag/密钥；开发分支在8a86ae10冻结，最终报告HEAD单独绑定。以下保留开发阶段原始验收记录，不将旧结果冒充本轮执行。

- 指定基线：`c14512c1f13b12a884923007a45c87a8214e31c6`，不是旧 main。
- 验证源码：`3caa61e0a3280b91d45c02962b6b4868e0dbb839`。
- 开发分支：`feature/p0-8-1-history-visualization`；[已正常合并 PR #8](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/pull/8)，原目标保持 `feature/p0-8-0-gpx-route-follow`。
- [完整 CI 48944309674](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48944309674)，attempt 1，实际成功。
- 开始时原 checkout 为干净的 `work` / `9b5d7b0`，不含 P0。创建独立 worktree，从指定提交开发；原 checkout 保持干净。稀疏检出仅减少历史证据下载，完整原 Git 树和交付历史未删除。
- 374 个原测试与受保护业务文件逐字节校验通过。GPS/BLE/录制服务、生命周期、数据库 schema43、WorkoutRepository 语义、GPX、P0Navigation、路线库/跟随、权限、依赖、版本配置、JKS 均未改动。

## 功能范围与复用

只新增历史运动轨迹和速度曲线。保留列表结构、原统计文本、原心率图表及统计、GPX 保存/分享和原确认删除流程。页面在原统计之后插入约 250dp 轨迹区域与 200dp 速度区域，原心率图表和操作继续位于后方。

复用 `WorkoutRepository.forEachPoint()` / `TrackPointIterator`、`TrackStatisticsUpdater`、`ChartPoint` / `ChartView` / `UnitSystem`、`OfflineMapRepository` / `OfflineMapView`、`RouteGeometry` / `MapRouteSegments` / `MapViewport`。新增展示模型不写回运动数据，也不重算替换已保存统计。测试夹具使用原统计器保存非零的合成统计，供实际布局及统计不变性检查；这不是生产统计逻辑修改。

`ChartView.setSpeedOnly()` 仅启用速度，固定累计时间横轴，禁用配速、心率、海拔等系列；缺失标记在此模式断线。`ChartValueSeries.setColor()` 仅由该速度专用配置调用，复用已有 `gardeniaChart` 调色机制以保证暗色标签可读。原构造器、实时图表配色及心率绘图逻辑保留。

## 地图选择与独立轨迹

后台遍历保存的 GPS 点，先累计全部有效原始点的经纬度包络及 zoom14 去重瓦片，再进行显示降采样。先尝试用户当前地图，再按安装顺序尝试其他地图；不调用 `select()`，不写全局选择。

每个候选只打开一次 MapFile：检查能正常打开、包络完整包含轨迹、`supportsTile()`，并逐一读取去重采样瓦片，要求实际 ways/POIs 非空。成功后将同一已打开句柄交给渲染器，不再重新打开；未选中、损坏、缺失、读取异常或过期句柄关闭。原 100MB 地图夹具继续由既有校验流程仅供应测试 APK，产品 APK 不含 `.map`。

已实际查看 Mapsforge **0.25.0 官方 sources JAR**：`supportsTile()` 只检查边界相交和 zoom；`readMapData()` 的 I/O 异常可返回 null，部分块解析错误也可产生非 null 的空结果；该版本不再设置 `isWater` 标志。因此文件存在、supportsTile 为真、返回非 null 都不能单独证明可用。实现对空瓦片保守回退。最多探测 4096 个不同 zoom14 瓦片；超预算或极区不能可靠确认时也回退。

无适用地图时使用真正的 `HistoryRouteView` Canvas 视图：真实坐标、RouteGeometry 投影和有界降采样、主题强调色线芯及对比描边、绿色起点和橙色终点。终点采用方形/不同尺寸标记，重合端点仍可辨。不会加载空 OfflineMapView 冒充轨迹图，也不伪造道路、建筑、底图或网络数据。

有地图时沿用现有 Mapsforge 风格、缩放、移动和自动轨迹范围；只绑定已保存轨迹与起终点，不绑定当前位置。此功能没有定位请求、额外权限、新录制服务或运动状态命令。端点坐标、单点和断点有无障碍说明；单点只显示位置；无 GPS 明确显示“此运动记录没有可用的 GPS 轨迹”，其他统计继续显示。

## 数据准确性与速度来源

保留手动/自动开始、暂停/恢复、IDLE、15 秒 GPS 中断及无效坐标的断点语义。旧 `SENSORPOINT` 可以贡献保存的 BLE 速度，但不提供 GPS 几何、不延长 GPS 连续性，与 RoutePreviewModel 一致。多个不相关跳点不能重置可信 GPS 锚点。日期变更线使用 RouteGeometry 短经差投影，地图线段使用 MapRouteSegments 接缝保护。

速度优先读取保存的 `position().speed()`；当前 schema/采集路径已将 GPS/BLE 速度归一在同一字段，历史无法恢复二者同时采样时的原始来源优先级，不虚构来源。无 GPS 的室内 BLE 速度可以显示。

仅在原始速度缺失、两个有效 GPS 点属于同一连续段、0 < dt <= 15 秒、通过与当前 GpsMotionFilter 一致的 20m/s + 8m/有界精度跳点包络时，计算距离/时间速度；估算结果同样限制在可靠范围。不会跨暂停、IDLE、GPS 缺口或跳点推算，也不对长期缺失插值。可见说明及无障碍描述均注明包含 GPS 估算速度；没有可靠值显示“暂无速度数据”。

累计时钟使用 TrackStatisticsUpdater，以仅含时间/段类型的副本输入，不更新已保存距离、心率或统计；暂停期间样本不计入。Worker 使用现有 Speed/UnitSystem 换算 km/h、mph 等既有单位，页面恢复/重建会刷新。时间顺序的桶极小/极大值、端点及遗漏断点标记保留明显变化和峰值；最多 2000 个速度样本（断线 ChartPoint 空标记额外最多 2000）。轨迹使用既有 RouteGeometry 预算，最终最多约 4000 点。

## 线程和资源生命周期

沿用 P0HistoryViewModel 的单一 Worker：SQLite、TrackPoint 遍历、全部原始包络、瓦片读取、速度计算和单位转换均在后台。Repository 的 try-with-resources 关闭 Cursor。生成代数在遍历和瓦片探测中检查，旧任务不能覆盖新记录；切换立即清除旧展示，关闭时丢弃过期结果。

VM 只暂存一个尚未领取的已验证 MapFile；Activity 领取后渲染器成为所有者。过期/未领取句柄关闭，Activity 销毁调用 `OfflineMapView.clear()`；已查依赖源码，`TileRendererLayer.onDestroy()` 关闭 MapDataStore。旋转保留选中记录并安全重建资源，不复用已关闭句柄。尺寸变化只对有界显示点投影。确认过的导出/删除操作继续使用原操作 token，不被查询代数取消。

## 新增测试

| 测试类 | 新增方法数 | 覆盖 |
|---|---:|---|
| HistoryTrackDataTest |22|正常/空/单点/多段/暂停/IDLE/中断/非法坐标/日期线/连续跳点/十万点；GPS/BLE/旧 SENSORPOINT/估算/异常速度/极值及断点降采样|
| HistoryMapSelectorTest |7|无地图、优先当前、部分覆盖、其他候选、损坏、读异常、取消及单一所有权|
| HistoryMapCoverageTest |6|实际 Mapsforge 固定夹具、原始包络、空轨迹、日期线/极区、降采样前边界、非 null 空瓦片|
| P081HistoryVisualizationTest |7|实际页面地图/回退/空状态/速度/心率、非零统计不变、旋转、单位切换、累计时钟排除暂停、快速切换、八主题32图|
| HistorySpeedChartViewTest |2|速度唯一系列、实际 PathMeasure 两个断线轮廓、主题颜色、原心率独立绘制|

新增 JVM 共 35 项，新增 Android 共 9 项；没有删除、跳过或削弱原测试。原列表、GPX 保存分享、确认删除、返回、路线库/跟随、地图、GPS/BLE、主题及时区/生命周期均包含在默认完整测试集。集中9项是另一独立执行，不叠加到完整回归数量。

## 实际验证结果

从原始 Artifact 独立下载、核验大小、SHA-256 和全部 1818 成员 CRC 后，逐项读取 JUnit，重放既有 `check_test_results.inspect`：无缺失测试类、无缺失时区/生命周期强制用例。

| 执行 | Tests | Executed / Passed | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|---:|
| Gradle JVM 全部 |343|343 / 343|0|0|0|
| API35 默认完整 |600|599 / 599|0|0|1|
| API35 新功能集中，单独执行 |9|9 / 9|0|0|0|
| Python 原辅助回归 |231|231 / 231|0|0|0|

唯一 Skip 是原有 `TrackRecordingServiceStateMachineTest.recording_stopGPS_noop`，与 P0.8.0 相同且原文件逐字节不变。新增用例没有 Skip。P0.8.0 的原308项 JVM、原591项 Android均保留，分别增加35和9项。

Lint 实际为 **0 Error/Fatal、1125 Warning、191 Hint**。保留原 Lint 配置；新增字符串提供默认英文和简中，其他语言回退英文会产生 MissingTranslation 告警，没有压低告警级别。产品 Java、Android 测试 Java 编译及 Debug APK 构建实际成功。

本地另以 JRE21 + ECJ Java17/JUnit4/实际 Mapsforge0.25 运行新增35项通过，Python231通过，374文件保护校验通过；这是补充验证，不与 Gradle343重复累计。本地没有 SDK/emulator，四条 Gradle 命令均因 Google Maven/AGP 网络不可达在配置阶段失败，未执行本地 Gradle 测试、未声称本地 Android 运行。按 AGENTS.md 使用 Actions，不在 Cloud 安装 SDK。

### 实际 Gradle 命令

前四条本地已尝试并失败于环境配置，随后在最终 CI 全部成功。API35 在 CI 实际运行；均使用项目原 Wrapper、AGP、JDK21/Java17 和 Asia/Singapore。

```sh
./gradlew --no-daemon --no-configuration-cache --no-build-cache testReproducibleDebugUnitTest
./gradlew --no-daemon --no-configuration-cache --no-build-cache lintReproducibleDebug
./gradlew --no-daemon --no-configuration-cache --no-build-cache compileReproducibleDebugAndroidTestJavaWithJavac
./gradlew --no-daemon --no-configuration-cache --no-build-cache assembleReproducibleDebug
./gradlew --no-daemon --no-configuration-cache --no-build-cache mediumPhoneReproducibleDebugAndroidTest -Pp08SettingsSync=true -Pandroid.testoptions.manageddevices.emulator.gpu=swiftshader_indirect -Pandroid.testInstrumentationRunnerArguments.timezone=Asia/Singapore -Pandroid.testInstrumentationRunnerArguments.buildCommit=3caa61e0a3280b91d45c02962b6b4868e0dbb839 -Pandroid.testInstrumentationRunnerArguments.timeout_msec=3600000
```

集中执行同一 managed-device 任务，额外指定 `-Pandroid.testInstrumentationRunnerArguments.class=de.dennisguse.opentracks.p0.app.P081HistoryVisualizationTest,de.dennisguse.opentracks.chart.HistorySpeedChartViewTest`，另存结果后再跑不带 class 过滤器的完整默认集合。专用 CI 不签名正式 Release、不分配版本。旧通用主线流水线只为本分支增加排除条件，其他分支规则保留。

## 八种主题的实际视觉验收

API35 原生页面、合成保存记录、1080×2400；每个主题/模式实际生成并检查地图、独立轨迹、速度及原心率四张，共32张。全部四张联系表实际打开查看；额外打开 Precision Dark 双图表和 Precision Light 独立轨迹两张原始分辨率 PNG。不是根据 XML、文件存在或 CI 绿色声明通过。

| 主题 | Light | Dark | 联系表 |
|---|---|---|---|
| Precision |四区域通过|四区域通过|[8张截图](visual/precision.jpg)|
| Quiet |四区域通过|四区域通过|[8张截图](visual/quiet.jpg)|
| Explorer |四区域通过|四区域通过|[8张截图](visual/explorer.jpg)|
| Neon |四区域通过|四区域通过|[8张截图](visual/neon.jpg)|

实际看到离线矢量底图和 C 形真实合成轨迹、无地图时相同完整形状、可区分端点、80秒/237米等已保存非零统计、速度波动及原心率图。主题文字、速度标签和图线对比正常；未发现遮挡、重叠或横向溢出。滚动视窗自然截断与永久遮挡区分，完整面板可在相邻滚动截图查看。Precision Light 轨迹描边保留浅强调色可见；暗色速度标签的初次问题已修正，并以当前32图复查。

每张原 PNG 的原始 Artifact 路径、主题/模式、分辨率和 SHA-256，以及联系表摘要，见 [verification.json](verification.json)。CI 原始报告中的视觉状态仍为待实际图像检查；此独立收据记录随后实际内容检查，不改写原始报告。没有声称重做原发布链633张截图的整套人工审批。

## 构建产物与证据位置

[最终不可变 Artifact](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48944309674/artifacts/16605871632)：`P081-debug-checks-3caa61e0a3280b91d45c02962b6b4868e0dbb839-48944309674-1`，158377423 bytes，ZIP SHA-256：

```text
7266ae9514db3acf8d6d9e9f18c09fa4d4a0a1b6ddf358ed6a705eb295ea5502
```

真实存在的 Debug APK 在归档内：

```text
build/outputs/apk/reproducible/debug/runner-gardenia_v0.1.0-p0.8.0_6782-reproducible-debug.apk
```

14579048 bytes；SHA-256：

```text
316bc0c5709f832a7900395e51ad348b62644a3cdbd5b0ca3dfa2b95e5a90f5b
```

应用 ID `com.fox.runner.debug`，variant `reproducibleDebug`。按用户要求保留原版本配置 `v0.1.0-p0.8.0` / code `6782`，不是正式 P0.8.1 版本分配。已独立确认 APK ZIP 可读且不含 `.map`。它是本次源码的 Debug 产物，没有重签或替换 P0.8.0 已发布 APK。

归档包含 `build/test-results/`、`build/outputs/androidTest-results/`、`build/reports/p081-focused/`、Lint HTML/XML、`work/p081-logs/` 和原生截图。保留 GHA 原始结果；本地下载核验副本位于 work，不提交大型 APK/地图到源码仓库。

## 失败记录与真实限制

- 48941304480：339/340 JVM通过，原 RealMapFileTest 缺 RG_REAL_MAP；随后按原流程先校验并供应真实地图，没有修改断言。
- 48941722361：Maven Central HTTP429，配置阶段0测试；保留记录后重试/缓存依赖。
- 48942002123：341/341 JVM及Lint通过，新增 UI 的 ActivityScenario 泛型推断编译失败；显式类型修复，保留原失败 Artifact。
- f061集中9项已通过，32图实际预审发现暗色速度蓝色标签偏暗；随后只在 speed-only 模式复用主题图表色，当前源码完整重跑及32图复查通过。新提交前的过期运行主动取消，不计为通过。
- PR初次旧主线计划48942901117要求主线版本格式而失败；签名/Tag/发布步骤均未执行。专用分支排除规则落实后旧通用流水线预期跳过，专用 P081 检查独立完整通过。
- 地图采样只能证明所探测瓦片的矢量数据可用性，无法证明任意道路/整文件每一字节。合法的空旷/海域空瓦片、极区和4096瓦片预算之外均保守回退，仍可看独立轨迹。
- 保存的速度源归一字段无法还原 GPS/BLE 原始同时采样优先级；展示过滤范围沿用当前跑步 GPS 质量上限20m/s，超范围旧导入值会被过滤。
- 真机 GNSS、BLE射频、OEM后台/手势仍需真实设备验证；模拟器假传感器通过不冒充硬件验收。本轮未重跑原专用外部冷启动/事务终止探针或固定签名覆盖升级/发布链；全部原 Gradle/JUnit 用例和 Python 辅助回归均实际运行。
- 本次新增两项功能没有待实现代码；正式版本号/签名/Release、Tag、P0.9及离线寻路均不在本次交付范围。

## 实际修改文件清单（29个）

```text
.github/scripts/p081_preserve.py
.github/scripts/p081_results.py
.github/workflows/android-build.yml
.github/workflows/p081-history.yml
docs/p0-8-1/README.md
docs/p0-8-1/verification.json
docs/p0-8-1/visual/explorer.jpg
docs/p0-8-1/visual/neon.jpg
docs/p0-8-1/visual/precision.jpg
docs/p0-8-1/visual/quiet.jpg
src/androidTest/java/de/dennisguse/opentracks/chart/HistorySpeedChartViewTest.java
src/androidTest/java/de/dennisguse/opentracks/p0/app/P081HistoryVisualizationTest.java
src/main/java/de/dennisguse/opentracks/chart/ChartValueSeries.java
src/main/java/de/dennisguse/opentracks/chart/ChartView.java
src/main/java/de/dennisguse/opentracks/p0/app/HistoryRouteView.java
src/main/java/de/dennisguse/opentracks/p0/app/HistorySpeedChartModel.java
src/main/java/de/dennisguse/opentracks/p0/app/HistoryTrackData.java
src/main/java/de/dennisguse/opentracks/p0/app/HistoryVisualization.java
src/main/java/de/dennisguse/opentracks/p0/app/P0HistoryActivity.java
src/main/java/de/dennisguse/opentracks/p0/app/P0HistoryViewModel.java
src/main/java/de/dennisguse/opentracks/p0/map/HistoryMapCoverage.java
src/main/java/de/dennisguse/opentracks/p0/map/HistoryMapSelector.java
src/main/java/de/dennisguse/opentracks/p0/map/OfflineMapView.java
src/main/res/layout/p0_history.xml
src/main/res/values-zh-rCN/p081_strings.xml
src/main/res/values/p081_strings.xml
src/test/java/de/dennisguse/opentracks/p0/app/HistoryTrackDataTest.java
src/test/java/de/dennisguse/opentracks/p0/map/HistoryMapCoverageTest.java
src/test/java/de/dennisguse/opentracks/p0/map/HistoryMapSelectorTest.java
```
