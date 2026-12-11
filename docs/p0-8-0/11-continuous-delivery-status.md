# 最终更新：P0.8.0 已独立交付

**DELIVERED — 公开Pre-release和独立匿名下载验证均成功。**

[公开APK](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.8.0/RunnerGardenia-P0-Release.apk)；[Pre-release](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/tag/test-p0-v0.1.0-p0.8.0)；[完整最终报告](29-final-delivery.md)。

最终产品/APK源码和Tag解引用 `c14512c1f13b12a884923007a45c87a8214e31c6`；主树 `6440869fc6790135b6218a92e323c2bbb3798ae5` 与最初44不变。v0.1.0-p0.8.0 /6782，com.fox.runner，schema43。APK 3350432 bytes /SHA-256 `ba9ff8a514f694b884e65490c9312eb3b9fc97e1fb4317a6599f94ccacbc0c6e`；固定证书 `E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22`。最终文档HEAD与产品源码区分。

E已验收；最终F运行48875038309成功，原始XML/完整ZIP复核成功，API35 591 Tests/590 Executed/590 Passed/0 Failures/0 Errors/1指定历史Skip，JVM308/308、Python231/231；633源码图实际审查完成（27号）。签名运行48888101979成功，实际P071 install-r升级/原GPS心率历史与地图设置无损保留、124签名图实际审查完成（28号）。发布运行48897545506的publish和independent-public-verification均成功；annotated Tag、非Draft/非Latest Pre-release、全部公开资产和再次匿名APK大小/SHA/签名核验通过。

10/12及全部后续历史阻断/失败报告和原始证据保留；13历史产品Release/121资产、42保护引用保持，PR7 Open/Draft不合并。原始地图来源/署名与105834033bytes/SHA不变且不入APK。真实手机GNSS/BLE/OEM/手势与真实微信仍NEEDS_DEVICE_VALIDATION；后续P0.9未扩围。

以下完整保留历史过程，不能代替以上最终状态。

# 当前更新：固定签名、真实覆盖升级及124签名截图已接受，激活发布

**SIGNED_UPGRADE_AND_124_VISUAL_ACCEPTED — 正在激活公开发布，尚未交付。**

E已验收（16号），最终源码 `c14512c1f13b12a884923007a45c87a8214e31c6` 完整F/原始XML复核/633图已接受（27号）。API35 591 Tests/590 Executed/590 Passed/0 Failures/0 Errors/1指定历史Skip，JVM308/308、Python231/231。原始生产主树与44不变。

固定签名运行 `48888101979` attempt3成功；原证书、实际APK、P071 install-r无损升级、schema43/历史GPS和原心率/地图/配置保留、88原生页面、原导航、真实原地图和25路线场景均通过。正式Artifact `16581155424` 已独立下载核验，124签名PNG全部实际视觉审查通过，见[28号报告](28-signed-upgrade-and-visual-acceptance.md)和逐项清单。APK `3350432` bytes /SHA-256 `ba9ff8a514f694b884e65490c9312eb3b9fc97e1fb4317a6599f94ccacbc0c6e`。attempt1/2外部Maven429原始失败不计成功且保留。

当前只激活现有工作流公开发布已接受的唯一APK；目标test-p0-v0.1.0-p0.8.0的annotated Tag、非Draft/非Latest Pre-release及independent-public-verification尚待真正完成，尚无本报告可宣称的公开交付。所有历史报告、失败证据、分支/Tag/Release资产保留。PR7 Open/Draft不合并；真机GNSS/BLE/OEM继续NEEDS_DEVICE_VALIDATION。

以下是保留历史过程，不能代替以上当前状态。

# 当前更新：最终 F 原始证据与633图已接受，激活签名（2026-12-11）

c14512c1f13b12a884923007a45c87a8214e31c6的完整F运行48875038309成功。原Artifact16574762386（255948231bytes/SHAaa0f73e47af6a444633a6ecec810f794b1b7730b5b82c02d9ce2d5bec7b67531）独立下载、CRC、原JUnit和完整门禁重放通过；API35 591/590/590通过、0失败/错误、1原历史Skip，JVM308、Python231。633路径和摘要全部核验，625种不同像素在78联系表实际审查，另10原图复核，无视觉阻断。生产主树与44相同，原820文件不变；原地图摘要和历史资产不变。详见[27号验收报告](27-rgb565-F-evidence-and-visual-acceptance.md)。当前只激活该源码固定签名；本轮签名、P071无损升级、124签名图及公开Pre-release/匿名验证仍待完成，尚未交付。以下为保留历史过程，不能作为当前状态。

# 当前更新：保留4cbe F成功，修正签名像素格式观测后重新F（2026-12-11）

签名运行48866699077整体失败：真实PNG存在居中紫色GPS点，但观测器把RGB888输入色误作Mapsforge默认RGB565输出色。已用原图、独立Pillow/原解码器和官方0.25.0源码确认，精确RGB565修正保留原10命中/8像素及全部其他断言，新增6项负例/格式回归，本地231/231通过。原固定签名APK、P071安装-r前后相同数据收据、88页及其他部分成功不冒充整体通过。原Artifact16569780111/23133451bytes/SHA2185b58645b345ea2abd3d5651489057783c8254e35ef2397060789554eab4b5及全部失败现场保留signed-attempt3。4cbe完整F和633图继续作为历史成功，产品主树未改；新源码须完整F/新633图/重新签名升级和124图后才可发布。当前审批关闭，尚未交付。见[26号报告](26-signed-rgb565-observation-correction.md)。以下为保留历史。

# 当前更新：最终 F 原始证据与633图已接受，激活签名（2026-12-11）

4cbe69b6a337a0c4757f9d1face4ca9f88e3a7b1的完整F运行48850702382成功。原Artifact16562119682（256035836bytes/SHA31c3340aecac1eeaf89d780562b120f1264af47f04cd22369f77dd1086c7c69b）独立下载、CRC、原JUnit和完整门禁重放通过；API35 591/590/590通过、0失败/错误、1原历史Skip，JVM308、Python225。633路径和摘要全部核验，627种不同像素在78联系表实际审查，另7原图复核，无视觉阻断。生产主树与44相同，原820文件不变；原地图摘要和历史资产不变。详见[25号验收报告](25-final-F-evidence-and-visual-acceptance.md)。当前只激活该源码固定签名；本轮签名、P071无损升级、124签名图及公开Pre-release/匿名验证仍待完成，尚未交付。以下为保留历史过程，不能作为当前状态。

# P0.7.1 → P0.8.0 连续任务交付状态（2026-12-11，恢复进行中）

## 当前结论：导航环境系统方向被后续写入覆盖，固定测试Activity视口后重新F；尚未发布

c13c6b3运行48847136837导航17/18，完整591未执行。T16原生日志确认系统user_rotation在竖屏就绪后0→1，应用requestedOrientation=-1，UiAutomation flags一直0，写入来源尚未确定。原ZIP 5129714 bytes/SHA f8d22ab193d34b55bf8cf1082a101aab067ed6aab57903bf1432024fbfe18fa7及全部XML/logcat/日志保留attempt9。新夹具仅对普通P071四根Activity固定竖屏视口，保存/恢复原请求；T14真实旋转和原90%点击约束均保留，产品主树/原820文件不变，本地Python225通过。新源码仍须导航18及完整591、633图、签名升级和公开发布全部门禁，见[24号报告](24-native-navigation-viewport-fixture.md)。

d772592运行48830972152 attempt2实际API35原XML为591 Tests/590 Executed/590 Passed/0 Failures/0 Errors/1历史Skip，JVM308和Python225通过，所有实际持久化/进程步骤通过。原590项身份和结果逐项与44原ZIP一致，仅新增设置返回1项实际通过。最终汇总仍固定590/589，漏同步而拒绝；只将精确要求提高591/590，原Skip/断言不改。原Artifact16556081121/254033138 bytes/SHA 3e1f065bbbd723113912aa8a4fc0a96d6947169e6ecc38cee9ac03ac73efeb62保留attempt8。修正校验器在独立副本重放完整门禁通过，633PNG摘要全部匹配，但不是新CI成功/视觉审查/签名许可。新的最终源码须重新完整F和633图实际审查，见[23号报告](23-native-regression-count-correction.md)。

d772592运行48830972152首轮设置4/4、生命周期2项、冷启动8项、原导航18/18通过；GPS/BLE47中1项因模拟器蓝牙系统进程HCI Hardware Error 0x42崩溃而失败，对话框被关闭、原断言失败。原ZIP 6424502 bytes及SHA/CRC、XML/logcat/完整日志保留attempt7。完整591未执行；仅同一不可变源码整个job在新runner重试attempt2，未改产品/原测试断言，无测试内自动重试。不得把首轮失败算通过；全部后续门禁及交付仍待完成，见22号报告追加事实。

6d6a975运行48827265840导航专项17/18，T16在开始竖屏后约0.605秒又转为横屏，首次方向基线不足，完整591未执行。原ZIP/摘要/XML/logcat/完整日志/失败PNG保留attempt6，当前新增只读UiAutomation及Activity方向诊断，原T01～T18断言和产品代码不改，见22号报告追加事实。

1b6ff36完整运行48812074448原生591 Tests/590 Executed/589 Passed/1 Failure/0 Errors/1历史Skip；JVM308和Python225通过。原设置/新增返回、独立权限已经实际通过；唯一失败是原T16在继承横屏环境时暂停按钮未满足原90%可见点击约束。已打开原2400×1080截图并对照聚焦1080×2400通过记录；只隔离测试方向，T14原真实旋转和全部原断言不改，主树不变。原始141582946字节ZIP/摘要/XML/logcat/日志/PNG完整保留attempt5，新完整F及后续交付均待完成，见[22号报告](22-native-navigation-display-isolation.md)。

eae0428运行48807697669原设置3项及新增重复返回1项已由原XML独立确认4/4，通过真实RESUMED+窗口焦点后Back正确。整轮在原权限脚本的Runner组件身份检查处失败，权限用例0执行、完整591未执行；原ZIP/原始日志/收据归档attempt4。仅修正为设置专项和完整F显式启用同步Runner，其余独立流程默认保留原TestRunner，原权限门禁和断言不改。新完整F及后续交付仍待完成，详见21号报告追加事实。

091b5b3诊断运行48805886311捕获失败调用时设置页CREATED、无焦点、回调队列为空：waitForIdleSync并不保证父页面真实恢复。此前产品优先级推断不成立，产品设置页已恢复原实现，全部原有820个主源码/测试文件逐字节一致；新增测试Runner仅对两项设置返回测试等待真实RESUMED+焦点，超时明确失败，原断言不改且新增就绪断言。新原生完整F/633图/签名124图/发布均待完成，见[21号报告](21-settings-return-synchronization.md)。

e40a201的后续运行48803956935在设置前置4项中失败2项，onPostResume调整未解决问题，全量591未执行。原始Artifact16535025367已独立核验并保存。当前新增调用时生命周期/窗口焦点/回调队列日志和实际依赖取证，原断言不变，不能提前接受修复。

709abc3完整F运行48792977175失败：原生590 Tests/589 Executed/588 Passed/1 Failure/0 Errors/1历史Skip；JVM308/308、Python225/225通过。原设置P05SettingsHubTest第67行在设备子页返回后未回到设置首页；原ZIP/XML/logcat/日志全部保留。仅修复设置Activity内部Back恢复后的优先级，原共享导航及原有222个测试文件不变，新增重复返回回归。新源码必须重新完整F、原始证据与633图视觉审查后才能签名，见[20号报告](20-settings-return-regression-and-F-retry.md)。

44f6b9d的历史F运行48749734701与633图验收真实成功（17号）。48784798984使用原固定证书签名并实际install-r，两轮整体验收分别失败于已修复的GPX临时文件观察、ElementTree叶节点误判（18/19号）。当前两项审批未批准，尚无正式可接受Artifact、产品Tag/Pre-release或公开P08 APK；25个新增签名场景/124图仍须完成。原分支和PR #7 Open/Draft保留，不合并。

四个本次原始二进制附件已逐片校验、按原工具依序重组，系统 sha256sum 独立确认 **105834033 bytes / 5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e**。原 manifest 和 attribution 字节保留。原地图恢复的门禁已解除，不能再将此前32MiB附件限制描述为当前状态。之前资源缺失/过期的失败记录保留在10、12号历史报告，旧13号原文保存在phase-F证据目录。

长期测试资源为独立[Mapsforge 测试数据 Pre-release](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/tag/test-data-mapsforge-5412067262da)，非 Latest、没有 Android 版本号、不是产品P08发布。原始地图/manifest/署名/ODbL/说明/摘要六项资产已从公开API匿名下载并逐项核验，Actions也已实际取得。固定版本、URL、长度和摘要写入 .github/p08/map-fixture.json；每次下载与测试结束后重验，不依赖短期Artifact或缓存，不入普通Git或产品APK。详见[原始地图恢复](14-original-map-restored.md)、[持久化资源报告](15-persistent-map-fixture.md)。

阶段 E 已接受实际源码 **874d5c2c0225671069ec06903cd7e148d6b23e5a**；[运行48739436997](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48739436997) 完整Debug/无签名优化Release、两种Lint、JVM308/308、Python207/207、API35 Tests117/Executed117/Passed117全部通过，Failures0/Errors0/Skipped0；8+1外部进程验证、下载/测试后原图SHA和实际3种动画比例0/91张P08图配色门禁通过。已独立核验原始ZIP大小/SHA、逐名检查原始XML并按历史源码重新运行原始门禁成功。已实际打开全部116张新原生PNG（13联系表/113种不同摘要）并补查六张关键原图，前轮两张启动/过渡窗口问题已修复，无新视觉阻断。[16号阶段E验收报告](16-phase-E-recovery-acceptance.md)与evidence/phase-E/acceptance.json绑定源码/运行/原始Artifact/全部逐图摘要。自动进入F，不再等待阶段确认。

上一候选 **159bc8b436737725a57e6b4dd21431f879c54663** [运行48735712815](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48735712815) 自动化全部通过：Python203、JVM308、API35 Tests116/Executed116/Passed116、Failures0/Errors0/Skipped0；8+1外部进程恢复和原地图测试后摘要通过。原始ZIP大小/SHA独立核验并按历史源码重跑原始XML门禁成功。实际查看全部116张PNG（13联系表、113种不同摘要）发现两张路线库截到空白启动窗口或过渡叠层，**视觉门禁拒绝接受**。错误地图文案和可见Mapsforge/OSM署名修复已在像素中确认。attempt12保留原ZIP、完整日志、原始XML和逐图审查，后续修复只关闭测试设备动画、断言实际比例为0并检查每张P08图根背景色；没有修改P071/A-D原测试，也没有以机器色值替代实际逐图审查。

更早c906候选同样116/116原生、308/308JVM、203/203Python通过，但实际像素审查发现地图错误提示和署名缺失，见attempt10；052b候选在测试前遭遇Maven Central HTTP429，实际执行0，见attempt11。原始日志的空格/换行按原样保存，不为Git格式检查改写证据。所有历史失败和未接受结果继续保留。

已经恢复共享现有GPS预览的静态地图重新居中、过期/覆盖范围外状态，以及真实原地图读取/渲染、缩放拖动、断段/起终点/途经点、日期变更线/投影边界、八配色、偏离/歧义/三点重确认场景。共享控制器仍只bindService flags0、不新增GPS owner或服务，不改TrackRecordingService/BLE/数据库schema43。发现并修复了独立Release Manifest漏列四个私有路线页面的实际发布缺陷。无签名检查模式不选用签名配置、拒绝签名输入且产物不可发布；默认正式构建仍要求原固定密钥。

原始结果已核验的前一轮8fce052运行48724067539：JVM308/308、Python199/199、API35 Tests86/Executed86/Passed86、Failures0/Errors0/Skipped0；8项事务终止及FOLLOWING新进程恢复PAUSED通过，114张原生PNG已生成。但Gradle clean删除地图下载收据使总门禁失败，一般场景还发现继承明暗模式导致元数据不准，因此**没有接受该轮E**，没有将原生成功转写成总门禁成功。后续修正clean顺序与配色元数据，并将既有29项匹配边界断言在API35复跑；这些与JVM场景重叠，不累计为新增功能覆盖。原始XML、日志、ZIP和失败解释见 evidence/stage-E-attempt5～12；尚未执行/取消的运行不计通过。

阶段E验收时仅产生不可发布的无签名检查APK。后续固定签名和实际覆盖升级曾执行，但两轮整体验收失败，尚无可接受的P08产品Tag或产品Release。阶段F继续全部旧业务API35回归、权限/持久化/GPX1.1、固定签名P071→P08覆盖升级及独立公开下载验证。所有F门禁实际通过前不宣称P08全部完成。

## 已交付的 P0.7.1

[独立 Pre-release](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/tag/test-p0-v0.1.0-p0.7.1)；[固定签名 APK](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.7.1/RunnerGardenia-P0-Release.apk)；[完整独立交付报告](../p0-7-1/08-final-delivery.md)。版本 `v0.1.0-p0.7.1 /6781`，Application ID `com.fox.runner`，独立维护分支 `fix/p0-7-1-navigation-backstack`，Draft PR #6 保留未合并。

实际产品/APK构建源码和 Tag 解引用 Commit：`857c744321825a2656d77f45d57c6e43b4334962`。最终交付文档 HEAD：`f2d57b7440dca0350813313ad9e7ef4a12e55fa6`，不能冒充 APK 源码。Tag `test-p0-v0.1.0-p0.7.1`。APK 3238755 字节、SHA-256 `1c68922da5052c8b9dc224194e719116ccfafd616905f00d6909b837ebd82759`；固定签名证书 SHA-256 `E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22`。

导航根因、最小代码修复、T01–T18、内部返回/系统返回、Activity 重建/后台恢复、原业务服务回归、实际旧版 install-r 数据保留、不可变 Artifact、非 Latest 发布及匿名下载的原始收据均在独立报告中。实际源码 CI：Python160/JVM167；原生489 Tests、488 Executed/Passed、0 Failures/Errors、1历史Skip；导航18项、合成GPS/BLE业务47项，以及首页2项/权限3项专项收据独立列出，不重复累加冒充总数。实际审查517张源码原生图与3张补充图；99张固定签名运行截图另独立审查。

覆盖升级由正式 P070 APK安装-r至P071，无卸载/清数据，schema43、旧GPS点/原始心率、主题/GPS偏好、设备配置和105834033字节地图摘要保留。合成运动39个GPS点/2段，正式记录不因一级页面切换而中断。真实 GNSS/BLE硬件、OEM返回手势/后台行为仍为 NEEDS_DEVICE_VALIDATION，没有以模拟器代替真机。

## P0.8.0 A～D 与开发身份

继续原分支 feature/p0-8-0-gpx-route-follow；[PR #7](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/pull/7)仍Open/Draft，base为fix/p0-7-1-navigation-backstack，未合并、没有新增Review。原恢复报告c3b441c43d654768cb4f856b7c1be1aabc6aac3a及全部后续提交均保留，没有reset/rebase/强推或重建分支。

A解析、B独立RouteRepository、C SAF多路线预览导入、D路线库/详情/别名/删除保持已有实现和验收；D产品源码dae9de23dfbeaf4e324c4222b70182668830eb2c、交付HEAD71791e6165b76ffcf532b34d43404d3c2e4555c9。当前完整JVM/原生专项同时回归这些场景，未重新设计数据结构或削弱原测试。预留v0.1.0-p0.8.0 /6782，经远程分支/Tag/Release台账重新核查尚无其他版本占用；签名前仍须再核查。

## 历史保护与后续边界

13个历史产品Release/121资产与42个保护ref在数据Release创建后再次比对保持不变。P071 Tag仍解引用到857c744321825a2656d77f45d57c6e43b4334962；本轮再次匿名下载其真实APK确认3238755 bytes及既有SHA-256。没有修改main、移动Tag、覆盖历史APK/资产、删除分支或合并PR4/5/6/7。

P08仍是GPX路线跟随；BRouter、.rd5、道路寻路/自动重规划、语音/逐路口导航和完整POI搜索不在本轮范围。所有当前GPS/BLE测试使用模拟器及合成输入；真实手机GNSS、BLE射频和OEM后台/返回手势明确为NEEDS_DEVICE_VALIDATION。
