# P0.8.0 固定签名、真实覆盖升级和124张签名截图验收

已审查源码 `c14512c1f13b12a884923007a45c87a8214e31c6` 经[固定签名运行48888101979](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48888101979)实际完成签名、API35覆盖升级及完整签名运行门禁。工作流提交 `c9fd5e23c819956f7fd37229f67545841a09c50f` 仅包含视觉审批与docs，生产主树仍 `6440869fc6790135b6218a92e323c2bbb3798ae5`。本报告确认签名候选交付门禁通过；公开产品发布与独立匿名下载仍待后续工作流，当前尚未交付。

| APK身份 | 已独立核验值 |
|---|---|
| 文件 | RunnerGardenia-P0-Release.apk，唯一正式Release APK |
| Application ID | com.fox.runner |
| versionName / versionCode | v0.1.0-p0.8.0 /6782 |
| 大小 | 3350432 bytes |
| SHA-256 | `ba9ff8a514f694b884e65490c9312eb3b9fc97e1fb4317a6599f94ccacbc0c6e` |
| 固定证书SHA-256 | `E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22` |
| 官方检查 | apksigner、ZIP alignment、R8与资源优化实际通过 |
| 独立APK检查 | APKv2 RSA签名及全包内容摘要、对齐通过；正式APK无测试.map和INTERNET权限 |

正式Artifact `16581155424 / RunnerGardenia-P08-Release-48888101979`，23363019 bytes、SHA-256 `a4791e459a28c09a4a3266b9f06dd3b14d33146773c2d4e393f38fd6ed9a5f68`。原始ZIP通过HTTP/大小/摘要/CRC、安全路径和全部ARTIFACT-MANIFEST成员摘要复核。正式APK与此前本轮Candidate字节完全一致。原始build-info、升级收据、原生页面和导航证明、路线场景、PNG/XML及完整Gradle/运行日志保存[evidence/signed-final](evidence/signed-final)。APK和含APK的正式ZIP不进入Git。

## 覆盖升级和持久化

使用已发布P071原APK（6781，SHA-256 `1c68922da5052c8b9dc224194e719116ccfafd616905f00d6909b837ebd82759`）在一次性AOSP API35设备上建立合成保留数据，随后真实`adb install -r`升级到6782。未卸载、未pm clear、未清除应用数据。原始前后收据逐字段一致：schema43、1条历史运动、1个原GPS点、2个原始心率样本及其行摘要；GPS来源/采样、BLE配置、单位/速度/主题偏好及原XML摘要；原地图105834033bytes、完整SHA-256 `5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e`、inode/uid、地图索引和选中项。测试fixture和应用保留地图分别核验，未访问真实用户数据。

实际SAF GPX导入后删除源文档，独立路线仍保留。空闲跟随不建立运动；新进程恢复PAUSED且不恢复旧Fix/进度，用户显式继续。正式运动与路线跟随共同运行，结束跟随保留运动，结束运动保留路线及跟随状态。真实模拟器GPS持续采样，保留原GPS/心率历史、schema43、原私有地图及GPS来源/采样设置。静态地图真实位置、手动拖动后不抢回、显式重新居中和Activity重建有PNG/XML及精确RGB565点位/几何证明，未降低原10命中/8像素/40像素约束。

## 签名截图实际审查

124个原始PNG及其XML、SHA-256、实际聚焦Activity均核验：88项原生页面、4项合成地图（明确标为合成）、7项真实原地图及25项P08签名路线场景。122种不同像素在15张联系表全部实际打开审查；完整逐路径批准在publication-approval.json，具体逐组发现、摘要与补充原图检查在review清单。四主题八配色、原历史/心率/GPS/设置、SAF预览/路线库详情、跟随/暂停/恢复/结束/新进程PAUSED、真实地图位置/平移/不自动居中/重新居中/重建、正式运动与路线相互独立均审查，无阻断视觉问题。没有沿用Debug或历史失败签名截图代替本轮审查。

另实际打开6张关键原图：Neon浅色心率卡片、暂停详情、新进程PAUSED、静态重新居中、320dp大字体和运动结束保留路线。详情底部元数据属于可滚动视口，原生XML确认与固定操作栏不重叠；首页状态标签与ROUTES按钮的边界分别结束/开始于x817，排除了缩略图中的疑似遮挡。大字体按钮完整换行，地图画布相应缩小，署名及缩放控件完整。结束运动后明确显示Ambiguous match与最后可靠35%，没有伪造新的匹配进度。原导航34次根返回均真实进入后台并显式重选首页，独立收据已核验。

原始签名报告ZIP `16580750660` 为29453636 bytes，SHA-256 `dd38ba1e0185c070a8a094256d7a5219e4831772f3200e417eb4e82f85a543a7`，320成员CRC通过；原升级前后JSON与正式收据逐字段一致。R8 mapping实际摘要 `2e713ec98bb998864bcba6aea91617122a814eca6865af1ceda7b048cf23acbf` 与build-info相同。原ZIP永久保留在证据目录，只有既有31字节损坏地图负例，不含APK、密钥或105834033字节原地图。

## 原始失败与本轮测试统计

本签名运行attempt1和attempt2在编译依赖下载阶段遭遇Maven Central HTTP429，未产生可接受APK或执行运行验收；两次完整失败日志、首个成功approved-tests日志及独立只读可用性探测保留[evidence/signed-current-build-attempts](evidence/signed-current-build-attempts)。仅在确认外部HTTP429后对同一不可变工作流job有界重试；attempt3才完成实际签名/升级/124图，不修改依赖、测试断言、源码或固定密钥。历史18/19/26号签名失败证据继续保留。

最终F原始证据仍为[27号报告](27-rgb565-F-evidence-and-visual-acceptance.md)：API35 Tests591/Executed590/Passed590/Failures0/Errors0/Skipped1；JVM308/308；Python231/231。唯一历史Skip为TrackRecordingServiceStateMachineTest.recording_stopGPS_noop，未冒充执行。117阶段子集、18导航、47GPS/BLE不重复累计。633源码图实际审查已完成；本124签名运行图独立列出，不冒充新增JUnit用例。

只通过现有工作流使用原固定密钥，未新建JKS。签名与产品发布审批分别绑定源SHA和不可变Artifact。后续publication标记提交仅允许其审批JSON及docs，不重新构建或签署APK，不手工创建Tag/上传资产。PR7保持Open/Draft不合并；历史P071及其他版本资产、原地图来源/manifest/署名全部保留。真实GNSS、BLE射频、OEM后台/手势和真实微信仍 `NEEDS_DEVICE_VALIDATION`，模拟器合成输入不等于真实硬件验证。
