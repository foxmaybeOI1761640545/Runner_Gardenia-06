# 完整 F 原导航 T16 失败与测试方向隔离

2026-12-11，产品尚未交付。[完整运行48812074448](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48812074448)绑定源码1b6ff368badde426086971e87216d38cce548ab2，完整原生约46分32秒后失败，不是超时，不得接受或签名。

| 套件 | Tests | Executed | Passed | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|---:|---:|
| 完整API35 | 591 | 590 | 589 | 1 | 0 | 1 |
| JVM | 308 | 308 | 308 | 0 | 0 | 0 |
| Python | 225 | 225 | 225 | 0 | 0 | 0 |

原历史Skip仍为TrackRecordingServiceStateMachineTest.recording_stopGPS_noop，不计通过。原设置和新增重复返回均在全量中通过；原独立权限流程已经实际通过，前轮Runner组件问题已解除。原聚焦导航18/18通过，但不能替代本轮完整回归中的失败。后续采集/持久化/事务步骤没有执行，整轮拒绝通过。

原Artifact16544637072，141582946 bytes，SHA-256 `d38593f98abc423dd1f42024a10195a30f0d695f15acb831793be4fff73f72c8`，原始ZIP大小/摘要/CRC、安全路径及五片重组摘要独立核验通过。完整原ZIP五片、XML、逐例logcat、完整Gradle/工作日志和原始PNG保留于[evidence/phase-F-revalidation-attempt5](evidence/phase-F-revalidation-attempt5/)。

唯一失败为原P071NavigationTest.T16_recordingContinuesAcrossTabsAndRootBack第184行：Espresso要求暂停按钮至少90%可见，当前按钮在横屏可滚动内容下方，不满足点击前置条件。实际打开完整回归的原PNG full-landscape.png，2400×1080；聚焦导航原PNG focused-portrait.png为1080×2400。同源码、同原断言的聚焦T16通过。原生日志显示T16中设备先ROTATION_0，随后ROTATION_90，失败后清理又回ROTATION_0。原T14实际旋转后恢复系统值与自动旋转异步变化，没有给后续导航用例隔离稳定方向；T16本身并非横屏布局滚动测试。

不修改原P071测试、Espresso可见性约束、GPS/记录或应用布局。只在新增测试Runner的JUnit监听器中为P071每项用例保存原user_rotation/accelerometer_rotation，开始前锁定并等待实际原生竖屏基线，最多10秒未就绪即失败；结束后恢复原值。T14仍执行原代码的实际旋转和配置变化断言，从竖屏到横屏的真实覆盖保留。聚焦导航和完整F显式启用该Runner，其余独立权限/专用进程Runner保留原组件。全部原有820个主源码和测试文件仍逐字节不变，生产主树6440869fc6790135b6218a92e323c2bbb3798ae5不变。

本次仅完成修复准备和本地Python225/225，新的API35聚焦导航/完整F尚待执行；不能将测试环境修复描述为已通过。新源码仍须完整591/590/唯一Skip、JVM/Python、所有外部原生证据门禁、633图实际审查、固定签名、P071无损install-r、124张签名图、工作流Pre-release和独立匿名复验全部通过后才能交付。两个审批仍未批准，没有P08公开APK。

## 首次方向基线仍被后续调用改变，继续取证

6d6a975的运行48827265840在原导航专项中17/18通过，T16仍失败，全量591未执行。原Artifact16545418704，5087709 bytes，SHA-256 `52a354e5bab33c18568260cb67e298e823b40c9338bea0640217950aaf2cbffe`，大小/摘要/CRC及安全路径已独立核验，完整ZIP/XML/logcat/完整日志和失败PNG保留attempt6。

原生日志确认T16开始时监听器已等到实际竖屏，随后约0.605秒显示又变为ROTATION_90。因此仅在用例开始前设置基线不足，尚不能接受方向修复。新增只读诊断限定T16：UiAutomation请求flags前后系统user/auto/display方向，Activity创建/恢复时请求方向及实际配置；不修改原用例或点击约束，不将新推断当作确认根因。必须先用调用时证据定位后续改变来源，再决定进一步修复。
