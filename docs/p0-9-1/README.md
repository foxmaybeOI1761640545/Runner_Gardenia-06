# P0.9.1 路线库入口与规划中文化

本里程碑仅以 Runner Gardenia 自身源码为产品依据。基线为集成提交 `fb04f33c02095aa0467c5feee5164635f4c14f2e`，包含已发布 P0.9.0 APK 源码 `57bcab439ae46e302ab4b3dd2798b4b500055529`。目标 PR 分支为 `feature/p0-8-0-gpx-route-follow`；不触碰 main 或 Draft PR #7。

路线库现在直接显示独立的「新建路线」和「导入 GPX 路线」。规划的中英文资源覆盖菜单、状态、错误、POI 索引、保存及详情；成功保存后返回来源路线库，沿用其 onStart 刷新。

- [入口实现](route-library-entry.md)
- [本地化范围](localization.md)
- [代码审查](code-review.md)
- [交付状态及证据](30-final-delivery.md)
- [真机清单](40-device-test-checklist.md)

检查工作流为 `.github/workflows/p091-checks.yml`，签名/发布工作流为独立的 `p091-release.yml`，仅接受 `.github/p091/` 中的本里程碑审批。旧批准记录不适用。签名与发布批准初始均为 false。禁止把 Debug APK 作为固定签名升级包。

本次重新交付的精确源码为 `7cb5d338b5f5e60ddde65f952fd73aa5dd76ea6d`，完整回归 Run `49133320740`：JVM382、API35执行617通过/历史Skip1、专项18、Python275全部通过，Lint 0 Error/Fatal（1220 Warning、191 Hint保留）。68张原生PNG完成实际像素审查，原始Artifact完整下载核验。旧ad3验收及所有失败证据保留为历史记录。

用户明确指示「参考之前的版本，由你完成审核。」本轮采用如实标注的用户委托Agent技术审核，`independentHumanReview=false`。源码批准与实际签名产物/发布批准分别绑定证据；不冒充独立人工审核。当前批准仅激活固定密钥构建和实际P090覆盖升级验证，发布审批仍未批准。最终状态见交付报告。

当前签名运行49140366399在真实规划验收失败，未产生正式候选或发布。旧7cb回归与68图审查保留为历史通过；源码审批已关闭。验收脚本原生多行文本替换及真实道路坐标重放已修复，新的完整源码回归启动后以新Run为准，见[test-results/failed-signing-49140366399](test-results/failed-signing-49140366399/README.md)。
