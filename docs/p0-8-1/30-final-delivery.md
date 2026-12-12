# P0.8.1 最终交付报告

P0.8.1 已完成固定证书签名、API35 实际 P0.8.0 覆盖升级、正常 PR 合并、独立 Tag、非 Latest 测试 Pre-release 和新 Runner 匿名下载核验。产品开发冻结，不启动 P0.9 或离线自动寻路。硬件验收仍为 NEEDS_DEVICE_VALIDATION。

## A. 版本和源码身份

|身份|实际值|
|---|---|
|产品版本 / Application ID|P0.8.1 History Visualization / `com.fox.runner`|
|Version Name / Full|`v0.1.0-p0.8.1`|
|Version Code|`6783`|
|开发分支|`feature/p0-8-1-history-visualization`，已冻结|
|最终报告传输分支|`delivery/p0-8-1-final-evidence`，仅报告/受限附件工作流，APK源码仍为89d5f80b|
|PR|[正常合并的 #8](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/pull/8)，目标保持 `feature/p0-8-0-gpx-route-follow`|
|原功能验收提交|`3caa61e0a3280b91d45c02962b6b4868e0dbb839`|
|本次产品源码提交|`89d5f80b766ec53e79bd2a30212ca37ece697889`|
|实际 APK 构建提交|`89d5f80b766ec53e79bd2a30212ca37ece697889`|
|签名工作流 / 批准提交|`5c71fa154c829e1d26054566638dcfd4b5435102`|
|Tag 解引用提交|`89d5f80b766ec53e79bd2a30212ca37ece697889`|
|Tag 对象|`d601627673e9d8ed746f901281690d53f88f8a5d`|
|PR 正常合并提交|`990f02dd7ae1d9b92874d6cd4780c61975ebec0d`|
|最终交付文档 HEAD|提交后独立记录于 Release 的 [final-delivery-identity.json](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.8.1/final-delivery-identity.json)，亦见最终交付回复；不以构建提交替代文档 HEAD。|

开始时 `825c143` 工作区干净；原 checkout `work / 9b5d7b0` 保留。重新阅读 PR 全部 Diff、评论、Review/Threads/CI 和提交关系。`3caa61e → 825c143` 完整 Diff 仅有文档与截图，产品 `src/main` Tree 均为 `c4e0087aaa3aaa2800291333f2cf8e030b198b86`。本轮最终发布准备没有修改产品 Java/XML、主题资源、原测试、build.gradle 或 P080 发布工作流/批准文件。

版本审计包含18个远程分支、15个 Tag、15个 Release（14个产品 build-info、1个独立地图资源）和24次历史版本/台账变更；最高6782，才分配6783。version.properties 三字段与 release-ledger 同步；旧台账逐项不变，严格检查唯一性、名称格式、单调增加和 high-water。373个其他原测试/业务文件逐字节保护；仅版本文件有严格审计例外。签名前、发布前再次检查远程分配和历史身份。原始审计见 [evidence/final](evidence/final)。

## B. 功能交付及保护范围

- 历史地图：保存 GPS 原始包络与有界瓦片验证；优先当前地图、再其他已装地图；检查 Mapsforge0.25 MapFile 可读、BoundingBox、实际 ways/POI 数据，不修改全局地图选择。
- 无适用地图：专用 HistoryRouteView Canvas 用真实保存坐标、既有 RouteGeometry 投影/降采样显示完整分段轨迹、起终点。空/单点、暂停/恢复、IDLE、中断、无效坐标、跳点、日期线和超长记录均有测试。
- 速度：复用 TrackPoint/WorkoutRepository/TrackStatisticsUpdater/ChartView/UnitSystem，累计运动时间、km/h/mph；保存的归一速度优先，短时间连续有效 GPS 才估算并明确标注；无 GPS 的 BLE 速度可显示，缺失不插值、不跨断点连线，极值和有界采样保留。
- 原心率曲线、原统计、历史列表和 GPX 操作保留。历史读取/坐标/覆盖/速度计算仍在 Worker，旧任务代数丢弃、单一 MapFile 所有权与 Activity 释放保留。
- GPS、BLE、TrackRecordingService、记录生命周期、数据库 schema43、WorkoutRepository 原语义、GPX、导航、路线库/跟随业务逐字节保护；无新权限、INTERNET、在线地图、寻路引擎或数据库字段。

Mapsforge 空矢量瓦片（包括合法海域）、极区或超过4096瓦片探测预算会保守回退；不能以采样证明整文件任意字节完整。历史字段已归一保存 GPS/BLE 速度，无法恢复同时采样时的原始来源优先级。质量上限沿用20m/s，超范围旧值过滤。以上限制没有通过伪造曲线或空地图掩盖。

## C. 最终完整自动化门禁

本次精确源码 [运行 48971744233](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48971744233)，不是复用开发阶段旧结果。下载 Artifact 后独立核验大小/SHA/全部 ZIP CRC，读取原始 XML，检查所有原测试类及强制时区/生命周期用例；没有把 NO-SOURCE、缺失报告或取消运行当通过。

|集合|Tests|Executed|Passed|Failures|Errors|Skipped|
|---|---:|---:|---:|---:|---:|---:|
|JVM 全量|343|343|343|0|0|0|
|API35 默认完整|600|599|599|0|0|1|
|API35 新功能专项，独立执行不重复累计|9|9|9|0|0|0|
|Python 全量|250|250|250|0|0|0|

唯一原有 Skip：`TrackRecordingServiceStateMachineTest.recording_stopGPS_noop`。未增加 Ignore/Skip、未删除测试或放宽断言。Python 由原231增至250，新增16项发布版本/执行门禁/数据保留保护测试及3项签名驱动导航回归；JVM和Android数量与原完整验收保持343/600。

Lint：0 Error/Fatal、1125 Warning、191 Hint；检查配置未屏蔽。新字符串的其他语言 MissingTranslation 等真实告警保留。JDK21、Java17、原 Wrapper9.8.2/AGP9.5.0、继承的 compile SDK37、API35运行设备和 Asia/Singapore 时区。

实际 Gradle 命令（Actions）:

```sh
./gradlew --no-daemon --no-configuration-cache --no-build-cache testReproducibleDebugUnitTest
./gradlew --no-daemon --no-configuration-cache --no-build-cache lintReproducibleDebug
./gradlew --no-daemon --no-configuration-cache --no-build-cache compileReproducibleDebugAndroidTestJavaWithJavac
./gradlew --no-daemon --no-configuration-cache --no-build-cache assembleReproducibleDebug
./gradlew --no-daemon --no-configuration-cache --no-build-cache mediumPhoneReproducibleDebugAndroidTest -Pp08SettingsSync=true -Pandroid.testoptions.manageddevices.emulator.gpu=swiftshader_indirect -Pandroid.testInstrumentationRunnerArguments.timezone=Asia/Singapore -Pandroid.testInstrumentationRunnerArguments.buildCommit=89d5f80b766ec53e79bd2a30212ca37ece697889 -Pandroid.testInstrumentationRunnerArguments.timeout_msec=3600000
./gradlew --no-daemon --no-configuration-cache --no-build-cache assembleReproducibleRelease
```

专项同一设备任务额外指定 `-Pandroid.testInstrumentationRunnerArguments.class=de.dennisguse.opentracks.p0.app.P081HistoryVisualizationTest,de.dennisguse.opentracks.chart.HistorySpeedChartViewTest`，另存9项 XML。Python 最终命令 `python3 .github/scripts/p081_helpers.py` 包装原 unittest discover，保存真实250项结果；本地亦执行 `python3 -m unittest discover -s .github/tests`。未在 Cloud 安装 Android SDK。

最终测试 Artifact：[P081-debug-checks-89d5f80b766ec53e79bd2a30212ca37ece697889-48971744233-1](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48971744233/artifacts/16617806499)；158451154 bytes，`sha256:307e828dc245965c50a47def10213e30e5ea02981cd98c09ce086316852a8946`。持久化原始 JUnit 与日志在 Release `raw-test-evidence.zip`；Debug APK 只在 CI Artifact 内，未作为发布 APK。

合并后的原P080专用 [48977841532](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48977841532) 在prepare按固定v0.1.0-p0.8.0/6782身份拒绝P081/6783，ValueError: Version properties differ from reservation；旧always收集器随后因没有前置产物失败。该旧工作流未执行Gradle/JUnit，不计为通过，也不是本轮P081测试失败。根据用户要求保持其原保护；本轮必要门禁使用上述独立P081完整测试与签名升级流程。真实失败日志/收据见legacy-p080-merge-guard。

## D. 实际视觉检查

|主题|Light|Dark|
|---|---|---|
|Precision|地图/Canvas/速度/原心率通过|四区域通过|
|Quiet|四区域通过|四区域通过|
|Explorer|四区域通过|四区域通过|
|Neon|四区域通过|四区域通过|

重新查看原32图并核验摘要；最终源码 CI 的32张1080×2400原生图再次生成和实际打开检查。固定签名升级 APK 另32张原生图也实际检查，覆盖原始真实地图、无图回退、分段曲线、原心率与不变统计。地图有矢量细节和真实保存轨迹，起终点可区分；Canvas 完整、断点不连接；曲线/文字对比正常，无永久遮挡、重叠或横向溢出。自然滚动裁切与永久遮挡区分。不是仅根据 XML、PNG存在或工作流绿色验收。

具体文件与摘要见 final-tests、signed-visual-review 和升级收据；联系表归档于 evidence/final/visual-ci 和 visual-signed，原PNG在 Release `history-theme-screenshots.zip` 与 raw-test-evidence。首次固定签名运行48969688207的Release构建及即时数据保留通过，但完整签名UI验收失败（驱动误以为Tab重选重置列表），因此当时停止发布。仅修复驱动以正常Back返回列表，增加3项驱动测试，重新执行全部门禁；失败原收据仍保留。旧阶段失败和后续修正记录保留在开发 README；本轮准备阶段被后续脚本修正取代的运行保留为 canceled，不计为通过。

## E. 原固定签名 APK

原 `android-release` Environment 的既有 JKS/Secrets，未更换证书、未生成新 JKS、未用 Debug key。只在 RUNNER_TEMP 临时恢复，EXIT trap 与 always 清理；密钥、密码没有进入 Git、日志或 Artifact。APK 真实执行 R8 和资源优化。

- [正式测试 APK](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.8.1/RunnerGardenia-P0-Release.apk)：`RunnerGardenia-P0-Release.apk`，3365272 bytes。
- APK SHA-256：`ae0e25be34d9aa8bc70aa8f75b9082640c6d118f0d30d2eae428ce7780027ae2`。
- 证书 SHA-256：`E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22`。
- `com.fox.runner / v0.1.0-p0.8.1 / 6783`；variant `reproducibleRelease`，debuggable=false。
- ZIP CRC、apksigner verify/print-certs、aapt badging、权限/组件检查、zipalign -c -v 4 全部通过；无原始 .map、无 INTERNET、无额外权限。
- [签名与升级工作流](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48976540285)；[不可变签名 Artifact](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48976540285/artifacts/16617453842)，`sha256:e700c2630cdc41da26751ece8083b041b07fe8ae727e2e8cd453c78e87c0bfb6`。

## F. 实际 P080 → P081 覆盖升级

基线是重新匿名下载的公开 P080 正式签名 APK，未重建/替换：`test-p0-v0.1.0-p0.8.0`，3350432 bytes，`ba9ff8a514f694b884e65490c9312eb3b9fc97e1fb4317a6599f94ccacbc0c6e`，Application ID `com.fox.runner`，Version `v0.1.0-p0.8.0 / 6782`，同一固定证书。签名 Runner 独立重新下载并实际 apksigner/aapt/zipalign 核验。

在可丢弃 API35 AOSP 安装该 P080，通过受控夹具准备并在原 APK 打开历史；随后 `adb install -r` 返回 `Performing Streamed Install / Success`。没有卸载、pm clear、清空数据目录，不能仅由安装 Success 得出兼容通过。

|保留项|升级前|升级后|
|---|---|---|
|Version Code|6782|6783|
|SQLite schema|43|43|
|tracks / trackpoints / raw HR|2 / 88 / 80|2 / 88 / 80|
|数据库行摘要|`170a0fd5cfbe680842721aea75ca85d76a9d644ce4d3b8a6cbd5ac130c1cd455`|完全相同|
|数据库文件摘要|`ea6c35aa648c2aa5035d2dc4051975c899d5da755c8430ebf8a2fa0ace4a4907`|完全相同|
|设置 XML 摘要|`57609e35c771a0cf596197300b8c72666d50d3809c5c53d59ad66adc03b4213a`|完全相同|
|原始地图|105834033 bytes|相同大小、SHA|
|路线库 / 已选路线 / GPX|有效生产 codec 夹具、SELECTED 和可访问 GPX|文件摘要和状态完全相同|

原地图 SHA-256：`5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e`。测试源文件与设备副本前后均一致，不打包 APK。全 preferences 与私有关键文件逐项比较；当前 Precision 选择在安装边界保留，升级后四套主题的 Light/Dark 都实际打开。

升级后的**实际优化签名 APK**打开原两条历史：完整地图覆盖记录显示真实地图；不覆盖记录显示独立 Canvas；速度含估算说明、原40样本心率曲线和原统计均正常。实际 GPX Share 打开系统选择器并生成40个保存 GPS 点的 GPX，未向任何接收方发送；查看/导出后数据库行、地图、路线库、选中状态和保留 GPX 摘要再比较仍相同。全部原始前后摘要、数量、原生窗口和32张PNG见 `p081-upgrade-retention.json`、raw-test-evidence。

## G. 独立发布与公开下载

- [独立 Tag `test-p0-v0.1.0-p0.8.1`](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/tag/test-p0-v0.1.0-p0.8.1) 指向实际 APK 源码 `89d5f80b766ec53e79bd2a30212ca37ece697889`，注释绑定 APK SHA 和证书，未移动或覆盖旧 Tag。
- [GitHub Pre-release](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/tag/test-p0-v0.1.0-p0.8.1)：Draft=false、Pre-release=true、Latest=false，供真实手机测试。
- [公开 APK](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.8.1/RunnerGardenia-P0-Release.apk)、[SHA256SUMS](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.8.1/SHA256SUMS)、build-info、ARTIFACT-MANIFEST、RELEASE_NOTES、测试摘要/原始 JUnit、升级收据、签名校验、关键原生截图和最终报告均有独立资产。
- 新 Runner 无 signing Environment、无 Authorization，重新 HTTP200 下载公开 URL。实际大小、SHA、ZIP、包名、版本、原证书、alignment 与构建 APK 完全一致；公开 Release 状态和非 Latest 独立查询确认。公开校验收据见 `public-verification.json`。交付端另一次无认证公开下载HTTP200，3365272字节、完整二进制与构建APK一致，包名/版本/证书提取、ZIP CRC和未压缩条目4字节对齐再次通过，公开API也重新确认非Latest。
- 完整报告为 Release 的 `30-final-delivery.md`；`FINAL_VALIDATION_EVIDENCE.zip` 补充真实Lint XML、辅助测试收据、公开验证、原生联系表和历史失败记录。原 `ARTIFACT-MANIFEST.json` 固定绑定15项签名阶段资产；新增 `DELIVERY-MANIFEST.json` 绑定这些原资产与最终报告/验证补充，不替换已发布APK或原清单。
- 最后重新检查全部原 Tag/ref 和原 Release/资产身份；P080 的19个资产与发布身份保持不变。下载计数正常增加不视为资产字节修改。

本地CLI追加附件的uploads接口返回401，未上传或替换任何已有资产。改用独立报告分支Actions自带令牌，只准追加五个固定报告名；重新检查精确已成功的全量/签名/公开验证运行、原Tag对象、所有产品/版本树、公开APK摘要和全部原资产身份。同名附件只接受完全相同字节，绝不覆盖；不访问签名Environment/Secrets，不构建APK。最终文档HEAD由此报告工作流的实际提交展开，原开发分支8a86ae10保持冻结。此脚本语法编译和工作流YAML解析已在本地通过，不将附件操作另计为Android测试。

## H. 实际修改文件

以下是本开发分支相对实际 PR merge-base / 固定产品基线 c14512c 的完整新增和修改文件清单。初始目标94029ec8的后续P080交付文档在普通合并990f02dd中保留，不把开发分支未继承的目标文档误列为删除；最终文档/收据追加由最终 delivery identity 绑定。

```text
.github/p081/publication-approval.json
.github/p081/release-approval.json
.github/scripts/P081RouteFixture.java
.github/scripts/p081_delivery_evidence.py
.github/scripts/p081_helpers.py
.github/scripts/p081_preserve.py
.github/scripts/p081_publish.py
.github/scripts/p081_release.py
.github/scripts/p081_results.py
.github/scripts/p081_signing.py
.github/scripts/p081_upgrade.py
.github/scripts/p081_version.py
.github/scripts/release_policy.py
.github/tests/test_p081_release_gates.py
.github/tests/test_p081_upgrade_navigation.py
.github/workflows/android-build.yml
.github/workflows/p081-delivery-evidence.yml
.github/workflows/p081-history.yml
.github/workflows/p081-release.yml
docs/p0-8-1/30-final-delivery.md
docs/p0-8-1/README.md
docs/p0-8-1/evidence/final/P080-public-identity.json
docs/p0-8-1/evidence/final/build-info.json
docs/p0-8-1/evidence/final/failed-sign-48969688207/after-install-r.json
docs/p0-8-1/evidence/final/failed-sign-48969688207/before-install-r.json
docs/p0-8-1/evidence/final/failed-sign-48969688207/build-info.json
docs/p0-8-1/evidence/final/failed-sign-48969688207/failure.json
docs/p0-8-1/evidence/final/failed-sign-48969688207/install.txt
docs/p0-8-1/evidence/final/final-local-apk-identity.json
docs/p0-8-1/evidence/final/final-signed-artifact.json
docs/p0-8-1/evidence/final/final-test-artifact.json
docs/p0-8-1/evidence/final/final-tests.json
docs/p0-8-1/evidence/final/historical-allocations.json
docs/p0-8-1/evidence/final/history-recheck-after-publication.json
docs/p0-8-1/evidence/final/history-recheck-before-resign.json
docs/p0-8-1/evidence/final/legacy-p080-merge-guard.json
docs/p0-8-1/evidence/final/legacy-p080-merge-guard.txt
docs/p0-8-1/evidence/final/merged-tree-verification.json
docs/p0-8-1/evidence/final/normal-pr-merge.json
docs/p0-8-1/evidence/final/original-map-supplement.json
docs/p0-8-1/evidence/final/p080-public-baseline.json
docs/p0-8-1/evidence/final/p081-upgrade-retention.json
docs/p0-8-1/evidence/final/product-tree-identities.json
docs/p0-8-1/evidence/final/public-verification.json
docs/p0-8-1/evidence/final/publication-artifacts.json
docs/p0-8-1/evidence/final/publication.json
docs/p0-8-1/evidence/final/raw-lint-helpers.zip
docs/p0-8-1/evidence/final/second-anonymous-apk-identity.json
docs/p0-8-1/evidence/final/second-anonymous-public-status.json
docs/p0-8-1/evidence/final/signed-payload-inspection.json
docs/p0-8-1/evidence/final/signed-visual-review.json
docs/p0-8-1/evidence/final/source-audit.json
docs/p0-8-1/evidence/final/tag-identity.json
docs/p0-8-1/evidence/final/version-audit.json
docs/p0-8-1/evidence/final/visual-ci/explorer.jpg
docs/p0-8-1/evidence/final/visual-ci/neon.jpg
docs/p0-8-1/evidence/final/visual-ci/precision.jpg
docs/p0-8-1/evidence/final/visual-ci/quiet.jpg
docs/p0-8-1/evidence/final/visual-signed/explorer.jpg
docs/p0-8-1/evidence/final/visual-signed/neon.jpg
docs/p0-8-1/evidence/final/visual-signed/precision.jpg
docs/p0-8-1/evidence/final/visual-signed/quiet.jpg
docs/p0-8-1/verification.json
docs/p0-8-1/visual/explorer.jpg
docs/p0-8-1/visual/neon.jpg
docs/p0-8-1/visual/precision.jpg
docs/p0-8-1/visual/quiet.jpg
release-ledger.json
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
version.properties
```

## I. 仍需真实设备

`NEEDS_DEVICE_VALIDATION`：真实手机 GNSS、真实 BLE 心率带射频连接、不同 OEM 后台行为、真实手机返回手势、长期运行稳定性和真实接收应用。全部本次设备运行是 API35 模拟器/受控合成数据；不冒充硬件验收。开发冻结，不开展 P0.9、自动寻路或其他曲线/新统计。
