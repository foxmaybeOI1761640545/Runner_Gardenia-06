# P0.9.1 交付状态

状态：实现候选，测试和审查进行中；尚未签名、尚未发布，不是安装验收完成的版本。

## 身份与基线

- 新分支：feature/p0-9-1-route-library-entry-localization。
- 集成基线：fb04f33c02095aa0467c5feee5164635f4c14f2e。
- 已发布 P0.9.0 APK 源码：57bcab439ae46e302ab4b3dd2798b4b500055529。
- 原 APK：3399948 bytes；SHA-256 308135d3aa297ba88c13e8c4ff55ae73d3debdad3908ba4372a12e5ce889796b，已实际下载核对。
- 新候选：com.fox.runner / v0.1.0-p0.9.1 / 6785，已完成所有远程版本审计后独立预留。
- 固定证书必须为 E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22。

## 门禁

version-audit.json 实际审计55个远程引用、16份已发布构建身份、683个工作流记录及634条资产元数据，最高已用 Code 为6784。历史版本记录及所有现有 Release 保留。

本机无 Android SDK，遵守仓库要求，不安装 SDK；Android/JVM/真实地图/API35/Lint/Debug 使用 Actions 的原 Wrapper、AGP、JDK21/source17、API35 和 Asia/Singapore。Python 辅助测试在本地真实执行，原始失败与修复后日志保留。后续最终结果必须从本轮原始 JUnit XML 统计 Tests、Executed、Passed、Failures、Errors、Skipped，不能将历史 Skip 算作通过。

独立 p091-checks 覆盖原回归及7个新增入口/Locale/视觉测试。原 p09 工作流和审批文件未修改。独立 p091-release 保留 android-release 环境、临时 JKS 清理、固定证书及签名候选隔离，并要求独立的本轮来源/原始测试/截图审查批准。

## 待完成证据

- Git SHA / PR / Workflow Run ID：本轮提交及远程运行后填写。
- JVM、API35、原地图与 A*、专项入口/中英 Locale、Lint、Debug：待本轮实际报告。
- 四套主题和明暗、小屏/横屏/大中文字体：待实际 PNG 审查。
- 固定签名 Release APK 大小、SHA-256、证书：BLOCKED_PENDING_INDEPENDENT_APPROVAL。
- P0.9.0 → P0.9.1 install-r 数据保护：NOT_RUN_REQUIRES_APPROVED_FIXED_KEY_APK；独立脚本强制旧版6784、原APK哈希及同证书，不接受6783替代。
- 合并及独立 Pre-release：BLOCKED_PENDING_PUBLICATION_APPROVAL；不得替换P0.9.0，P0.8.1继续Latest Stable。
- 真实手机：NEEDS_DEVICE_VALIDATION。

签名前需要对确切测试提交、报告资产哈希和实际全部截图进行独立审批；发布前还需签名升级结果、签名截图及正常 PR 合并的独立批准。未批准不会自动进入签名或发布，也不会沿用 P0.9.0 批准。
