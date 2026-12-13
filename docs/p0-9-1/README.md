# P0.9.1 路线库入口与规划中文化

本里程碑仅以 Runner Gardenia 自身源码为产品依据。基线为集成提交 `fb04f33c02095aa0467c5feee5164635f4c14f2e`，包含已发布 P0.9.0 APK 源码 `57bcab439ae46e302ab4b3dd2798b4b500055529`。目标 PR 分支为 `feature/p0-8-0-gpx-route-follow`；不触碰 main 或 Draft PR #7。

路线库现在直接显示独立的「新建路线」和「导入 GPX 路线」。规划的中英文资源覆盖菜单、状态、错误、POI 索引、保存及详情；成功保存后返回来源路线库，沿用其 onStart 刷新。

- [入口实现](route-library-entry.md)
- [本地化范围](localization.md)
- [代码审查](code-review.md)
- [交付状态及证据](30-final-delivery.md)
- [真机清单](40-device-test-checklist.md)

检查工作流为 `.github/workflows/p091-checks.yml`，签名/发布工作流为独立的 `p091-release.yml`，仅接受 `.github/p091/` 中的本里程碑审批。旧批准记录不适用。签名与发布批准初始均为 false。禁止把 Debug APK 作为固定签名升级包。

最终未签名验收源码为ad3a22e25500854dafd61d0d114c86d2eb64ff34，CI 49097334784：JVM382通过、API35执行617通过617/历史Skip1、专项18通过、Python269通过、Lint0错误，68张实际PNG技术审查完成。固定签名、P090覆盖升级及合并/发布尚待独立审批。
