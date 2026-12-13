# P0.9.1 路线库入口与规划中文化

路线库直接显示独立「新建路线」与「导入 GPX 路线」。规划菜单、状态、错误、POI、保存及P09详情提供76对中英资源，并修复小屏/中文大字/横屏布局。产品依据仅为Runner Gardenia自身源码和真实原生截图。

- [入口实现](route-library-entry.md)
- [本地化范围](localization.md)
- [代码审查](code-review.md)
- [当前完整交付报告](30-final-delivery.md)
- [真机清单](40-device-test-checklist.md)

当前精确源码05e9cd5fc65349a508b90c65d43d9145e8885839，完整Run49142724535：382JVM、617/618API35（原Skip1）、18专项、277Python、0Error/FatalLint，原始Artifact完整校验和68PNG实际审查通过。单独激活固定密钥及真实覆盖升级重跑；尚未宣称新签名候选、合并或发布完成。之前失败和历史通过记录全部保留，不能代替当前源码验收。

用户委托Agent技术审核，明确independentHumanReview=false。源码签名批准与实际签名产物/发布批准分别绑定真实证据。P090/P081历史发布保持不变，P081继续Latest Stable；真实GNSS/BLE/OEM等保持NEEDS_DEVICE_VALIDATION。
