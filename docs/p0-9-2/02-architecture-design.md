# 架构与边界

P0.9.1 集成提交 bb26095 是基线。保留 Java/XML、原生 Mapsforge、原数据库 schema43 和运动服务；134 个 GPS/BLE/记录/数据库/GPX/跟随相关文件已逐字节核对未变（protected-files.json）。

PlannerLocator 只管理自己的 LocationManager GPS_PROVIDER 前台监听，默认30秒，结束/取消/页面停止时移除。PlannerViewModel 保存原始位置、精度、来源、墙钟和单调时间、缓存标记，并以请求代号与草稿修订号防止晚到结果覆盖用户操作。单调时间拒绝过期及未来位置，设备重启后的缓存不冒充实时坐标。

PersistentPlaceIndex 按地图 SHA + 索引版本3分文件。每批 named items 和 next_batch 在一个 SQLite 事务中提交；ready=0 时禁止查询，ready=1 后排序确定。中断重新进入从已提交批次继续；quick_check 检测损坏后重建。所有读取/哈希/数据库工作在串行后台执行器。

RoadGraph 保留原A*和步行方向规则。新增显式OSM ID身份、弱连通分量统计、K<=10候选，以及跨所有途经点的一致候选选择。生产用K=3、1500米读取缓冲、150米最大吸附；原K=1接口和原测试保留。sidecar存在且SHA/数据库校验通过才使用；否则保持保守Mapsforge几何图，不删除layer隔离。

诊断 flavor 使用 com.fox.runner.diagnostic；FileProvider/ContentProvider 均使用 ${applicationId} 权限名，私有文件目录隔离。诊断界面在 :routing_lab 进程，不启动MapView。静态Way Filter设置在该进程独占锁内串行运行并finally恢复，不触碰主渲染进程。

限制：精确OSM拓扑仍需要与现有地图同源的PBF；旧.map无法补回已丢失ID。矩形范围不证明行政区polygon内部实际覆盖。sidecar使用带SHA的不可变数据库文件与AtomicFile选择器发布，导入失败保留上一个选择；仍需真实同源sidecar的设备导入验证。
