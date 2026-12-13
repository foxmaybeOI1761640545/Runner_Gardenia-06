# P0.9.0 交付身份与最终报告入口

本文件随产品源码冻结，记录版本与验收方法。包含实际 APK 哈希、精确源码/测试/构建/Tag/合并/文档提交、发布链接、完整测试统计、覆盖升级和匿名下载结果的最终报告，将在所有门禁通过后作为同名 GitHub Pre-release 资产发布，并由独立 `final-delivery-identity.json` 记录最终文档提交。产品源码不以未来的文档提交替代。

版本为 `v0.1.0-p0.9.0`，Version Code `6784`，Application ID `com.fox.runner`。源码基线为 P0.8.1 实际 APK 产品提交 `89d5f80b766ec53e79bd2a30212ca37ece697889`，开发分支 `feature/p0-9-destination-route-planner`，PR 目标 `feature/p0-8-0-gpx-route-follow`。

版本审计重新检查53个远程引用、15份发布构建身份、669条保留构建记录和619份Artifact元数据及其来源版本文件，最高已占用 Code 为6783，确认6784未占用后追加唯一分配，不删除或改写历史台账。

Phase C 完整功能源码 `6e20d04bca9c83bbefde6ed23a8169053900815e` 的原始证据核对见 `evidence/phase-c-reviewed.json`：JVM382/382、API35 Tests611/Executed610/Passed610、Python261/261，Failure/Error均为0；唯一历史Skip为 `TrackRecordingServiceStateMachineTest.recording_stopGPS_noop`。Lint保留1150 Warning及191 Hint，0 Error。32张真实API35截图全部实际打开审查。此阶段结果不代替最终版本源码重新执行的完整回归。

原105834033字节地图SHA-256为 `5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e`，测试前后一致。实际道路路径186点、5249.37 m，真实道路网络2385节点/2620边。整图离线POI索引101504个名称、67808个基础块，完整无匹配和缓存查询均经真实地图验证。原图缺少foot标签，应用明确提示现场核实通行限制。

正式验收要求：精确最终版本完整JVM/API35/Python/Lint和32图审查；原固定JKS证书 `E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22` 签名Release；原P0.8.1公开正式APK覆盖升级并比较schema43、运动/GPS/心率/偏好/地图/路线/GPX实际数据；正常PR合并；独立源码Tag及非Latest Pre-release；独立匿名下载相同APK与源码完整性校验。任何必要门禁失败都不批准发布。

P0.8.1历史版本保护测试的输入固定为其不可变正式源码中的version.properties和release-ledger.json，原断言全部保留。P0.9版本保护独立执行，避免历史测试错误地把新版本当成P0.8.1；其余受保护测试与核心业务文件逐字节检查。

`NEEDS_DEVICE_VALIDATION`：真实手机GNSS、真实BLE心率带、OEM后台行为、真机地图手势、长时间运行和实际户外路线体验。API35模拟器和宿主测试不代表真实手机测试通过。完整步骤见 [40-device-test-checklist.md](40-device-test-checklist.md)，不得为升级测试卸载或清除旧数据。
