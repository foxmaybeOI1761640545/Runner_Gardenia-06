# P0.9.1 完整临时APK交付报告

已完成精确源码审查、完整回归、实际原图审查、原固定密钥优化构建、P0.9.0实际覆盖升级、签名产物审查、正常PR合并、独立Pre-release发布与两个环境的匿名下载验证。所有已发布字节来自同一封存正式候选；未重建或重签发布包。本轮为临时测试版。

[GitHub Pre-release](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/tag/test-p0-v0.1.0-p0.9.1) · [APK直接下载](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.1/RunnerGardenia-P0-Release.apk) · [精确源码ZIP](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.1/RunnerGardenia-P0.9.1-source.zip)

## 最终身份

| 字段 | 实际值 |
|---|---|
| Application ID | com.fox.runner |
| Version Name / Code | v0.1.0-p0.9.1 / 6785 |
| APK | RunnerGardenia-P0-Release.apk / 3437533 bytes |
| APK SHA-256 | 65c018a8ff4a5aa44283b50292f4d2c5e455b454945bee2d8062b897b3d59a0a |
| 固定证书 SHA-256 | E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22 |
| 产品、测试、APK及Tag源码 | 982b2afc37b01d98be4808d42e6841f33bbc5bae |
| 主产品树 / 全部src树 | 815670d6ab0a5c231f3f84c21faebb72b3493730 / b26791a474889cecb6bc981219e9b11e7675cec5 |
| PR | [#10，已正常合并](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/pull/10) → feature/p0-8-0-gpx-route-follow |
| 正常合并Commit | bb26095ebf081af8dab3c6ef9994e1d2c6b4048b |
| 审查后合并头 | da688c8caf313ee283ea01f1a012de9ec8d617f7 |
| 源审批/签名流程Commit | fd1803165349f95590758c2aec23a49b125f8ba6 |
| 独立发布审批Commit | bc879f62e192006d4458c9566c59a1ebf2202bed |
| Tag / 注释Tag对象 | test-p0-v0.1.0-p0.9.1 / f3051836adbd1c6f1e7c11588d96e479ba06f187 |
| Release ID / 名称 | 480796471 / [TEST][P0.9.1] v0.1.0-p0.9.1 |
| 发布属性 | draft=false、prerelease=true、make_latest=false；P081仍Latest Stable |
| 源码ZIP | 111721252 bytes / SHA-256 55db0d40414abb96c94cdf696af434031b8a055fbf2722f4354b496501568503 |

Tag指向实际构建源码，合并与审批提交分别记录，不把它们冒充APK源码。源码ZIP全部2848个选定Git文件blob、src/main、src/release及全部src树均核验一致；包含完整应用/构建/测试源码，排除Git内部、IDE及历史大体积文档归档。无APK/JKS或完整地图混入源码ZIP。

版本台账6785唯一预留及codeHighWater保持与实际构建源码和合并树一致；发布身份另由新Tag注释、SOURCE_IDENTITY及build-info绑定。发布后不改写构建源码账本，不复用该已分配代码。所有远程分支、历史Tag/Release、预留及历史build-info在签名和发布前重新审计。

## 产品结果与界面依据

路线库底部直接显示主要操作「新建路线」和独立次要操作「导入 GPX 路线」，空/有路线、后台刷新时均可见，最小48dp且各有可访问性描述。创建与备用Toolbar项共用openPlanner、opening、SINGLE_TOP及p09.fromLibrary；导入仍为原RouteImportActivity。保存后回原路线库刷新，列表位置与原返回栈保留。

76对默认英文/通用中文资源覆盖zh-CN：标题、长按菜单、途经点排序/插入/替换/删除确认、搜索/坐标、POI索引/缓存/取消、八类稳定错误、资源限制、保存及P09详情。仅展示层本地化；用户/POI名称、坐标、GPX原文、PlannerRoutes数据和RouteRepository格式不改。实际Release中75个已使用P09资源ID的English/zh值逐一对应；未使用p09_hint被正常优化移除。

原道路引擎、Mapsforge0.25.0、桥隧/层/步行/A*/吸附、POI/取消/草稿、原子仓库、schema43、GPS/BLE/记录、GPX和跟随关键文件与P090逐字节相同。20途经点、120000节点、240000边、20秒、150米、POI90秒/100结果及原路线点数限制未放宽；不以直线伪造失败结果。规划入口不新增权限、GPS、Workout或记录服务调用。

所有产品依据只来自Runner Gardenia自身源码及原生输出。[入口实现](route-library-entry.md)、[本地化](localization.md)、[代码审查](code-review.md)、[15项源码保护](evidence/release-redo/source-protection-982b2afc.json)。[P090修复前原图来源](evidence/release-redo/p090-before-ui/provenance.json)说明其底部只有导入，原Toolbar快捷项在该宽度可见但挤占标题；没有引用第三方产品推断界面。

![中文空路线库两个入口](evidence/release-redo/ui-982b2afc/p091-precision-light-library-empty.png)

![中文横屏实际道路预览](evidence/release-redo/ui-982b2afc/p091-zh-large-1920x960-preview.png)

## 实际测试统计与原始证据

| 范围 | Tests | Executed | Passed | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|---:|---:|
| JVM / 原真实地图 / A* | 382 | 382 | 382 | 0 | 0 | 0 |
| API35完整回归 | 618 | 617 | 617 | 0 | 0 | 1 |
| P09/P091原生专项，另列不叠加 | 18 | 18 | 18 | 0 | 0 | 0 |
| Python helper | 278 | 278 | 278 | 0 | 0 | 0 |

唯一原历史Skip为de.dennisguse.opentracks.services.TrackRecordingServiceStateMachineTest.recording_stopGPS_noop，未算通过。统计从原始JUnit XML的实际testcase重算，检查重复、缺失、零执行和来源；没有把NO-SOURCE、Assume或其他Skip算通过。Lint无Error/Fatal，1220 Warning和191 Hint完整保留；Actions原有弃用提示未屏蔽。Debug构建、Android测试编译、R8/资源优化Release实际执行。沿用原Wrapper/AGP、JDK21/source17、API35、Asia/Singapore；Cloud未安装Android SDK。

| 流程 | Run / 核心作业 |
|---|---|
| [完整回归](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/49152138329) | 49152138329 / complete-regression151201218451 / export151220077549 |
| [固定签名与真实升级](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/49158848771) | 49158848771 / signed151223085970 / export151226993011 |
| [发布及独立匿名下载](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/49161992739) | 49161992739 / publish151233066413 / independent-public-verification151233760356 / export151234465314 |

[实际回归命令](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/blob/982b2afc37b01d98be4808d42e6841f33bbc5bae/.github/workflows/p091-checks.yml)、[原始XML/日志/Lint归档](test-results/accepted-49152138329/raw-test-reports.zip)、[独立统计](test-results/accepted-49152138329/independent-summary.json)、[真实地图与POI](test-results/accepted-49152138329/results-p09.json)、[七项新增入口/Locale测试及E2E](test-results/accepted-49152138329/results-p091.json)、[原始ZIP和永久导出交叉核对](test-results/accepted-49152138329/original-vs-permanent-crosscheck.json)。

真实地图105834033 bytes，SHA-2565412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e，JVM/Android测试前后相同。原道路案例提取2385节点、2620线段、641道路Way，186点/5249.371米道路路线；整图67808块、101504个POI，冷索引58285ms、缓存查询372ms，完整无匹配与缓存均实际验证。本轮入口案例真实从路线库Create开始，地图点击后通过编辑器精确替换三点、增加途经点，187点/5145.366908米/2道路段，保存返回、重开、静态地图及选择原跟随通过。

68张Debug原图全部实际审查：20张联系图、另核8张全尺寸道路预览、3张横屏关键原图及额外英文P08库图。[逐张原始哈希与审查](evidence/release-redo/visual-review-982b2afc.json)。四主题明暗、空/有路线、320dp/360dp/横屏、中文1.3字号及zh-CN/英文通过应用UI技术审查；小屏规划/详情原生滚动，横屏左地图/右控件、底部两个库入口并排，地图>160dp断言保留。初始视口下方的控件需滚动，不冒称始终同屏；系统栏保持原Android行为。

## 固定签名、实际覆盖升级与签名图审查

原protected android-release固定密钥完成优化构建，临时JKS在RUNNER_TEMP并已清理；未生成新密钥、改证书/密码或将密钥放入Git/Artifact。实际APK除Actions的apksigner/zipalign/analyzer检查外，另由只读工具核对V2签名及内容摘要、固定证书、二进制Manifest、非debuggable、全部存储ZIP项对齐、CRC、无.map以及相同权限/minSDK/targetSDK。

独立API35先使用原公开P090 APK：6784、3399948 bytes、SHA-256308135d3aa297ba88c13e8c4ff55ae73d3debdad3908ba4372a12e5ce889796b，源码57bcab439ae46e302ab4b3dd2798b4b500055529；随后对新6785执行adb install -r，实际输出Success。未卸载、pm clear或清空数据，未以P081替代基线。

运行器从设备实际拉取SQLite，integrity_check=ok，计算原始文件及逐行摘要；即时DB文件SHA、行SHA、schema43、2条运动/88轨迹点/80心率样本、原私有路线/GPX/地图文件、原始偏好字节、地图选择、原已选路线及公开GPX完全一致。原地图105834033字节及SHA保留。

随后实际签名APP显示历史地图/速度/原始心率/独立Canvas，打开原GPX分享选择器并实际导出40点GPX，使用旧路线跟随。再从库Create进入规划、精确回读坐标、核对三个Java格式化标签（包括117.4233515正确显示117.423352），真实道路规划、保存返回、重启重开、选择新路线并开始/暂停跟随。最终原DB行/计数、地图、GPX和原路线文件仍保留；仅显式测试增加1条规划路线并改变选择，不把这次用户操作误报成升级丢失。

35张实际Release原图全部查看：8张联系图覆盖32个四主题明暗的历史地图/速度/心率/Canvas，及3张规划图联系图和3张全尺寸原图。[实际签名像素审查](evidence/release-redo/signed-visual-review-49158848771.json)。最终跟随图确为主动暂停后的PAUSED、距路线0.2米，不冒称活动跟随截图。签名原生会话为英文；中文由同源码原生Locale/大字号测试及实际Release资源ID映射补充，不声称额外签名中文会话。

[原始签名报告完整ZIP](test-results/signed-49158848771/original-signed-reports.zip)、[原始升级收据](test-results/signed-49158848771/p091-upgrade-retention.json)、[独立字节/摘要复核](test-results/signed-49158848771/independent-technical-inspection.json)、[实际资源ID映射](test-results/signed-49158848771/independent-resource-mapping.json)、[build-info](test-results/signed-49158848771/build-info.json)、[签名](test-results/signed-49158848771/signature-verification.txt)、[对齐](test-results/signed-49158848771/zipalign-verification.txt)。

![实际固定签名道路规划](evidence/release-redo/signed-ui-49158848771/p091-signed-real-road-preview.png)

## 合并、公开发布和匿名下载

[正常合并及逐树核验](evidence/release-redo/normal-merge-and-tree-verification.json)：PR #10正常merge，父提交为原fb04集成头与已审查da688c8c头；实际源982b为祖先。src、版本、台账、Gradle、Proguard和Wrapper与APK源逐树相同。开发分支保留，main未推送，无强推、历史重写或分支删除。PR #7仍Open Draft，其head只随它使用的已授权集成分支自然前进，未手动编辑/合并/关闭。

源码与实际签名产物分别审查后，独立发布审批绑定实际APK、正式Artifact及35个原图哈希。按p091_publish.py先创建新Tag、Draft上传22个原资产，逐项核对上传digest及实际下载字节后才公开；draft=false/prerelease=true/make_latest=false。发布流程signed作业明确SKIPPED，未重建/重签；该作业跳过不混入测试统计。

全新独立Runner只取得预期JSON收据，重新用无Authorization的urllib请求公开Release APK和111MB源码ZIP，检查实际大小/SHA、证书、版本、非debuggable、对齐/ZIP、自动Tag源码ZIP CRC、注释Tag目标及P081 Latest Stable。未以认证的Artifact下载代替匿名APK下载。当前独立Cloud环境又从公开URL匿名下载HTTP200、核对相同65c018a8...字节及V2证书/Manifest。两个环境均无签名密钥参与。

[原始发布收据](test-results/publication-49161992739/publication.json)、[全新Runner原始匿名收据](test-results/publication-49161992739/independent-runner-public-receipt.json)、[独立Cloud匿名收据](test-results/publication-49161992739/independent-cloud-anonymous-receipt.json)、[最终公开资产/历史复核](test-results/publication-49161992739/final-public-history-and-assets-check.json)。22个公开资产的大小和服务器digest与原封存Artifact完全一致；24分支、18Tag中原17Tag对象保持，原17个Release及所有资产不变，P081仍Latest Stable。永久导出的原始公共收据还与原Artifact逐字节相同，导出本身没有内嵌Artifact引用，不伪造该字段。

## 原始Artifact身份及历史隔离

| 原始Artifact | ID / bytes | 完整ZIP SHA-256 |
|---|---|---|
| 精确源完整回归 | 16695135331 / 180277666 | 2b90936abb31ff5843795230abfb80f99905fb34427d4fbd57593a599aed17ac |
| 全新正式签名候选 | 16694628780 / 136386810 | 199b93392e0adcacc831de48c63f7b9b982d8dc0a2bee6cca42ceff938eeec03 |
| 原始签名报告 | 16695336757 / 12189038 | e612c1a43e05e29adf4d0fc8607615f78e832ee596c1e427536fda34018a2890 |
| 发布收据 | 16696775358 / 3305 | 2e7083f21f1fb3b73ab2784fbda4129eb5a00ce46e77d2df5589c8ce1553df3e |
| 独立匿名验证收据 | 16696670728 / 13703 | e4c84270e101c479f2e25f0c6b7160dd5df0d3e3fd171df84c223db6a0c87606 |

以上整个ZIP均实际下载核对API checksum、大小、源码/流程SHA、Run及CRC，未仅凭CI绿灯或文件存在通过。原始XML、失败/取消报告、原PNG及清单保留；CI90天原Artifact之外，原始报告/PNG另存永久证据分支和本目录归档。[永久测试导出](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/blob/delivery/p0-9-1-ci-evidence/runs/49152138329-1/evidence.zip)、[永久签名导出](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/blob/delivery/p0-9-1-ci-evidence/runs/49158848771-1-signed/evidence.zip)、[永久公共收据](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/blob/delivery/p0-9-1-ci-evidence/runs/49161992739-1-public/evidence.zip)。

错误审批13a11/run49108472678当时已失败，按非正式撤回，UNACCEPTED16674037330永不使用。后续签名失败49140366399、主动取消49150873395也不用于交付，完整原报告及原因保留。修复真实发现的多行输入残留和Python/Java半位舍入验证差异后，重新执行当前精确源完整测试、签名和全部验收，不改原始坐标/算法/限制，不删除断言或新增Skip。测试内P0.8.1命名为历史夹具标签，实际安装基线始终P090/6784。

## 审核身份、遗留CI与真实设备限制

用户明确委托「参考之前的版本，由你完成审核。」本轮是Codex用户委托Agent技术审查，independentHumanReview=false；未冒充独立人工。GitHub审查为COMMENT Review6322075157；源码和签名/发布记录分别绑定原始Artifact/APK和实际图像。原报告生成时的PENDING/BLOCKED保留原始语义，后续实际审批另有时间与哈希记录，不修改原证据制造通过。

遗留P0.8阶段CI Run49161244942在合并后因旧字节锁拒绝P071NavigationTest的两个Activity根重建等待保护，在任何构建/测试前停止，后续always步骤因未下载fixture又报缺文件。所有原断言、动作和超时保留，严格负例拒绝删断言/放宽；原P071已包含于当前API35完整通过。旧P08流程在P090集成时也已因旧版号锁拒绝新版本；未改它的历史约束、屏蔽错误或计为通过。本轮使用已完整通过的独立P091门禁，不宣称所有历史代际工作流绿色。[原始失败日志](test-results/legacy-p08-after-merge-49161244942/original-job.log)、[处置](test-results/legacy-p08-after-merge-49161244942/disposition.json)。该遗留CI路由/契约限制仍保留。

所有安装、GPS/HR/GPX/路线保留证据来自独立API35模拟器受控历史夹具，不是用户真机数据，也不能证明真实GNSS或BLE连接。真实手机GNSS、BLE心率带、OEM后台、电源管理、户外手势/道路实际通行和长期稳定性均NEEDS_DEVICE_VALIDATION；[40-device-test-checklist](40-device-test-checklist.md)物理项目仍未勾选。

本地Git读取曾产生磁盘不足，已仅清理无索引的失败临时pack与可从仍保留完整ZIP重建的重复展开副本，核对实际Git对象哈希；未删历史、索引pack或任何原始归档，未影响CI/签名APK。所有最终报告更新为文档提交，不重建、重签、移动Tag或替换发布资产。Tag/源码ZIP与其中发布前文档是冻结源码快照，最终交付状态以本报告、build-info和公开原始收据为准。
