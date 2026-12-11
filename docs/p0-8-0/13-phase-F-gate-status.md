# P0.8.0 阶段 F 当前门禁状态（2026-12-11）

**F_REVALIDATION_REQUIRED_AFTER_SETTINGS_RETURN_FIX — 尚未交付。** 原始10、12号阻断报告、旧13号快照、17号历史F成功和18/19号签名失败记录均保留。

| 门禁 | 当前真实状态 |
|---|---|
| 阶段 E | 已验收，见16号报告；A～D保持已有成果 |
| 原地图/来源/长期获取 | 105834033 bytes，SHA-256 5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e；原manifest/署名不变，独立测试数据Release固定资产获取和测试后摘要通过 |
| 历史F源码44f6b9d | 运行48749734701成功；590/589原生、308 JVM、221 Python；633路径/627像素/78联系表及关键原图实际审查通过，作为历史成功保留 |
| 709abc3重新F | 运行48792977175失败；原生590 Tests/589 Executed/588 Passed/1 Failure/0 Errors/1指定历史Skip；JVM308/308、Python225/225通过 |
| 新出现的失败 | 原设置P05SettingsHubTest第67行子页返回分类Back失败；完整原ZIP/XML/logcat/日志已保存，见20号报告 |
| 当前修复 | 设置Activity在每次onPostResume确保内部Back优先级；共享P0Navigation/原测试/业务实现未改；新增重复返回原生回归，完整F待验证 |
| 固定签名历史 | 48784798984确实使用原固定证书签名，两轮实际install-r数据保留取证通过；整体验收分别失败于两个已修复观察器，未生成可接受正式交付Artifact |
| 当前签名审批 | 未批准；新源码完整F/新原始证据/633图实际审查通过后才可重新激活 |
| 签名124图/发布审批 | 未完成/未批准，旧99图预查不替代最终124图 |
| 产品Tag/Pre-release/匿名验证 | 未创建/未执行；没有公开P08 APK交付 |

版本仍v0.1.0-p0.8.0 /6782，Application ID com.fox.runner。固定证书仍E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22；只使用既有android-release和既有工作流，禁止手工Tag/上传/发布。新原生预期591 Tests/590 Executed/1历史Skip，原590项及新增1项必须全部实际执行并通过允许的门禁。

42历史ref及13历史产品Release/121资产重新比对不变；PR #7 Open/Draft/base正确，不合并。真实手机GNSS、BLE射频、OEM后台及真实微信仍NEEDS_DEVICE_VALIDATION。
