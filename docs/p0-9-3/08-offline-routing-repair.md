# 离线步行规划与道路对照

## 修改

RoadGraph 将实际共享的端点去重，避免同一路口的多条臂占满最近候选。保留多途经点联合选择，每个中途点在两段中使用同一选择。默认 K=3，仅在合法候选不连通或无合法路径时试 K=10。Mapsforge 在相同预算内可从 1500 米读区再扩大至 3000 米。读取范围与吸附半径相互独立，最大吸附仍为 150 米。保留失败草稿和本地捕获。

步行图继续检查 highway、foot、access、条件限制、步行单行和方向限制。A* 仅使用可走边。没有原始节点时，以微度位置、layer 和桥隧类型构建节点，不凭邻近或投影交叉连接两层。原始拓扑只允许实际共享的 OSM node ID 连接桥隧出入口，校验同 ID 的位置冲突。资源超限或地图缺失均不生成跨层直线替代路径。

## 实测

没有原失败的完整选点、顺序和当时的选图快照。以下为两组公开真实地图样本，沿用既有东山短线和 P0.9.1 三点样本，不代表已复现用户原路线。每组执行 Filter 关闭与 20、50、100、250、500 m 五档，读取半径 1500、3000、5000 m，K 为 1、3、5、10。每个组合只计一次。共 6 个本地矩阵 432 次，CI 独立重复短线的 72 次不重复汇总。

| 数据源 | 短线 | 三点 | 三点 K=1 | 三点 K=3/5/10 |
|---|---:|---:|---:|---:|
| 固定正式地图 | 72/72 | 54/72 | 0/18 | 54/54 |
| 独立 PBF 地图，裁切开 | 72/72 | 54/72 | 0/18 | 54/54 |
| 同一独立 PBF，裁切关 | 72/72 | 54/72 | 0/18 | 54/54 |

三点单候选的 18 组失败均为 GRAPH_DISCONNECTED，原始行保留。独立地图关闭裁切后，三点读区的连通分量从 47–145 减至 26–87，仍未让 K=1 成功。固定地图 K≥3 的三点距离约 5145.33 米。K=3 在这些样本上已有可行解，不能用它们声称扩大 K 改善了成功率。新增小图测试覆盖三个近处孤立分量和第 4 个合法途经候选，验证触发回退的情形。

[六组原始 CSV、JSON 与汇总](evidence/road/summary.json)记录过滤器是否真正起作用、道路和分量、候选、距离、时长、资源及失败原因。覆盖字段为 BBOX_ONLY_POLYGON_UNVERIFIED，不能据此保证完整行政区或所有道路均在地图内。

## 同源性与拓扑

固定地图 SHA-256 为 `5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e`，105834033 字节。历史 China 261112 输入目标哈希为 `c2f4fb0e0239219c4b9f02a90355f65c0d2986d7c3c948324acc72000a6f8be3`，本次获取历史镜像返回 404，未将其标记为同源验证。

独立使用 Geofabrik [Fujian 261217](https://download.geofabrik.de/asia/china/fujian/fujian-261217.osm.pbf)。从同一裁出 PBF 分别生成 Mapsforge 和 SQLite，未覆盖正式地图。见[输入与产物散列](evidence/road/inputs.sha256)、[拓扑绑定](evidence/road/sample.manifest.json)。SQLite 含 16293 个原始节点、2068 条 way、19516 个关联。只读 SQLite 经节点和方向标签转换后交给生产 RoadGraph，产生 15339 个步行节点、16340 条边、27 个分量。[同一三点样本](evidence/road/sidecar.txt)在 K=1、3、5、10 全部成功，约 5145.39 米。该实验使用完整裁出拓扑和宿主机读取，图构建范围与 Android 有界读取存在差异，无法单独归因于某个桥或隧道。

复跑可在临时目录设置 REPO_ROOT，准备 Osmosis 0.49.2、Mapsforge writer 0.25、pyosmium，核对 inputs.sha256。依次执行 prepare.sh 和 noclip.sh，使用仓库 docs/p0-9-2/evidence/final/host-matrices/ExtraMatrices.java 和生产 planner 代码对每个地图传入文件、散列、源码提交、输出目录。在同一目录执行 `python3 convey.py | java -cp "$CLASSES" Sidecar`。地图写入时间元数据可令新产物散列不同，应绑定本次实际产物。公开样本使用 © OpenStreetMap contributors，数据许可 [ODbL](https://www.openstreetmap.org/copyright)，未分发用户地图。
