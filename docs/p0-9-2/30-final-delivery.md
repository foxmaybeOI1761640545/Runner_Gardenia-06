# P0.9.2 最终交付：自动化通过，外部门禁未全部验收

## 源码与版本

- Draft [PR #11](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/pull/11)，目标`feature/p0-8-0-gpx-route-follow`。PR10实际集成提交`bb26095ebf081af8dab3c6ef9994e1d2c6b4048b`为基线，包含P0.9.1。没有合并PR或推送main。
- 两个APK均来自已完整验证的源码 [`634a5dd854d4d8e2989966d05889fb8522b09cd7`](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/commit/634a5dd854d4d8e2989966d05889fb8522b09cd7)。最终文档提交仅追加本目录证据，不改变受测产品源码。
- 正式候选`v0.1.0-p0.9.2`；诊断`v0.1.0-p0.9.2-diagnostic`；Code **6786**。审计所有远程引用、历史版本/台账和17份Release构建身份后分配；不是预先假定。见[版本审计](version-audit.json)。
- [产品源码快照](evidence/product-source-634a5dd8.zip)，2,597,405字节，SHA256 `fb291e2094890eac979428cea90be4b9fd9794a6ba067197a2a50794c13322fa`。含LICENSE、root/build/src/gradle/.github/tools；不包含完整历史仓库文档或外部105MB地图。完整输入哈希见[source-identity.json](source-identity.json)。
- 134个原GPS/BLE/记录/数据库/GPX/跟随相关文件逐字节不变。P0.8.1/P0.9.0/P0.9.1 Tag、Release资产和原始证据保留。

## 已确认并处理的根因

1. 单最近道路可落入孤立分量。真实三点案例K1在18种filter/radius下均失败，K3/5/10共54种均成功；生产K3，保留150m及原步行/A*规则。
2. 旧readPoiData遗漏Named Way/道路名，内存索引随进程消失。改为SHA/版本绑定的SQLite、default/zh/en读取、事务checkpoint、中断恢复、损坏重建及稳定排序。
3. Mapsforge0.25高zoom范围查询在该图每种语言枚举约11.1亿子瓦片对象，导致原生冷建约290秒。基础瓦片+最高detail的实例回调保持相同名称数据；SQL批量/WAL/延后索引及进度节流共同消除生产超时。
4. 新位置控件曾压缩地图，使标记覆盖路径。控件并入滚动面板，拟合避开缩放控件；保留原像素门禁，八主题16个选点/预览帧通过，8条预览路径均可见。
5. 固定图存储“揭东区政府”，未保存完整“揭东区人民政府”或该长名可读别名。短名称可搜索；不虚构行政机构别名。手机截图地图SHA未知，未声称精确重放其失败。

未证实原OSM本身断路或某个writer裁切选项是截图故障根因；原A*未重写。固定PBF和同源真实sidecar仍缺失，不能声称所有桥隧/瓦片边界问题已解决。详细证据见[01](01-root-cause-analysis.md)、[06](06-routing-fixes.md)、[09](09-real-map-validation.md)。

## 当前位置与起点

有前台权限时先使用120秒内可信GPS缓存并明确标注，街道zoom16显示，后台进行一次前台更新；手动移动后不强制重居中。无权限打开页面不弹权限；主动点击后请求FINE/COARSE。定位到我的位置只更新视野；以我的位置为起点只替换S，保留途经点/终点并规划，下一选点转E。

原始位置、精度、时间和来源保存在SavedStateHandle；原始蓝点/精度圈与绿色吸附点、正式S分开。120秒后无新回调也刷新过期显示。低精度/近似/拒绝/服务关闭/超时/取消有提示；30秒上限、离页释放监听，旧结果不覆盖手动草稿，不创建Workout、不改变BLE/历史记录或启动记录服务。

10项指定位置方法全部实际执行通过，权限策略含测试Application模拟拒绝/粗略权限，GNSS输入为模拟provider。**真实GNSS、真实系统权限/OEM交互仍NEEDS_DEVICE_VALIDATION**。详见[08](08-my-location-start.md)及[设备清单](10-device-test-checklist.md)。

## 自动实验与索引

[实验矩阵](04-experiment-matrix.md)：6过滤×3读取范围×4K；两个公开案例共144行，结果126成功/18预期K1断连。最新CI另复核72行，不叠加独立覆盖。真正有效的本例变更是多候选；放大过滤/范围没有解决K1。见[完整对比](05-experiment-results.md)、[JSON](experiment-results.json)、[CSV](experiment-results.csv)。

最新实际进程专项：索引**844,717行**，冷建46.084秒；PID 2418结束后PID 2481在0.668秒复用相同行数和有序指纹。英文/中文/Named Way/当前视野、重开及真实中断checkpoint恢复均有原生断言。该数字是模拟器实测，不作手机速度承诺。

诊断包具有独立进程Lab十项入口、72组合、进度/取消/历史/失败本地捕获及JSON/CSV。全局过滤设置串行锁与finally恢复，不影响主渲染；普通导出省略精确坐标。精确失败案例需主动导出并确认隐私提示。现有逐案队列、旋转取消和原数据缺失等限制见[Lab指南](03-diagnostic-lab-user-guide.md)。

## 实际自动化统计

验证Run [49471542804](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/49471542804)，全部门禁步骤成功。完整API35步骤05:48:23–06:43:09 UTC。下表从原JUnit XML独立复算：

|组|Tests|Executed|Passed|Failures|Errors|Skipped|
|---|---:|---:|---:|---:|---:|---:|
|JVM|403|403|403|0|0|0|
|完整API35原生|631|630|630|0|0|1|
|实际进程重启|2|2|2|0|0|0|
|Python辅助回归|278|278|278|0|0|0|

合计1313个实际执行方法通过；完整原生中1个既有`TrackRecordingServiceStateMachineTest.recording_stopGPS_noop`跳过不计通过。定向31项也通过，是全集子集，不叠加；本地200项子集/旧轮次不叠加。另4项合成PBF生产器验证只证明代码规则，不替代真实PBF。NO-SOURCE任务未计入测试。

Lint 0 Error/0 Fatal；ReproducibleDebug1247 Warning/191 Hint，DiagnosticDiagnosticBuild1249/191，原XML/SARIF保留。68张原始路线相关PNG经缩略页检查，另外打开8主题和3中文横竖预览原图；图像哈希未变。缩略页为分析辅助，原图才是原生截图。保存对话框截图不作为地图帧就绪证据。

[统计](test-summary.json) · [原始XML](evidence/final/junit) · [报告与日志ZIP](evidence/final/raw-reports.zip) · [UI与像素核对](evidence/final/ui-provenance.json) · [原生地图帧](evidence/final/map-frame-audit.json) · [完整原始CI包](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/49471542804/artifacts/16851389141)。原包SHA256 `9f1cb76f112c41f481259549df7989f6f933148f2090c61e0e692801990afe8c`，334,791,966字节。

## 双 APK 下载

以下各链接为独立轻量ZIP，含APK、SHA256SUMS及来源JSON；已重新下载并核对与受测原件逐字节哈希一致。分包Run [49482474297](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/49482474297)只复制，不重建、不重签。

|APK下载|APK字节数|APK SHA256|Application ID|
|---|---:|---|---|
|[Diagnostic](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/49482474297/artifacts/16851927822)|14,743,800|`d7d4618d7fbc3a7660b2f03ed6e573b062552661bc06a074cede2d96fa8932fe`|`com.fox.runner.diagnostic`|
|[Release Candidate（unsigned）](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/49482474297/artifacts/16851603235)|3,458,269|`f97fda04e30b5a6beb4126c17e6efcc4bed617bb4d434f3ed8c489942b9ed92a`|`com.fox.runner`|

均Code6786、minSdk26、targetSdk37；CRC、4字节stored-entry对齐、DEX源码身份与无地图捆绑均核对。候选debuggable=false，不声明Lab；诊断debuggable=true，Lab非导出且在`:routing_lab`，Provider authorities随包名分离；均无INTERNET或ACCESS_BACKGROUND_LOCATION。完整权限清单在[构建身份](build-manifest.json)。

诊断调试证书SHA256 `60398e50807af28f6bb5040727a367618db6810ae10c4ddf6c5931ecbfd5c6fc`，可独立安装后导入相同SHA的.map。初次安装：`adb install RunnerGardenia-P092-diagnostic-debug-certificate.apk`。

**Release Candidate未签名，不可安装或执行覆盖升级。** 依用户第11.3节，P0.9.2固定密钥签名批准尚无；没有新建正式密钥或使用历史批准。原固定证书预期`E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22`。签名批准后必须用P0.9.1正式版真实数据执行`adb install -r`，不卸载/不清数据；不能用P0.8.1结果替代。

下载Artifact保留90天（2027-03-15 UTC到期，精确时间见清单），需要GitHub访问权限。源码/精选原始报告已入本分支长期证据。完整[SHA256SUMS](SHA256SUMS.txt)、[构建清单](build-manifest.json)、[源码身份](source-identity.json)、[地图身份](map-manifest.json)。

## 尚未验收的外部门禁

- **固定输入缺失**：原PBF SHA `c2f4fb0e0239219c4b9f02a90355f65c0d2986d7c3c948324acc72000a6f8be3`，历史URL404。现有.map已经取得并真实测试；缺PBF阻塞同源生产六变体与真实OSM-ID sidecar。不能以今天数据或合成PBF替代。生成器全源输出大小/手机分发性能亦未验。
- **签名/升级**：固定签名审批、正式证书验证及P0.9.1原位升级未执行，当前两个APK不能当成两个正式签名安装版。
- **NEEDS_DEVICE_VALIDATION**：GNSS首次/室外定位、真实精确/近似与权限组合、真实当前位置S和道路吸附、原手机地点搜索、桥梁/隧道/户外规划、OEM旋转/杀进程/长期稳定性、与真实运动/BLE并行及升级数据保留。
- **用户原失败重放**：截图/视频缺全部精确S/途经点/E及地图身份。可在诊断包Capture Failed Route采集，用户主动决定是否导出精确坐标。

操作见[剩余门禁步骤](12-blocked-gates-runbook.md)和[验收状态JSON](acceptance-gates.json)。**本次自动化验收通过；P0.9.2整体状态仍为NOT_ALL_GATES_PASSED，不创建Tag或公开Release。**
