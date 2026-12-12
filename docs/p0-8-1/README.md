# P0.8.1 — History Visualization

基线：`c14512c1f13b12a884923007a45c87a8214e31c6`（用户指定 P0.8.0 产品源码）。开发分支：`feature/p0-8-1-history-visualization`。

开始时原 checkout 为 `work` / `9b5d7b0`，工作区干净，不包含 P0 源码。使用独立 worktree `/workspace/Runner_Gardenia-p081`，精确从指定提交创建分支；未更改原 checkout、main、P0.8.0 分支或任何 Tag/Release/签名材料。历史大体积证据使用 sparse checkout 留在原 Git 树，未删除。版本号不变，仅 Debug 检查，不发布。

## 范围与代码复用

仅新增历史运动轨迹和速度曲线。列表结构、原统计文本、心率曲线及其统计、导出/分享/确认删除均保留。复用 `WorkoutRepository.forEachPoint()` / `TrackPointIterator`（自动关闭 Cursor）、`TrackStatisticsUpdater` 累计时钟、`ChartPoint` / `ChartView`、`UnitSystem`、`OfflineMapRepository` / `OfflineMapView`、`RouteGeometry` / `MapRouteSegments` / `MapViewport`。

新增：`HistoryTrackData`、`HistorySpeedChartModel`、`HistoryVisualization`、`HistoryRouteView`、`HistoryMapCoverage`、`HistoryMapSelector`。修改：`P0HistoryActivity`、`P0HistoryViewModel`、`OfflineMapView`、`ChartView`、`p0_history.xml`。新增默认英文/简中 `p081_strings.xml`、3 个 JVM 测试类、`P081HistoryVisualizationTest` 和 `HistorySpeedChartViewTest`、专用非发布 CI 和证据脚本。

未修改 GPS/BLE、录制服务/生命周期、数据库 schema43、Repository 业务语义、GPX、P0Navigation、路线库/跟随、权限或依赖。

## 历史地图选择与回退

后台遍历记录时，先对全部有效原始轨迹点累计精确经纬度包络以及 zoom14 去重瓦片集合，再做显示降采样。先尝试全局当前地图，再按安装顺序检查其他地图。每个候选只打开一次：包络完整包含、`supportsTile()`、每个去重采样瓦片 `readMapData()` 返回实际 ways/POIs 全部通过后，将同一已打开 MapFile 转交 UI 渲染器；未选中、损坏、缺失、异常和过期句柄关闭。完全不调用地图 `select()`，不写全局选择。

已实际阅读 Mapsforge **0.25.0 官方 sources JAR**：`MapFile.supportsTile()` 仅边界相交+zoom，不能证明真实覆盖；`readMapData()` I/O 异常可返回 null，块解析异常也可能产生非 null 空结果；`isWater` 已停止设置。因此不能只判断存在、supportsTile 或非 null（另有非 null 空数据负例测试）。实现采取保守策略：空瓦片也回退。这可能使没有矢量要素的合法荒野/海域选择独立轨迹，避免展示误导性半覆盖地图。瓦片特征是采样可用性证据，不能证明采样点附近每条道路均存在。最多 4096 个不同 zoom14 瓦片；超出预算或极区无法可靠确认覆盖则回退，不增加无限 I/O。

无地图时实际使用独立 Canvas `HistoryRouteView`，不创建空 OfflineMapView。主题 gardeniaAccent、真实坐标、RouteGeometry 投影/有界抽样；起点绿色圆点、终点橙色方形（地图内为不同尺寸标记），重合端点仍可辨。无障碍描述含端点坐标/单点说明；可见图例说明颜色。无 GPS 时明确显示空状态，不影响统计。地图模式沿用 Mapsforge 风格/缩放/移动，使用保存轨迹、起终点，无当前位置、权限、定位或录制请求。

## 数据准确性

保留手动/自动开始、暂停/恢复、IDLE、15 秒 GPS 缺口语义。BLE/心率独立样本不切断 GPS。无效坐标及超出当前 GpsMotionFilter 20m/s + 8m/有界精度包络的跳点不参与估算/连线。不会再次运行定位滤波器改变已保存坐标。日期变更线由 RouteGeometry 短经差投影和 MapRouteSegments 地图接缝分段处理。单点仅标记。

速度读取已保存 `position().speed()`；当前 schema 已把 GPS/BLE 速度归一在同一列，历史无法恢复两种传感器同时采样的来源优先级，不虚构来源。无位置的 BLE 速度可显示。仅原始速度缺失且同一连续有效 GPS 段、0 < dt <= 15 秒、通过跳点包络及 0..20m/s 可靠性范围才估算。不跨断点插值。存在估算时可见说明和无障碍均注明。无可靠速度则“暂无速度数据”。保守速度上限与当前跑步 GPS 质量规则一致，超过范围的旧导入数据会被过滤。

累计横轴复用 TrackStatisticsUpdater，以仅含时间/段类型的副本输入，不重算或改写已保存统计；暂停期间传感器样本忽略，恢复后时间不计暂停。单位转换在 Worker 用现有 Speed/UnitSystem 完成；页面恢复/重建重新加载。速度模型保留时间顺序的桶最小/最大值、端点和遗漏断点标记，最多 2000 个速度点（ChartPoint 断点空值另占最多 2000）。轨迹沿用 RouteGeometry 有界逻辑，最终最多约 4000 个点。ChartView 仅加 `setSpeedOnly()`，空值断线仅作用于该模式，原实时/心率系列行为保留。

## 线程与生命周期

沿用 P0HistoryViewModel 单一 Worker：数据库、轨迹遍历、包络/瓦片读取、速度计算和单位转换全在后台。代数 token 在遍历中检查，旧任务不能覆盖新记录。切换立即清除旧展示/心率，页面销毁丢弃过期结果；ViewModel 保留选择，旋转重建可恢复。MapFile 单一所有权由 VM 暂存后转给 Activity，未领取句柄在新请求/清除时关闭，已领取句柄由 `OfflineMapView.clear()` → Mapsforge `TileRendererLayer.onDestroy()` 关闭（已查依赖源码）。Activity 销毁释放渲染器；新 Activity 重新获得一个文件，避免使用已关闭句柄。图形尺寸变化仅对有界显示点做投影。

## 测试与执行记录（持续更新，以最终证据为准）

- 本地新增纯 JVM：**33 tests, 33 passed, 0 failures/errors/skips**。使用 JRE21 + Eclipse ECJ Java17 编译（环境未提供 javac），JUnit4.13.2 和实际 Mapsforge0.25.0；结果 `work/local-jvm.log`。这是补充验证，不等同 Gradle 全套通过。
- 全部原 Python 辅助回归本地实际通过：231 tests, 231 passed, 0 failures/errors/skips（恢复 sparse checkout 未展开的原始测试夹具后重跑；第一次缺夹具的8个错误保留在 work/helpers.log）。
- 基线保护脚本实际通过：374 原测试/受保护业务文件逐字节不变。
- 本地 `./gradlew --no-daemon --no-configuration-cache --no-build-cache testReproducibleDebugUnitTest`：**失败于配置阶段**，AGP9.5.0 Google Maven 网络不可达，没有执行任何 Gradle 单元测试。
- 环境没有 Android SDK/emulator；按 AGENTS.md 不在 Cloud 安装 SDK，使用 Actions。
- CI 48941304480（d8d75e06）：产品 Java 编译成功；Gradle 单元 340 tests / 339 passed / 1 failure / 0 errors/skips。失败为原 RealMapFileTest 缺失 RG_REAL_MAP 测试输入，后续步骤未执行；已按原 P0.8.0 流程将固定真实地图准备提前到单元测试之前，不修改测试。首次 48941138058 在检出历史大文件阶段取消，0测试，改用稀疏检出。
- Android 编译、Lint、Debug APK、API35 全套回归及新增原生 UI 测试：待当前源码 CI 实际运行。八种主题截图：待运行及实际像素检查，不能据文件存在宣布通过。

新增 JVM 覆盖：正常/空/单点/多段/暂停恢复/IDLE/GPS 缺口/非法坐标/跳点/跨日期线/十万点；GPS/BLE/旧 SENSORPOINT/室内速度、GPS 估算、传感器优先、零/逆序时间、非法速度/长缺口、极值和断点降采样；无地图/优先当前/部分覆盖/其他候选/损坏/读取异常/取消/句柄所有权；真实固定小地图矢量瓦片、包络不足、空路径和极区保守回退。

新增 API35 测试覆盖：独立轨迹及心率保留、旋转、完整地图/损坏当前地图改用另一张且不更改全局选择、部分地图回退、纯 BLE/公英制切换、累计时间排除暂停及估算断点、快速切换、四主题 Light/Dark 实际地图/独立轨迹/速度/原心率截图。保留原列表、GPX保存分享、确认删除、路线/地图/GPS/BLE/主题全部测试。

## 未完成/限制

当前 Android/视觉结果待执行，尚不能宣布完整验收。实际 GNSS/BLE 硬件与 OEM 验证仍需真实设备；合成记录/API35 不证明硬件兼容性。未进行 Release、Tag、正式版本分配或固定证书签名。
