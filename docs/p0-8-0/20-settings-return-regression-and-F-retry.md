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
