# 原生设置返回同步的已确认根因与修复

2026-12-11，产品尚未交付。前两轮“产品回调优先级”推断被本轮实际调用时日志否定，不应保留无效产品改动。

[诊断运行48805886311](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48805886311)，源码091b5b312020008fb621d556a92381913ab63bf4：设置专项4 Tests/4 Executed/3 Passed/1 Failure/0 Errors/0 Skipped；原设置3项本轮通过，新增重复返回仍失败；完整591项未执行。原Artifact16534034321，2757613 bytes，SHA-256 `f676cb470c0f063fc4e8e35e5284d608b0e56f912bca513ce9a1c4fd06117227`，大小/摘要/CRC核验通过，原始ZIP/XML/逐例logcat/Gradle依赖及完整日志保留于phase-F-revalidation-attempt3。实际解析androidx.activity为1.8.0。

原生调用前后的对照证据明确：

| 场景 | 调用前生命周期 | 窗口焦点 | 分类栈 | 回调队列 | Back结果 |
|---|---|---|---:|---|---|
| devices | RESUMED | false | 1 | 已登记且分类回调enabled | 栈0，正确返回Hub |
| history（失败） | CREATED | false | 1 | 空，hasEnabledCallbacks=false | 栈仍1，平台fallback |

原测试finishDestination在真实child.finish后调用waitForIdleSync，但主线程空闲不等于父Activity完成异步恢复或获得焦点；ActivityScenario.onActivity也不保证RESUMED。因此测试可在已停止的设置页注入Back，所有生命周期回调尚未登记，触发平台根页面fallback。这解释了此前成功与失败交替，以及onPostResume调整无效。没有证据要求改产品导航。

现在P0SettingsActivity恢复到已验收原实现，包含src/androidTestReproducible在内全部原有820个src/main/测试文件再次逐字节等于44f6b9d；生产主树恢复6440869fc6790135b6218a92e323c2bbb3798ae5。没有修改共享P0Navigation、业务GPS/BLE/服务、schema43、历史版本或原测试断言。

新增仅用于测试APK的P08SettingsReturnRunner继承原TestRunner，保留原时区/TestApplication等行为。JUnit监听器严格限定原设置六分类方法及新增重复返回类；其他测试仍直接使用原waitForIdleSync。仅检测到同任务中正在finish的设备/历史子页、且设置分类栈仍在时，按实际Lifecycle.RESUMED和hasWindowFocus等待真正返回，最多10秒；未就绪明确失败，不捕获断言失败、不重跑用例、不增加Ignore、不清数据。专用事务/恢复/持久化Runner不变，正式APK不包含测试Runner。

新增重复返回用例保留全部原断言，进一步增加RESUMED及真实窗口焦点断言，再调用原dispatcherBack验证Hub/栈0；重复三轮设备与历史返回和Activity重建。临时反射队列取证已完成并保存，最终用例仅记录实际生命周期/焦点/栈。设置专项和完整F显式选择该测试Runner，独立旧流程默认保留原Runner；产品应用实现不因测试时机改变。

此修复仍须新的Actions Debug/Release检查、Lint、JVM308、Python225、原设置4项及完整API35原生591/590/唯一历史Skip、全部原有外部进程/地图/GPX1.1等门禁验证；新原始Artifact/633图逐项核验和实际审查后再激活固定签名。当前没有签名或发布审批，也没有P08公开交付。旧报告/失败证据和已验收功能全部保留。

## 原始XML已证实同步有效；独立权限组件配置修正

eae04282039a90ec57daf46062a7df67f681e8f3的[48807697669](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48807697669)原始设置专项XML已独立确认4 Tests/4 Executed/4 Passed/0 Failures/0 Errors/0 Skipped。逐例logcat显示六次真实返回等待约67、127、145、126、300、226毫秒；包括CREATED/无焦点到RESUMED/焦点true的实际转换，然后原Back/分类栈断言通过。原导航、GPS/BLE、首页2项等前置步骤成功。

整轮仍失败：原p071_permission_smoke.py第29行严格要求`com.fox.runner.debug.test/de.dennisguse.opentracks.TestRunner`，默认选择新同步Runner使组件名不同，权限行为用例尚未启动，Executed=0；完整591项也未启动。不是权限拒绝/恢复行为已经失败，更不能称F通过。原Artifact16535987134，18060236 bytes，SHA-256 `0e6f7e13b1f8ffabbd79fae1ce4781c4572f07236ae551c1cc9789ac15a25ce0`，大小/摘要/CRC、设置原XML/日志独立复核，完整ZIP/原始收据/Gradle和工作日志保留于phase-F-revalidation-attempt4。

修正只改变测试Runner选择：默认恢复原TestRunner，既有独立权限、导航、GPS与专用进程流程完全保留原组件；仅设置专项及完整F命令显式传`-Pp08SettingsSync=true`启用同步子类。不修改原权限脚本、组件身份门禁或任何断言。仍需新源码完整F通过及全部后续签名/升级/截图/发布门禁。
