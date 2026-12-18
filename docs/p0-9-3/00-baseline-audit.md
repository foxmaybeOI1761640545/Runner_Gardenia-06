# P0.9.3 基线审计

2026-12-18 核对 GitHub PR 元数据、所有远程 heads、tags 和 releases。原工作区 work 无修改，新分支本地、远程均不存在。采用稀疏工作树，历史证据仍在 Git 树中。

* #10 已合并至 feature/p0-8-0-gpx-route-follow，集成提交 bb26095ebf081af8dab3c6ef9994e1d2c6b4048b。
* #11 OPEN / DRAFT / NOT MERGED，源 feature/p0-9-2-offline-map-reliability-routing-lab 的远程 HEAD 与 PR 均为 a7bc4187100eee35a39ed2fe792545ec3259871c。以此为父提交建立 feature/p0-9-3-driving-gps-recording-integrity，堆叠草稿 PR 面向 #11 源分支。待 #11 由维护者集成后核对实际产品树，另行决定改目标。未操作 #11、main、delivery、签名或发布。
* git merge-base --is-ancestor 确认产品 634a5dd854d4d8e2989966d05889fb8522b09cd7。对 src、tools、build.gradle、version.properties 的差异为空。专属检查 49471542804 成功，资产验证 49482474297 成功。旧通用发布工作流 50235687163 在版本计划失败，未签发版本。
* 继承 RoutingLabActivity、RoutingExperiments 的 6 种 Mapsforge Filter × 3 范围 × 4 种 K、RoadGraph 多候选和分量、PlannerLocation/PlannerViewModel 起点及初始视野、PersistentPlaceIndex SQLite、RoadTopologyStore 与 build_topology.py、诊断 flavor 和 unsigned RC 配置、P092 JVM/原生用例及 docs/p0-9-2/evidence/final 全部交付证据。
* version-audit.json 保存 26 分支、18 标签、18 份 Release 含地图、17 份 build-info、所有可达台账与版本文件的变更提交、795 次 CI 运行和 679 个资产的索引统计。检查所有分配、预留和内部编号，历史最大 6786，未发现更高构建身份。保留该台账中预留的 tag 名，不创建该 tag。分配 6787。
