# 本地专用 JVM 证据

源码 bfebf048047015f66148526b1b5b670a35a9ba44；ECJ Java17 编译，实际 JUnit4 运行。200 个方法执行通过、0失败/错误/跳过；它们是 CI 全集的子集，不与 CI 统计累加。原 XML 原样保留。真实地图 SHA5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e，105834033字节。

ExtraMatrices.java 是实际两组实验输入驱动，使用仓库已有公开测试坐标，不是用户定位。144行输出保存在上级 experiment-results.json/csv。计时/Java已用堆不是手机性能。RoadGraph、RoutingExperiments 相对 bfebf048 逐字节未变；MapsforgeRoadReader 后续只新增/优化名称块读取，路由 read 方法未变；最终 CI 另有独立72行矩阵。
