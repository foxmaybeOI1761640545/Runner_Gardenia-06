# P0.8.0 阶段 F 当前门禁状态（2026-12-11）

**F_RAW_AND_633_VISUAL_ACCEPTED — 正在激活固定签名，尚未交付。**

| 门禁 | 当前真实状态 |
|---|---|
| 阶段E | 已验收，16号报告；A～D保留 |
| 最终候选源码 |4cbe69b6a337a0c4757f9d1face4ca9f88e3a7b1；生产主树6440869fc6790135b6218a92e323c2bbb3798ae5与44不变 |
| F实际完整回归 |48850702382成功；API35 591 Tests/590 Executed/590 Passed/0 Failures/0 Errors/1指定历史Skip，JVM308/308，Python225/225 |
| 原始证据独立核验 |Artifact16562119682，256035836bytes，SHA31c3340aecac1eeaf89d780562b120f1264af47f04cd22369f77dd1086c7c69b；CRC/源码/原XML/门禁独立重放全部通过 |
| 生命周期/持久化 |8冷启动+8事务终止+1跟随恢复实际通过；原地图105834033bytes/SHA541206…保持 |
| 633原生截图 |633路径/SHA、627种像素，78联系表及7原图实际审查完成，无视觉阻断；25号报告和逐项清单 |
| 当前签名审批 |基于上述实际证据批准，只签已审查源码；通过现有工作流激活 |
| 固定签名/覆盖升级 |本轮待执行；历史两轮签名失败继续保留18/19号报告，不冒充当前成功 |
| 签名124图/发布审批 |待本轮正式Artifact产生后独立审查；尚未批准 |
| 产品Tag/Pre-release/匿名复验 |尚未创建/执行，尚无公开P08交付 |

v0.1.0-p0.8.0 /6782、com.fox.runner、schema43和原固定证书E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22不变。只使用既有android-release和工作流，不手工Tag/上传/发布。42历史ref、13产品Release/121资产复查不变；PR7 Open/Draft/base正确不合并。10/12和17～24历史报告及原始失败证据全部保留。真实手机GNSS/BLE/OEM仍NEEDS_DEVICE_VALIDATION。
