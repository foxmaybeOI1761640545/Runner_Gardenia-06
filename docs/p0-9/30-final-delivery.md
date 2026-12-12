# P0.9.0 最终交付记录

状态：开发候选，完整门禁正在执行。未签名、未升级验收、未合并、未创建 Tag、未发布。本文只记录实际完成的阶段，不把代码完成或 Debug 构建当成正式交付。

候选 Version Name `v0.1.0-p0.9.0` / Code `6784` / Application ID `com.fox.runner`。6784尚未正式分配，需在 Phase D 重新核对远程版本占用。

已通过 GitHub API 重新核对 P0.8.1 Release 479485326（Stable、Latest、非Draft），Tag 解引用到 `89d5f80b766ec53e79bd2a30212ca37ece697889`。匿名下载原始 APK：3365272字节，SHA-256 `ae0e25be34d9aa8bc70aa8f75b9082640c6d118f0d30d2eae428ce7780027ae2`。PR8实际合并提交 `990f02dd7ae1d9b92874d6cd4780c61975ebec0d`。

重新读取原 Release raw-test-evidence.zip 中的回归 XML：JVM Tests/Executed/Passed=343/343/343、Failure/Error/Skip=0/0/0；API35 Tests/Executed/Passed=600/599/599、Failure/Error/Skip=0/0/1，唯一Skip为 `TrackRecordingServiceStateMachineTest.recording_stopGPS_noop`。这是历史基线，不是本次P0.9结果。

本地新增核心34项、原图专项3项运行成功。尚无完整 Gradle/Android 精确源码验收，不据此批准发布。宿主实际道路探测：36瓦片、641个highway Way读取、2385节点、2620边；A*路径186点、5249.37 m，直接距离4247.83 m；原图POI名称搜索成功。原图测试前后SHA一致。原图缺少foot标签，限制如README所述。

## 尚未满足的门禁

完整JVM/API35/Python/Lint、32张P09截图和实际视觉审查、最终版本分配与复测、固定JKS签名、实际P081覆盖升级、PR9审查合并、独立Tag、Pre-release、匿名公开下载和完整源码ZIP均待完成。

固定证书要求：`E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22`。没有生成或获取新的密钥；未修改P081发布资产。

`NEEDS_DEVICE_VALIDATION`：真实手机GNSS、真实BLE心率带、OEM后台、真机地图手势、长时间稳定性和实际户外规划。自动化或模拟器结果不能替代这些项目。
