# P0.9 独立交付门禁

P0.9 使用独立检查、固定签名发布和最终文档追加工作流。历史P0.8.0/P0.8.1工作流、审批文件、Tag和Release不改写。

签名审批只绑定完整成功的精确源码测试、原始JUnit、真实地图收据及32张实际像素审查。固定JKS只进入 android-release Runner 的 RUNNER_TEMP，成功或失败都清理。公开证书为 `E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22`。

正式APK必须通过优化Release构建、固定签名/证书、Application ID、版本、ZIP CRC、alignment、Manifest权限/组件和无原始地图检查。随后在独立API35模拟器安装匿名下载的P0.8.1原始正式APK，准备schema43的运动/GPS/HR、设置、地图、路线与GPX，执行实际 `adb install -r`，逐项比较关键数据；实际打开新旧功能并保存、重新打开和跟随新道路路线。这里不是物理设备验收。

发布审批还要求完整签名升级收据和35张签名APK实际截图审查（32张原历史界面、3张新规划/保存/跟随界面），以及正常PR合并后的源码Tree一致。独立Tag指向实际APK源码，不指向后续文档提交。发布为非Draft、Pre-release、非Latest，保持P0.8.1为Latest Stable。

公开验证由另一个新Runner无认证重新下载APK、Source ZIP和GitHub自动Tag源码ZIP，比较固定签名字节、身份及完整性，并检查P0.8.1未变。最后以文档提交身份独立追加最终交付文档和公共验证收据；不重建或替换已验收APK。

最终必须分别记录产品源码、测试、APK构建、Tag、PR合并、最终文档提交和激活工作流提交，不能混用。所有真实链接、版本分配、哈希与执行统计见最终 `30-final-delivery.md` 和 `final-delivery-identity.json`。

## 已交付身份

- 产品/测试/APK/Tag：`57bcab439ae46e302ab4b3dd2798b4b500055529`。
- 签名控制提交：`d4d820bab8f209d756887a905e0c51445b3e60e3`；签名/实际升级运行：`49058082656`。
- 正常PR #9合并：`fb04f33c02095aa0467c5feee5164635f4c14f2e`；所有产品/版本/构建Tree相同。
- Tag对象：`133c8015e521880ab7494693877f82457c5ed6f4`；实际指向产品源码，不移动旧Tag。
- [Pre-release](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/tag/test-p0-v0.1.0-p0.9.0)：ID`480047009`，非Draft、Pre-release、非Latest。
- 匿名公开验证运行：`49060065574`，新Runner无签名密钥、无下载认证，APK及Source ZIP字节相同，GitHub自动源码ZIP有效，P0.8.1未变。
- APK SHA-256：`308135d3aa297ba88c13e8c4ff55ae73d3debdad3908ba4372a12e5ce889796b`；证书：`E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22`。
- 最终文档提交与blob：由Release的`final-delivery-identity.json`独立绑定；`DELIVERY-MANIFEST.json`补充最终追加文档的完整资产身份，不替换APK或初始构建资产。
