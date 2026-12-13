# Runner Gardenia P0.8.0 独立交付报告

**P0.8.0 已交付。** [公开APK](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.8.0/RunnerGardenia-P0-Release.apk)；[独立Pre-release](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/tag/test-p0-v0.1.0-p0.8.0)。已完成固定签名、真实API35 P071无损覆盖升级、633张源码与124张签名截图实际视觉审查、工作流公开发布及独立匿名下载复验。产品不包含测试地图。

## 唯一版本与源码身份

| 字段 | 最终实测值 |
|---|---|
| Application ID | com.fox.runner |
| versionName / versionCode | v0.1.0-p0.8.0 /6782 |
| 产品/APK源码Commit | `c14512c1f13b12a884923007a45c87a8214e31c6` |
| src/main树 | `6440869fc6790135b6218a92e323c2bbb3798ae5`，与原44f6b9d相同 |
| Annotated Tag | [test-p0-v0.1.0-p0.8.0](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/tag/test-p0-v0.1.0-p0.8.0) |
| Tag对象 | `e09326546dd108aed773e8d45e6b321bd5ee30d5` |
| Tag解引用Commit | `c14512c1f13b12a884923007a45c87a8214e31c6`，与APK源码相同 |
| 签名工作流Commit | `c9fd5e23c819956f7fd37229f67545841a09c50f`，只含审批/docs |
| 发布激活Commit | `3dae2fb020cf020fd2d8647fbf6b5805b4362443`，只含审批/docs |
| 最终交付HEAD | 包含本报告的最终文档提交；不是APK源码，最终回复另列完整SHA |
| APK文件 | RunnerGardenia-P0-Release.apk，唯一正式Release APK |
| APK大小 | 3350432 bytes |
| APK SHA-256 | `ba9ff8a514f694b884e65490c9312eb3b9fc97e1fb4317a6599f94ccacbc0c6e` |
| 固定证书SHA-256 | `E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22` |

正式Artifact `16581155424 / RunnerGardenia-P08-Release-48888101979`，23363019 bytes，ZIP SHA-256 `a4791e459a28c09a4a3266b9f06dd3b14d33146773c2d4e393f38fd6ed9a5f68`。原固定JKS仅在既有android-release临时目录恢复并清理；没有新建/更换密钥。官方apksigner、ZIP alignment、R8和资源优化均实际通过；独立RSA APKv2签名与全包内容摘要检查通过。实际Manifest和组件已核对，无INTERNET权限、无测试.map、应用唯一TrackRecordingService和schema43不变。

## 完整F与原生截图

最终源码的[F运行48875038309](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48875038309)成功。Artifact `16574762386 / P08-phase-F-48875038309-1`：255948231 bytes，原ZIP SHA-256 `aa0f73e47af6a444633a6ecec810f794b1b7730b5b82c02d9ce2d5bec7b67531`。已独立下载原始ZIP、核对CRC/每个文件/源码版本和原始JUnit，按原源码重放门禁成功。

原始build.log确认Debug构建、不可发布的无签名优化Release检查、Debug与Release两种完整Lint任务实际执行成功。后续正式固定签名Release由独立签名运行构建；远端版本台账、Tag和Release再次检查6782分配唯一，未覆盖历史版本。

| 套件 | Tests | Executed | Passed | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|---:|---:|
| API35完整原生 |591|590|590|0|0|1|
| Gradle JVM |308|308|308|0|0|0|
| Python辅助 |231|231|231|0|0|0|

唯一历史Skip `TrackRecordingServiceStateMachineTest.recording_stopGPS_noop` 保留且不记执行。117阶段子集、导航18项和GPS/BLE47项均来自完整原生集合，不重复累计。8冷启动、8事务终止及1次FOLLOWING进程恢复有不同PID收据。GPX1.1/SAF/路线库/地图/跟随、原运动GPS/BLE、数据库/权限/生命周期均纳入原始门禁。

633个源码PNG路径及SHA完整核对，625种不同像素、78联系表全部实际审查，另10原图检查；无阻断视觉问题，逐项记录见[27号报告](27-rgb565-F-evidence-and-visual-acceptance.md)。生产主树及原有820个main/test文件与最初44一致；历史设置/导航/签名观测失败及最小夹具/观测修正全部有独立报告、原始日志/XML/PNG，未削弱原断言或删除测试。

## 固定签名、覆盖升级和签名版本验收

[签名运行48888101979](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48888101979) attempt3实际成功；前两轮Maven HTTP429在编译前失败，原始日志保留并不计成功。已下载正式Artifact、逐项核对全部载荷摘要和原始收据。API35先安装真实已发布P071 APK（6781，SHA-256 `1c68922da5052c8b9dc224194e719116ccfafd616905f00d6909b837ebd82759`），建立合成保留数据后，真实`adb install -r`升级到6782；未卸载或清除数据。

升级前后schema43、原历史运动、GPS点、两条原始心率样本及行摘要、GPS来源/采样/BLE设置、主题/单位/速度偏好及XML摘要、原地图105834033bytes/SHA-256 `5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e`、inode/uid、地图索引/选中项全部一致。仅使用一次性模拟器合成记录，不访问用户真实运动数据。

实际签名APK运行88原生页面、原导航根返回/重新选择、4合成地图、7真实地图、25路线场景。124原始PNG/XML/SHA和聚焦窗口均核对，全部实际像素审查，无阻断问题；八主题组合、SAF/路线库/详情、FOLLOWING/PAUSED/继续/结束、进程死亡PAUSED且明确继续、共享现有GPS定位点及手动平移/不抢回/重新居中/重建、正式运动与跟随独立均通过。结束跟随保留运动，结束运动保留路线。详见[28号报告](28-signed-upgrade-and-visual-acceptance.md)和[evidence/signed-final](evidence/signed-final)。

## 发布与独立匿名验证

[发布运行48897545506](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48897545506)的`publish`及`independent-public-verification`均成功。只由既有p08-release.yml复用批准的不可变正式APK，未重新编译/签名，未手工Tag/上传资产。Annotated Tag的注释绑定源码、版本、APK和证书摘要；所有19个公开资产的大小/摘要和正式载荷相符，发布前后工作流逐一下载校验，Pre-release非Draft且非Latest。

独立全新runner不访问签名密钥、无Authorization下载公开APK，重新核对身份、大小、SHA和apksigner成功。本Cloud也已另行匿名HTTP200下载同一公开资产，字节与正式Artifact APK完全一致，独立APK内容和证书密码学检查通过。下载验证渠道为公开GitHub资产API；向用户提供的公开浏览器APK链接如报告开头。收据见[evidence/publication-final](evidence/publication-final)。

发布Artifact `16581541982 / P08-publication-48897545506`：3486 bytes、ZIP SHA-256 `19467ea2d8f3befb2c67f5409a41d22623e4e8ec703dfee0d225815a31f058ba`；独立验证Artifact `16582201588 / P08-independent-public-verification-48897545506`：521 bytes、ZIP SHA-256 `f59da91e2efe9b18942bfcf86138157ce2bdf0054a797cd0fceb4df6e942323b`。两者均独立下载、CRC、源码/运行ID/版本/签名及原始JSON逐字段核验通过；原ZIP和三个实际作业完整日志永久保留。公开APK资产ID为867730754，下载没有使用Authorization或签名密钥。

13历史产品Release/121资产、42保护引用及P071源码/Tag/APK不变。PR7继续Open/Draft、base为fix/p0-7-1-navigation-backstack，不合并。本P08原分支保留所有后续提交和历史失败；没有reset/rebase/强推。

## 地图来源与遗留边界

四原始分片和重组地图的独立大小/摘要、manifest、ATTRIBUTION/ODbL均保留[14号](14-original-map-restored.md)、[15号](15-persistent-map-fixture.md)和[evidence/map-restored-2026-12-11](evidence/map-restored-2026-12-11)。持久化[test-data-mapsforge-5412067262da](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/tag/test-data-mapsforge-5412067262da)独立于产品发布，固定URL/长度/SHA每次下载与测试后均校验；原始地图不改、不进入APK和普通Git。

交付范围内无未解决阻断。真实手机GNSS、BLE射频/物理心率设备、OEM后台/手势及真实微信继续 `NEEDS_DEVICE_VALIDATION`；模拟器合成GPS/BLE不冒充硬件验证。P0.9的道路寻路、自动重规划、语音转向和POI搜索未纳入本轮。
