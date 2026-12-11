# 设置子页返回回归与完整 F 重新验收

2026-12-11，产品尚未交付。本报告保留新出现的真实失败，不沿用44f6b9d的历史F成功，也不将117项P08子集通过解释为完整590项通过。

源码709abc30091f3b9c9efc7dd9f9605bdeb39db67c的[运行48792977175](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48792977175)失败。原始Artifact16531045424，142558634 bytes，SHA-256 `5c9cb647bedd20de3fadf93c9810eeadeeb883f47c56a75d4207dd7275dbe115`，原始ZIP大小/摘要/CRC、分片重组摘要已独立核验。全部原始ZIP五片、原始XML、逐例logcat及完整Gradle/工作日志保留于[evidence/phase-F-revalidation-attempt1](evidence/phase-F-revalidation-attempt1/)。

| 套件 | Tests | Executed | Passed | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|---:|---:|
| API35完整原生 | 590 | 589 | 588 | 1 | 0 | 1 |
| JVM | 308 | 308 | 308 | 0 | 0 | 0 |
| Python | 225 | 225 | 225 | 0 | 0 | 0 |

唯一历史Skip仍是TrackRecordingServiceStateMachineTest.recording_stopGPS_noop，不计通过。P08派生117子集通过，原导航18/原GPS-BLE47及8项外部冷启动等前置检查通过，但均不与完整原生重复累计。完整原生步骤失败后，后续采集/持久化/事务步骤没有运行，最终门禁缺少后续证据而拒绝通过；没有删除测试或用旧报告填补。

失败为原有`P05SettingsHubTest.sixCategoriesRestoreAndReturnToHubWithRealDeviceAndHistoryDestinations`第67行：从设备子页返回后，分类Back未回到P05SettingsHubFragment。逐例logcat显示22:04:03.290设置Activity恢复RESUMED，22:04:03.293任务切到系统桌面。原设置/共享导航实现均与P071相同：共享一级页面和分类Back分别注册生命周期回调，原分类回调只在onCreate登记，没有在子页STOP/START后重新保证内部Back优先级。仅凭此前一次通过不能否定本次失败。

最小修复只在P0SettingsActivity中保存分类Back回调，在每次onPostResume（所有START注册之后）移除旧注册并重新登记，使分类优先于共享任务根回调；分类栈为空时继续使用原leaveRoot行为。没有修改P0Navigation、GPS/BLE/TrackRecordingService、schema43或路线功能；没有修改P071已交付资产。新增P08SettingsReturnLifecycleTest重复三轮设备/历史原生子页跳转、重建、真实子页结束、保留栈检查及分类Back返回；原有222个测试文件逐字节一致，不改断言或Ignore。

完整F在新的候选源码执行。先运行原设置3项及新增重复返回1项，再执行全部原有阶段门禁和完整原生回归；新增1项使完整原生预期591 Tests/590 Executed/唯一历史Skip1，必须以新原始XML为准。新增专项是全量的重叠子集，不额外累计。仍须重新下载新原始Artifact、重跑原始证据门禁、实际查看633图并重新填写source/mainTree绑定审批，之后才能再次固定签名。当前只完成本地Python225/225，不能宣称Android修复通过。

原44f6b9d的633图成功、签名两次失败和99图预查继续作为历史证据。99图预查没有发现阻断，但25项P08签名场景未执行，因此不构成124图批准。visual-approval与publication-approval继续保持未批准，没有产品Tag/Release/APK公开交付。真实GNSS、BLE射频、OEM后台/返回手势及真实微信接收保持NEEDS_DEVICE_VALIDATION。

## 首次回调调整仍失败，继续诊断（后续事实）

e40a20119d8b95158bc1bcaf1f34714dd1a95a58的[48803956935](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48803956935)在新增前置专项失败：4 Tests/4 Executed/2 Passed/2 Failures/0 Errors/0 Skipped。原P05设置第67行和新增重复返回断言都失败，新增用例在Back前确认保留分类栈为1；onPostResume重新登记并未解决本次问题，不能称为有效修复或继续签名。全量591项没有执行。

原Artifact16535025367，2760778 bytes，SHA-256 `32eeae4476a07448fcc6a3d3290d3faae0a531d781baccbf5c9ddb2c2f939af5`，大小/摘要/CRC独立复核，完整ZIP/XML/logcat/工作日志归档phase-F-revalidation-attempt2。首次“回调优先级”判断仍需调用时证据确认；子页结束后的waitForIdleSync也不保证Activity已恢复到RESUMED，需区分无窗口焦点/生命周期尚未恢复的测试观察时机与真正回调竞争。

新增用例补充只读调用前后生命周期、焦点、分类栈和Dispatcher队列日志，保留原有断言；Actions同时输出实际解析的androidx.activity依赖。先取证再决定进一步最小修复，不通过增加Ignore、删除原测试、把失败说成抖动或盲目重跑制造通过。

## 调用时证据已否定优先级推断

后续091b5b3诊断明确捕获CREATED/无焦点/回调队列为空时的过早Back，详见[21号根因及同步修复](21-settings-return-synchronization.md)。产品回调调整恢复原样，仅修复测试APK中真实返回的就绪等待，原断言全部保留并增加就绪断言。不得将本报告较早的优先级推断当作最终根因。
