> Historical checkpoint; superseded by exact-source05 regression and subsequent delivery.

# P0.9.1 重新交付执行报告

状态：7cb源码的完整回归及68图审核通过，但实际签名规划验收失败；正式候选、合并、Tag及发布均未生成。源码审批已重新关闭，修复验收脚本和新增坐标证据后需要新的完整源码回归。

源码 `7cb5d338b5f5e60ddde65f952fd73aa5dd76ea6d`，产品树 `815670d6ab0a5c231f3f84c21faebb72b3493730`。版本 `com.fox.runner` / `v0.1.0-p0.9.1` / `6785`，独立Tag `test-p0-v0.1.0-p0.9.1` 尚未创建。[PR #10](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/pull/10) 当前Draft，目标分支仍为 feature/p0-8-0-gpx-route-follow。P090集成基线fb04、实际APK源码57bc不变。

## 精确源码验证

[完整Run 49133320740](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/49133320740) 的 complete-regression 与 export-review-evidence 成功，以下独立重算原始XML，专项不与完整回归相加。

| 范围 | Tests | Executed | Passed | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|---:|---:|
| JVM / 真实道路 / A* | 382 | 382 | 382 | 0 | 0 | 0 |
| API35 完整 | 618 | 617 | 617 | 0 | 0 | 1 |
| P09/P091 专项 | 18 | 18 | 18 | 0 | 0 | 0 |
| Python helper | 275 | 275 | 275 | 0 | 0 | 0 |

唯一历史Skip仍为 TrackRecordingServiceStateMachineTest.recording_stopGPS_noop，不计通过。Lint 0 Error/Fatal，1220 Warning及191 Hint完整保留。Debug构建及原Android测试编译通过；所有Android工作由原Wrapper/JDK21/source17/原SDK配置/API35/AsiaSingapore的Actions执行，本地未安装SDK。

原始Artifact ID16687025894，180217838 bytes，SHA-256 `735c56b7727a0b11af1adf781220a9429a083b921945f77e5aae487616b9e0fe`，完整下载并核对API digest、字节数、ZIP CRC及路径。永久筛选导出ZIP另有身份 SHA-256 `b4bed02a61c2393f1eaaa53cd34e72c1294f1a5db2a841a695f7acbc965e351c`，857文件逐一校验；不得混用两者。[原始XML/Lint/helper](test-results/accepted-49133320740/raw-test-reports.zip)、[独立重算](test-results/accepted-49133320740/independent-summary.json)、[完整Artifact元数据](test-results/accepted-49133320740/reports-artifact.json)。原始完整报告和PNG可从[追加式证据分支](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/blob/delivery/p0-9-1-ci-evidence/runs/49133320740-1/evidence.zip)取得。

105834033字节原地图 SHA-256 `5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e` 在JVM及Android前后均一致。真实UI从路线库点击新建，经地图原生点击、道路规划、保存返回、重开详情、静态地图及原跟随选择成功，186点、5145.366908米。全图POI索引/67808块/缓存/无匹配及原取消、资源保护通过。16项地图帧证据连续两帧完整，最大空白比率0.0026029153，低于原0.01门限。

## 实际视觉审查与源码保护

[逐张68PNG审核](evidence/release-redo/visual-review-7cb5d338.json)通过，含四主题×明暗、空/有路线、规划选点/途经点/预览/详情、320dp/360dp/横屏、中文1.3字体及中英保存对话框。实际打开20张联系表、8张原始全尺寸道路预览、横屏关键原图及额外英文P08路线库；每条批准绑定原PNG哈希。小屏规划控件通过原生滚动访问，横屏地图左右分栏、库底部两操作并排；无按钮相互覆盖。API35 Debug图不冒充签名Release或真机证据。

![中文空库两个独立入口](evidence/release-redo/ui-7cb5d338/p091-precision-light-library-empty.png)

[真实P090修复前截图及来源](evidence/release-redo/p090-before-ui/provenance.json)表明底部原来只有Import planned routes；该宽度工具栏快捷入口可见且挤压标题，并非所有屏幕都藏在三点菜单。P091底部独立Create route和Import GPX route，标题完整。产品依据仅为本仓库源码和原生截图。

15个业务/引擎/构建关键文件与P090逐字节一致，见[保护核对](evidence/release-redo/source-protection-7cb5d338.json)。保留Mapsforge0.25、原算法及全部上限、schema43、GPS/BLE/运动记录/GPX/仓库/跟随、权限及固定密钥。76对中英资源，错误按稳定代码在presentation层翻译，路线详情按planner=p09显示转换，不改用户名称、真实POI、坐标、GPX或存储格式。

## 失败处置和阶段批准

错误审批13a11及run49108472678已撤回，该run当时已失败，不存在可取消的运行；其UNACCEPTED16674037330永不作为正式产物。原始证据保留。此次重新执行中，真实横屏视口不足已修复；P071重建窗口两个轮询条件仅增加空/Activity类型判断，所有原点击、断言和超时保留并有精确文件契约；新入口Espresso单击的GC时序失败改为实际原生MotionEvent成对注入，不使用私有选点，不重试整个测试。失败XML/日志均保留在test-results/failed-*，最终新源码重新跑完整回归。

依据用户「参考之前的版本，由你完成审核。」进行用户委托Agent技术审核，明确 `independentHumanReview=false`。本次源码批准只覆盖固定密钥候选和真实install-r验收；具体记录见[绑定源码/Artifact的审核](evidence/release-redo/source-and-test-review-7cb5d338.json)。签名APK和实际截图产生后必须另行审查、批准发布，不复用旧P090或错误审批。

当前待执行：固定签名、实际P0906784→P0916785覆盖升级、升级前后数据库/私有文件保留、35张实际签名原生截图审查、正常PR合并、独立Draft上传后公开Pre-release和新环境匿名验证。未完成不计通过。P081 Latest Stable及P090所有资产在17:23UTC重新审计保持不变；6785无其他占用，PR7仍Open Draft。

真实手机GNSS、BLE、OEM后台、户外手势、长期稳定性：**NEEDS_DEVICE_VALIDATION**，见[真机清单](40-device-test-checklist.md)。

## 最新签名失败处置

Run49140366399：固定签名构建与P0906784→P0916785即时覆盖比对通过，原数据库原始文件及行摘要一致；32张历史原生图和实际GPX导出已产生。但规划阶段 DISCONNECTED 导致最终门禁失败，完整报告ZIP、实际失败PNG/XML/日志和数据库摘要保留于[失败记录](test-results/failed-signing-49140366399/README.md)。验收脚本多行输入遗留旧文本尾部，硬编码路口坐标也未绑定已验证UI道路片段。修复采用原生Ctrl+A/Delete与完整文本回读；保留现有地图点击端到端断言，增加真实坐标替换、道路途经点、点位一致/两段/长度/道路点数断言并导出精确坐标，签名流程只能重放精确源码真实UI已通过的三点。新源码将完整重跑，旧隔离APK不作为交付物。
