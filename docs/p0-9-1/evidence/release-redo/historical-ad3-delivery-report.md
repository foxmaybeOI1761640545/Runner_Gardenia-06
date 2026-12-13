> Historical checkpoint only, superseded by the current redo. Old source/test review and pending statements are retained verbatim.

# P0.9.1 开发与未签名验收交付

状态：**产品代码、完整未签名回归及实际截图技术审查完成；固定签名、覆盖升级和发布等待独立审批。尚无可用于覆盖旧版的P0.9.1 Release APK。**

## 已交付的产品修复

路线库在空/有路线时直接显示原生主要操作「新建路线」及独立次要操作「导入 GPX 路线」，无需隐藏菜单。两者完整业务文字、可访问性描述和48dp最小触摸高度已由真实UI测试验证。原GPX导入入口和业务继续保留。

按钮与备用菜单共用openPlanner，保留opening、p09.fromLibrary、SINGLE_TOP及原返回栈。实际从路线库进入、地图点击选点、真实道路规划、输入名称、保存返回、列表刷新、重开详情、打开静态地图及原跟随选择均通过；该入口端到端路线含186个真实道路点，长度5145.366908米。

76个默认英文/通用中文资源完整对应，覆盖菜单、途经点操作/确认、POI、坐标、计算状态、稳定错误代码、保存及P09详情。用户名称、真实POI和坐标保留，GPX描述不翻译写回。zh-CN及默认英文均真实执行。详情按metadata.planner=p09在展示时本地化，仓库存储格式不变。

实际视觉失败推动了空状态滚动、搜索提示换行、横屏规划左右分栏及详情操作可滚动修复。详见[入口实现](route-library-entry.md)、[本地化](localization.md)、[代码审查](code-review.md)。

## 精确身份及不可变基线

- 产品/测试源码：`ad3a22e25500854dafd61d0d114c86d2eb64ff34`；产品树：`68cd5e80beebbacf9892fdc09108f916bfc7f724`。
- [Draft PR #10](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/pull/10)，目标feature/p0-8-0-gpx-route-follow；未合并。
- [成功 CI Run 49097334784](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/49097334784)，attempt 1；complete-regression及export-review-evidence均成功。
- 集成基线：`fb04f33c02095aa0467c5feee5164635f4c14f2e`；P0.9.0实际APK源码：`57bcab439ae46e302ab4b3dd2798b4b500055529`。产品、测试及核对的构建配置对象完全一致，见[evidence/p090-baseline-lineage.json](evidence/p090-baseline-lineage.json)。
- 独立预留：`com.fox.runner` / `v0.1.0-p0.9.1` / `6785` / 候选Tag `test-p0-v0.1.0-p0.9.1`。Tag尚未创建。
- 原P0.9.0 APK实际下载：3399948 bytes；SHA-256 `308135d3aa297ba88c13e8c4ff55ae73d3debdad3908ba4372a12e5ce889796b`。
- 预期固定证书：`E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22`。原APK内嵌证书一致；本地解析不代替签名阶段的完整apksigner校验。新APK的大小、SHA-256及证书验证结果尚不存在，不虚填。

初次版本审计覆盖55个远程引用、16份发布构建身份、683个工作流记录、634条资产元数据和427个源码树；历史29份保留分配计划的实际运行日志另行核对。6785在分配前未占用，台账仅新增本轮预留。11:22 UTC复核24个分支、17个Tag及所有历史Release资产无冲突或变化。P0.8.1继续Latest Stable，P0.9.0保持原Pre-release；PR #7仍Open Draft。见evidence中的审计JSON。

## 实际测试计数

以下由本轮原始JUnit XML/实际Python执行收据独立重算；专项与完整回归不相加。

| 范围 | Tests | Executed | Passed | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|---:|---:|
| JVM（含真实地图、A*） | 382 | 382 | 382 | 0 | 0 | 0 |
| API35 完整回归 | 618 | 617 | 617 | 0 | 0 | 1 |
| P09/P091 专项（单独执行） | 18 | 18 | 18 | 0 | 0 | 0 |
| Python 辅助脚本 | 269 | 269 | 269 | 0 | 0 | 0 |

唯一历史跳过：`TrackRecordingServiceStateMachineTest.recording_stopGPS_noop`，未改动、未计通过。新增7项测试全部执行通过，没有新增Skip。RoadGraphTest的36项原测试全部通过。原地图105834033 bytes、SHA-256 `5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e`在JVM和Android前后核对，原道路收据186点/5249.371111米；整图POI扫描67808块、索引/无匹配/缓存/取消和资源保护通过。

Lint：0 Error/Fatal，保留1219 Warning及191 Hint（含其他语言未翻译和原生按钮样式建议等），未通过关闭规则制造通过。Android测试编译及Debug APK构建通过。Debug不是固定签名升级包。主业务回归仍使用原源码与原测试；真实硬件另列NEEDS_DEVICE_VALIDATION。

实际命令保留于[https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/blob/ad3a22e25500854dafd61d0d114c86d2eb64ff34/.github/workflows/p091-checks.yml](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/blob/ad3a22e25500854dafd61d0d114c86d2eb64ff34/.github/workflows/p091-checks.yml)：

```sh
python3 .github/scripts/p091_preserve.py
python3 .github/scripts/p08_map_fixture.py download work/real-map
python3 .github/scripts/p061_real_map.py fixture
./gradlew --no-daemon --no-configuration-cache --no-build-cache testReproducibleDebugUnitTest
./gradlew --no-daemon --no-configuration-cache --no-build-cache lintReproducibleDebug
./gradlew --no-daemon --no-configuration-cache --no-build-cache compileReproducibleDebugAndroidTestJavaWithJavac
./gradlew --no-daemon --no-configuration-cache --no-build-cache assembleReproducibleDebug
python3 .github/scripts/p081_helpers.py
./gradlew --no-daemon --no-configuration-cache --no-build-cache mediumPhoneReproducibleDebugAndroidTest -Pp08SettingsSync=true -Pandroid.testoptions.manageddevices.emulator.gpu=swiftshader_indirect -Pandroid.testInstrumentationRunnerArguments.timezone=Asia/Singapore "-Pandroid.testInstrumentationRunnerArguments.buildCommit=ad3a22e25500854dafd61d0d114c86d2eb64ff34" -Pandroid.testInstrumentationRunnerArguments.class=de.dennisguse.opentracks.p0.routes.planner.P09PlannerUiTest
./gradlew --no-daemon --no-configuration-cache --no-build-cache mediumPhoneReproducibleDebugAndroidTest -Pp08SettingsSync=true -Pandroid.testoptions.manageddevices.emulator.gpu=swiftshader_indirect -Pandroid.testInstrumentationRunnerArguments.timezone=Asia/Singapore "-Pandroid.testInstrumentationRunnerArguments.buildCommit=ad3a22e25500854dafd61d0d114c86d2eb64ff34" -Pandroid.testInstrumentationRunnerArguments.timeout_msec=3600000
python3 .github/scripts/p09_results.py
python3 .github/scripts/p091_results.py
```

全部Android/JVM构建使用原Wrapper/AGP、JDK21/source17、API35及Asia/Singapore的Actions环境；本地未安装Android SDK。

## 原始证据与实际视觉审查

- [原始XML/Lint/Python报告归档](test-results/accepted-49097334784/raw-test-reports.zip)（含逐文件校验清单）；[独立统计](test-results/accepted-49097334784/independent-summary.json)；[原P09门禁](test-results/accepted-49097334784/results-p09.json)；[新入口门禁](test-results/accepted-49097334784/results-p091.json)。
- 原完整Actions报告资产：ID `16671402403`，`178681013` bytes，SHA-256 `d726d697c0d22ff5de983401b79ae63860f1a5eac5419323b4193df67d83bb33`，含完整报告及Debug构建。
- [永久追加的原始XML/日志/本轮原生PNG ZIP](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/blob/delivery/p0-9-1-ci-evidence/runs/49097334784-1/evidence.zip)：32475757 bytes，SHA-256 `58993353a545ebf5a135fdbc86f98433ad01c4f77ad983eea6d9b137d7c507f8`。857份文件逐一校验；不含地图、APK或签名材料。报告资产与此筛选导出ZIP是两个不同的校验身份。
- [逐张审查清单](evidence/final-visual-review.json)：实际打开20张分析联系表中的全部68张原生PNG，另行打开8张原始完整道路预览和横屏关键图。四主题×Light/Dark、空/有路线、选点/途经点/道路预览/详情、320dp/360dp/横屏、大中文字体及中英对话框通过技术视觉审查。原图字节未编辑。
- 原16张选点/预览帧均满足连续2次完整原生帧，最大未绘制背景比率0.0026029153，小于0.01上限；S/W1/E及真实弯曲道路清晰可见。
- 大字/短屏规划控件和详情元数据使用原生滚动容器；视口边界以外内容通过滚动访问，真实保存和详情操作测试已验证。路线库两个入口始终完整可见。没有把文件存在当作视觉通过。

![空路线库直接新建及导入](evidence/final-ui/p091-precision-light-library-empty.png)

![横屏真实道路预览](evidence/final-ui/p091-zh-large-1920x960-preview.png)

## 原引擎、业务与失败保留

Mapsforge0.25.0、真实Way提取/去重、桥隧与层隔离、步行策略、线段吸附、加权A*、多段规划、POI缓存、取消及旧结果保护、SavedStateHandle、原子保存和原点数限制保持。15个关键文件与P0.9.0逐字节一致，覆盖schema43、记录/GPS/BLE/GPX/仓库/跟随，见[evidence/source-protection.json](evidence/source-protection.json)。Manifest和构建依赖未改；打开规划没有新增GPS、Workout、记录服务或BLE操作。

原始失败保留：首次Android编译失败为0项UI执行；两次旧专项17通过/1失败；fa9候选16通过/2失败。泛型、真实单击确认等待、道路内部点选择、可见路线名点击、提示换行及横屏布局均已修复并由最终完整重跑验证。取消运行、NO-SOURCE及历史Skip均不计通过；原断言和资源上限未降低。详见test-results/failed-*、local及证据分支各独立attempt。

## 待审批及未完成门禁

- **固定签名Release：BLOCKED_PENDING_INDEPENDENT_APPROVAL**。具体未批准材料：[signing-review-request.json](evidence/signing-review-request.json)，绑定上述确切源码、报告资产和全部68图哈希；实际.github/p091/release-approval.json及publication-approval.json继续为false。
- **P0.9.0→P0.9.1覆盖升级：NOT_RUN_REQUIRES_APPROVED_FIXED_KEY_APK**。原APK、同证书、6784→6785、adb install -r、不卸载/不清数据、schema43/运动/GPS/心率/GPX/路线/已选路线/地图/偏好快照及新路线保存重开已建立独立门禁，但尚未执行，不宣称保留验证通过。
- **正常PR合并、独立Pre-release及匿名APK/源码验证：BLOCKED_PENDING_PUBLICATION_APPROVAL**。签名升级通过及签名截图实际审查后，需独立批准；不沿用P0.9.0审批，不覆盖历史资产。
- **真实手机：NEEDS_DEVICE_VALIDATION**，详见[40-device-test-checklist.md](40-device-test-checklist.md)。GNSS、真实BLE、OEM后台、户外手势及长期稳定性没有模拟器替代结论。

下一道审批仅请求：允许本候选使用既有固定密钥，在原android-release保护环境生成隔离候选并执行P0.9.0实际覆盖升级及数据保护验证。此批准不包含合并或公开发布。通过后继续审查实际签名APK、证书、升级收据和截图，再提交独立发布审批。
