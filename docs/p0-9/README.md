# P0.9.0 — Offline Destination & Route Planner

P0.9.0已作为独立[测试Pre-release](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/tag/test-p0-v0.1.0-p0.9.0)发布：Draft=false、Prerelease=true、Latest=false。`NEEDS_DEVICE_VALIDATION`：真实手机GNSS、BLE心率带、OEM后台、地图手势、长期稳定性及户外体验尚未执行；P0.8.1继续为Latest Stable。

Version Name `v0.1.0-p0.9.0`，Version Code `6784`，Application ID `com.fox.runner`。产品/测试/APK/Tag源码为`57bcab439ae46e302ab4b3dd2798b4b500055529`；[PR #9](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/pull/9)正常合并提交`fb04f33c02095aa0467c5feee5164635f4c14f2e`。签名、公开验证和最终文档提交独立记录，不能替代APK实际源码；Source ZIP对应源码冻结点，后续最终收据见Release资产。

[固定签名APK](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/RunnerGardenia-P0-Release.apk)，3399948字节，SHA-256 `308135d3aa297ba88c13e8c4ff55ae73d3debdad3908ba4372a12e5ce889796b`；[完整应用源码ZIP](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.0/RunnerGardenia-P0.9.0-source.zip)，SHA-256 `0924ff44e9ae0bc1174dd96d625996624bbbb3180a704c4713e8dbaa0d786afe`。独立匿名重下载与签名/身份/CRC/alignment/无地图、自动Tag源码ZIP及原P0.8.1未变检查均已通过。

完整实际结果：JVM382/382；API35共611项、610通过和1项经核实的原Skip；Python263/263；Lint0Error、1150Warning、191Hint。真实原图、32张新UI及16份完整地图帧收据、35张签名升级截图已审查；API35实际覆盖安装及数据保留通过。全远程版本审计见`evidence/final-version-audit.json`，所有历史版本分配保留。

产品基线是 P0.8.1 APK 的真实源码 `89d5f80b766ec53e79bd2a30212ca37ece697889`，开发使用已有 `feature/p0-9-destination-route-planner`，目标仍为 `feature/p0-8-0-gpx-route-follow`。

从路线库工具栏进入离线规划。支持地图单击、原生长按菜单、整张已安装地图的离线 POI 名称搜索和经纬度输入，也可从菜单切换到可见区域搜索。选择起点、终点和最多20个途经点；途经点支持插入、替换、移动及删除，修改后取消旧任务并按新顺序重新规划。可取消，失败保留选点，不画直线代替成功。

## 架构

- `PlannerDraft` 保存不可变的有序选点，SavedStateHandle 保留旋转和进程恢复后的草稿；成功路线需重新计算，不恢复虚假的成功状态。
- `MapsforgeRoadReader` 在独立工作线程上打开独立 MapFile，以 zoom16 网格限制选点包络加1.5 km边距，最多256个空间网格请求；每格按地图最高详细级别读取，避免因显示缩放级别遗漏台阶和细小步道。读取实际 Way 几何和通行标签，不修改 Mapsforge 静态参数。
- `RoadGraph` 分离道路提取、去重、图构建、线段吸附和 A*。仅共享坐标顶点连接，按微度规范化 Mapsforge 块相对坐标，分离高度层以及桥隧内部。视觉相交不视为路口。桥隧端点只在同一编码高度层和明确共享坐标时连接；无法确认的连接保守保留为断点。
- 步行策略排除高速、快速路、施工、私有/禁止通行和适用 foot 限制。机动车 oneway 不直接限制步行，显式 oneway:foot 生效。权重至少为1，使球面距离启发式可采纳。吸附到实际道路线段，再建立临时分割节点，限制150 m；线路长度仅含道路几何，不含吸附偏移。
- 每条请求最多120000节点、240000边、20秒和20个途经点。超限明确失败。已读局部道路网络之外不假设可达；局部断点失败不等于全图不存在路线。
- POI 搜索直接读取 Mapsforge PointOfInterest 的 name。整图首次在后台分批读取详细子文件基础块，每批最多8×8块，最多80000块和90秒。只保留有名称的条目（最多120000条、2000000个UTF16字符），不保留全图道路/无名称POI；索引按安装地图UUID、大小及修改时间缓存，后续查询复用，地图缺失或改变时不返回旧缓存。每次最多100条真实匹配，达到显示上限明确提示。索引未完整建立时报告资源限制，绝不伪称无匹配。也提供最多256空间网格的可见范围搜索，范围过大提示放大地图。完整索引查询没有结果时明确显示无匹配，不使用在线服务。
- `PlannerRoutes` 将结果保存为现有 Route/RoutePoint/RouteSegment，途经点写入原有 metadata/name，复用 RouteRepository 的事务、校验、路线库、详情、地图和 RouteFollowController。未改变 SQLite schema43。
- 新 Activity 不读取定位权限、不创建 Workout、不启动 GPS 或运动记录，不引入网络权限、地图 SDK、服务或第二套存储。

## 原图数据的实际限制

本次105834033字节原图的 SHA-256 固定为 `5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e`。实际读到 highway、access、oneway、bridge、tunnel、name 和编码 layer，存在真实道路连通路径及名为“东山县”的 POI。但是原图没有保留 foot 标签，不能宣称它完整包含所有现实步行通行限制。引擎识别存在的 foot 限制，并在该地图的结果中明确提示数据限制，现场道路与标志仍需核实。未经确认的立交连接不通过视觉交叉补造。

## 证据

`evidence/` 保存重新读取的 GitHub 身份、版本审计和原始地图探测；`test-results/` 保存本次精确源码的测试统计与原始 XML 身份；`release/` 保存签名、升级和公开验证。宿主探测不是 Android/真机验收，历史 P0.8.1 结果不会计为 P0.9 本次执行。

最终状态与交付链接见 [30-final-delivery.md](30-final-delivery.md)，真实硬件清单见 [40-device-test-checklist.md](40-device-test-checklist.md)。所有未执行的物理设备项目标记 `NEEDS_DEVICE_VALIDATION`。
