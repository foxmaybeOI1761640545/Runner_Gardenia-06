# P0.8.0 阶段 F 发布门禁状态（2026-12-11）

**F_REVALIDATION_REQUIRED_AFTER_SIGNED_OBSERVER_FIX**。产品尚未交付。旧版此文件原文保存在 [13-status-before-final-review.md](evidence/phase-F/13-status-before-final-review.md)，10、12号原始阻断报告保持原样。

| 门禁 | 当前事实 |
|---|---|
| 阶段 E | 已验收，见16号报告；新增生命周期及8种冷启动恢复在完整F中执行通过 |
| 原始地图 | 105834033 bytes，SHA-256 `5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e`，本次再次独立核验 |
| 来源及持久化获取 | 原manifest/attribution保留；独立test-data Release固定资产、长度与摘要，Actions已实际下载验证 |
| F 完整自动化 | 源码 `44f6b9d52cc21166731b7ad9822321556ac248cd`；运行48749734701成功；API35 590 Tests/589 Executed/589 Passed/0 Failures/0 Errors/1历史Skip；JVM308/308、Python221/221 |
| 原始证据 | Artifact16510853272，255552510 bytes，ZIP SHA-256 `d88a878227a13c9f042e1a0148bb378c201657ac0d856c86e4a13901086c029d`；CRC及原始XML/完整日志/源码绑定复核通过；按原源码重跑证据门禁成功，没有重跑590项Android |
| 源码视觉审查 | 633路径及摘要、627种像素、78张分类联系表全部实际查看；另查6张原PNG；无产品视觉阻断。F-V01旧合成地图截图证据局限保留，未作为GPS居中证明 |
| 固定签名 | visual-approval据实际审查填写；提交精确标记后由既有p08-release.yml激活，当前尚未开始 |
| APK身份/证书/优化/alignment | 正式签名APK尚未生成，等待独立验证 |
| P071→P08 install-r / 数据保留 | 尚未执行，禁止卸载/清数据替代升级 |
| 124张签名APK截图 | 尚未生成、尚未审查；源码截图审批不能替代 |
| 产品Tag / Pre-release / 匿名复验 | 尚未创建/执行，publication-approval保持未批准 |

实际产品源码为44f6b9d，不是后续审批或报告提交；src/main树为 `6440869fc6790135b6218a92e323c2bbb3798ae5`。版本v0.1.0-p0.8.0 /6782，Application ID com.fox.runner。原Environment android-release及固定证书要求不变。只有签名、真实无损覆盖升级、124张签名像素审查和独立匿名公开验证全部成功后才能宣称交付。

完整收据和逐图登记见 [17号F验收报告](17-phase-F-evidence-and-visual-acceptance.md)。原分支和PR #7 Open/Draft保持，不合并。真实GNSS、BLE射频、OEM后台/返回手势及真实微信接收保持NEEDS_DEVICE_VALIDATION。

## 签名运行后的当前门禁更新

48784798984已实际固定签名并完成两轮升级取证，原图和原始数据保留收据通过，但两次整体原生验收分别失败于GPX临时文件观察竞态和ElementTree叶节点真值错误。已进行最小观察器修复，src/main未改。旧44f6b9d接受记录保留，当前visual-approval撤回，必须对新源码重新执行完整F并重审新Artifact/截图后再签名。25项P08签名场景、124图审批、发布均未完成；见19号报告。上表是首次签名前的历史门禁事实，不能当作修复后源码已通过。
