# P0.9.0 最终交付报告

P0.9.0 — Offline Destination & Route Planner 已作为独立测试 Pre-release 交付。`NEEDS_DEVICE_VALIDATION`：尚未执行真实手机GNSS、真实BLE心率带、OEM后台、真机地图手势、长期稳定性与户外体验。P0.8.1继续保持Latest Stable。

## A. 版本与源码身份

| 项目 | 实际值 |
|---|---|
| Application ID | `com.fox.runner` |
| Version Name / Code | `v0.1.0-p0.9.0` / `6784` |
| 开发分支 | `feature/p0-9-destination-route-planner` |
| 产品基线 | `89d5f80b766ec53e79bd2a30212ca37ece697889`（P0.8.1 APK实际源码） |
| 产品源码 / 测试 / APK构建 / Tag提交 | [`57bcab439ae46e302ab4b3dd2798b4b500055529`](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/commit/57bcab439ae46e302ab4b3dd2798b4b500055529) |
| PR与目标 | [9](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/pull/9) → `feature/p0-8-0-gpx-route-follow` |
| 正常合并提交 | [`fb04f33c02095aa0467c5feee5164635f4c14f2e`](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/commit/fb04f33c02095aa0467c5feee5164635f4c14f2e) |
| Tag | [test-p0-v0.1.0-p0.9.0](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/tag/test-p0-v0.1.0-p0.9.0) |
| 签名工作流提交 / 运行 | [`d4d820bab8f209d756887a905e0c51445b3e60e3`](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/commit/d4d820bab8f209d756887a905e0c51445b3e60e3) / [run 49058082656](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/49058082656) |
| 完整测试运行 | [run 49052692010](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/49052692010) |
| 最终交付文档提交与Git blob | [final-delivery-identity.json](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/final-delivery-identity.json)中的`finalDocumentCommit`及`finalReportBlob`精确绑定本报告 |

独立身份收据记录报告自身的提交，避免把后续文档提交当作APK源码。源码ZIP从上述精确产品提交生成，包含全部应用/构建/测试源码和必需历史测试资源，排除密钥、缓存、原始105MB地图及旧版大批文档证据；GitHub自动Tag源码ZIP也已匿名下载并完成ZIP校验。

## B. 功能交付

- 原生地图单击设置起点/终点/途经点，长按四项菜单及有效选点替换；保留拖动、双击和双指缩放。
- 离线POI名称搜索、真实匹配选择、严格经纬度输入；完整扫描后无结果才显示无匹配。
- 从Mapsforge0.25.0实际highway Way构建道路网络，分离高度层和桥隧内部、道路去重、步行访问限制、道路权重、线段吸附与A*。机动车单行不机械用于步行。
- 最多20途经点，插入/替换/移动/删除后按完整新顺序重算；显示编号、总距离、各段距离和吸附偏移。
- 复用原RouteRepository、路线库、详情、地图、选择及RouteFollowController；原GPX导入/导出和运动记录体系保持兼容，SQLite schema43没有迁移。
- 读取、规划、POI索引和保存均在后台，支持取消和旋转；失败保留草稿，不以直线冒充道路路线。

道路读取最多256空间网格、120000节点、240000边、20秒、150m吸附；现有路线库存储上限20000点。整图首次名称索引最多80000块/90秒/120000名称/2000000 UTF16字符；后续按地图UUID、大小及修改时间复用索引，地图缺失或改变时不得返回旧缓存。结果最多100条，超限明确提示。只在有界道路图中规划，不宣称整张大范围地图的全局最优。

原图缺少foot标签，应用和文档明确提示不能恢复全部现实通行限制；现场访问条件仍需核实。结构连接采取保守策略，视觉交叉不补造连通。

## C. 本次实际测试

下表只统计精确源码完整执行的原始结果，专项运行不重复累计。JVM/API35由实际JUnit XML计数；Python由完整unittest原始日志、执行收据和发现用例数交叉校验。

| 范围 | Tests | Executed | Passed | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|---:|---:|
| JVM | 382 | 382 | 382 | 0 | 0 | 0 |
| API35 | 611 | 610 | 610 | 0 | 0 | 1 |
| Python | 263 | 263 | 263 | 0 | 0 | 0 |

唯一历史Skip：`TrackRecordingServiceStateMachineTest.recording_stopGPS_noop`。原P0.8.1基线经旧Release原始XML重新核对为JVM343全通过、API35共600项/599通过/1历史Skip、Python250全通过；这些历史数字没有替代本次执行。全部原断言保留，旧版版本门禁读取其不可变P0.8.1输入快照，新版本独立验证分配。

运行49034262735虽通过全部自动化测试，32图实际审查发现Quiet Light选点空白帧，签名批准被阻断；保留原始图片和审查记录后，新增实际屏幕地图/标记/路线像素断言及同帧原子保存，再对最终提交完整重测。

运行49047456787的完整自动化通过，但32图实际审查发现Quiet Dark预览部分底图缺失，Precision Light也有较小未绘制区域，因此未批准签名。整幅地图采样分别约85.35%和5.62%为空白底色。回溯还发现此前d80人工审查遗漏Quiet Light约5.62%的较小未绘制区域；该候选签名验收已失败且未发布。保留原始PNG和不可变Artifact身份后，新增排除边缘/缩放控件的整幅地图空白底色≤1%及连续两帧完整断言；原始截图不编辑，最终再次完整执行并独立重数PNG像素。

签名运行49046118867已完成固定证书APK验证、实际P081→P09覆盖安装及关键数据一致性比较，并完成原历史界面及原路线跟随；但新规划入口脚本按大小写精确匹配，未识别Android工具栏大写文字而超时。整体验收按失败保留，未发布、未创建Tag。原窗口、截图和不可变Artifact均已归档；修正为精确名称的大小写折叠或辅助功能标签匹配且要求enabled=true，增加回归断言，对最终源码完整重测并重新签名升级，不复用旧失败结果冒充通过。

最终配置复核后，两次尚未完成的候选运行被新提交替代取消（49029021815：升级测试使用实际面板边界；49030574905：通用RC/P09里程碑分流）；它们没有计为通过。通用RC版本分配入口按既有P0.8.1模式仅增加P0.9分支分流，原RC流程其余内容逐字节保护；全部原功能测试在P0.9完整门禁实际执行。

历史专用工作流保持原样。P0.8目标分支的旧`p08-stage`在本次开发前的P0.8.1合并提交`990f02dd7ae1d9b92874d6cd4780c61975ebec0d`上已失败（[原运行48977841532](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48977841532)），其P0.8固定版本及证据假设不能作为P0.9发布门禁。本次不修改该旧工作流、不屏蔽告警，也不将其描述为成功；P0.9独立工作流重新执行全部原功能测试并提供上表原始结果。合并提交`fb04f33c02095aa0467c5feee5164635f4c14f2e`上该旧工作流的[运行49059812819](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/49059812819)也因同一`Version properties differ from reservation`首先失败，随后产生缺失旧专项证据/地图ATTRIBUTION的连带失败；这些旧里程碑专用结果单列保留，不计为通过。

Lint实际严重级别：`{"Hint": 191, "Warning": 1150}`；没有通过屏蔽规则消除告警。使用JDK21、Java17编译配置、原项目Compile SDK37、API35 Managed Device和Asia/Singapore时区。

真实地图：`RunnerGardenia_GD_PRD_Zhangzhou_Dongshan.map`，105834033字节；测试前后SHA-256均为`5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e`。JVM实读641个highway Way记录，生成2385节点/2620边；真实道路路径186点、5249.37m，每段验证来自道路边，且不是简单直线。

Android整图索引实际扫描67808块、保留101504个有名称POI；完整无匹配与真实命名匹配都通过，首次索引65.61s，缓存查询0.494s。另有地图缺失/损坏、不可吸附/不连通、20途经点顺序、取消/旋转、主线程与运动GPS owner隔离验收。

四套主题×Light/Dark×选点/途经点管理/真实道路预览/保存详情的32张原生小屏截图已实际打开审查；选点和预览还附16份地图/标记/路线同帧像素校验收据，空白底色≤1%且连续两帧完整，已独立按原始PNG重新计数；签名APK另有32张原历史界面和3张规划/保存/跟随截图审查。失败尝试按源码和原始证据保留，没有计入成功统计。

原始结果与证据：[test-summary.json](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/test-summary.json)、[raw-test-evidence.zip](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/raw-test-evidence.zip)、[API35-evidence.zip](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/API35-evidence.zip)、[real-map-route-receipt.json](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/real-map-route-receipt.json)、[p09-route-planner-screenshots.zip](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/p09-route-planner-screenshots.zip)。

## D. APK、签名和完整性

| 项目 | 验证结果 |
|---|---|
| APK | [RunnerGardenia-P0-Release.apk](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/RunnerGardenia-P0-Release.apk) |
| 大小 | 3399948字节 |
| APK SHA-256 | `308135d3aa297ba88c13e8c4ff55ae73d3debdad3908ba4372a12e5ce889796b` |
| 固定证书 SHA-256 | `E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22` |
| APK身份 | `com.fox.runner` / `v0.1.0-p0.9.0` / `6784` / non-debuggable |
| 验证 | apksigner verify/print-certs、aapt badging、ZIP CRC、zipalign -c -v4全部通过 |
| 优化/离线 | R8及资源优化真实执行；权限/组件与P0.8.1比较仅新增私有规划Activity；APK无.map文件 |

原固定JKS仅临时进入android-release Runner的RUNNER_TEMP并清理；不进入仓库、Source ZIP或普通Artifact。签名/对齐原始输出：[signature-verification.txt](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/signature-verification.txt)、[zipalign-verification.txt](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/zipalign-verification.txt)、[aapt-badging.txt](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/aapt-badging.txt)、[manifest.xml](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/manifest.xml)。完整构建身份见[build-info.json](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/build-info.json)。

## E. 实际覆盖升级（API35模拟器）

原始P0.8.1正式APK匿名下载，3365272字节，SHA-256 `ae0e25be34d9aa8bc70aa8f75b9082640c6d118f0d30d2eae428ce7780027ae2`，VersionCode6783及相同固定证书。使用原始正式APK，不用重建旧版或Debug版替代。

实际执行`adb install -r`，安装结果：`Performing Streamed Install
Success`。未卸载、未pm clear、未清空应用数据。升级前后比较完整数据与文件哈希：数据库schema43、2条运动、88个GPS/段标记记录、80个心率样本，完整rowsSha256一致；主题、单位、偏好、原地图、路线库、原已选路线及GPX均保留。首次打开历史界面及完成新规划/跟随后，原有10项设置的语义值仍逐项一致；数据库行哈希、地图和GPX再次比较一致。

实际打开原历史地图、独立Canvas、速度/原心率曲线和统计，执行GPX分享导出但不发送；验证原路线跟随。随后在实际签名P0.9APK上进行道路规划、途经点、保存、关闭重开、选择与跟随。新路线及显式选择是预期新增数据，原运动/GPS/HR/schema43及原路线/地图/GPX源文件仍保留。此结论只适用于受控API35升级数据集，未冒充真实手机验收。

收据：[p09-upgrade-retention.json](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/p09-upgrade-retention.json)、[data-retention.json](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/data-retention.json)、[SIGNED_UPGRADE_EVIDENCE.zip](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/SIGNED_UPGRADE_EVIDENCE.zip)、[p081-public-baseline.json](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/p081-public-baseline.json)。

## F. GitHub发布与匿名公开验证

- PR：https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/pull/9；正常合并后验证产品源码、版本与配置Tree一致，没有绕过分支保护或移动历史Tag。
- Release：https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/tag/test-p0-v0.1.0-p0.9.0；Draft=false、Prerelease=true、Latest=false，P0.8.1仍为Latest Stable且原Tag/Release及资产内容未修改。
- 独立匿名APK重下载：HTTP200、大小/SHA-256/包名/版本/固定证书/CRC/alignment/无地图全部通过，下载字节与固定签名构建字节完全一致。
- Source ZIP匿名可获取、SHA与构建归档一致；GitHub自动Tag源码ZIP可获取并完成CRC验证。
- APK：https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/RunnerGardenia-P0-Release.apk
- 完整应用源码ZIP：https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/RunnerGardenia-P0.9.0-source.zip，89721992字节，SHA-256 `0924ff44e9ae0bc1174dd96d625996624bbbb3180a704c4713e8dbaa0d786afe`。
- 公共验证：[public-verification.json](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/public-verification.json)；源码身份：[SOURCE_IDENTITY.json](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/SOURCE_IDENTITY.json)；正式构建资产：[ARTIFACT-MANIFEST.json](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/ARTIFACT-MANIFEST.json)及[SHA256SUMS](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/SHA256SUMS)；最终追加文档身份及全量资产目录：[final-delivery-identity.json](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/final-delivery-identity.json)和[DELIVERY-MANIFEST.json](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/DELIVERY-MANIFEST.json)。

正式构建资产清单绑定冻结的签名交付包；最终DELIVERY-MANIFEST追加绑定公开验证与最终文档，不替换已验收APK。源码ZIP对应实际APK源码；最终交付文档提交独立记录，不能混为产品源码。

## G. 尚未执行的真实设备验收

`NEEDS_DEVICE_VALIDATION`：真实手机覆盖升级及原数据检查、真实GNSS、真实BLE心率带、OEM后台行为、真机地图单击/长按/缩放与返回、长时间使用、户外道路规划与通行条件。自动化和模拟器结果不替代这些项目。

完整逐项清单：[40-device-test-checklist.md](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/40-device-test-checklist.md)。每项包含目的、前置条件、操作、预期、实际结果填写、截图与失败处理；不要求卸载旧版或清除数据。P0.9保持独立测试Pre-release，供这些真实手机项目继续验收。

旧里程碑失败的完整原始日志已保存在[文档归档](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/blob/feature/p0-9-destination-route-planner/docs/p0-9/evidence/legacy-after-merge/raw-job.log)，SHA-256 `5962bce09154d6c615002b182970401f3ddbaa812792f73b22f0988561e2ca11`；日志中的失败按前述分类保留，未计作通过。
