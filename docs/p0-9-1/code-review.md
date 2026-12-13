# P0.9.1 代码审查记录

审查候选 `ad3a22e25500854dafd61d0d114c86d2eb64ff34`，产品树 `68cd5e80beebbacf9892fdc09108f916bfc7f724`。依据仅为 Runner Gardenia 仓库、原发布 APK 和本项目真实测试输出。最终运行时结果及像素结论见 30-final-delivery.md。

## 入口与返回栈

路线库固定展示原生主要创建按钮和独立次要导入按钮，均有48dp最小高度和资源化可访问性描述。空状态、列表异步刷新不控制这两个按钮的可见性。按钮及 item 9 共用 openPlanner，第一次点击同步设置 opening，onResume 沿用原有复位；规划 Intent 继续设置 p09.fromLibrary 和 SINGLE_TOP。导入仍直接使用原 RouteImportActivity。

来自路线库的规划在原仓库写入完成后返回来源 Activity，路线库原 onStart 刷新；直接调用规划的原测试入口继续保留。创建过程不自动选择跟随路线，不创建Workout或启动记录服务。

## 资源与数据分离

76个默认英文/中文资源键完全对应。PlannerMessages 在Android展示层把稳定Reason和点位序号转换为资源；纯Java道路提取、A*、规划数据及原始诊断字节未改。用户界面没有拼接引擎原始英文异常。NO_MAP、CORRUPT_MAP、OUTSIDE_MAP、NO_ROADS、SNAP_FAILED、DISCONNECTED、RESOURCE_LIMIT、CANCELLED 保留。

详情仅在metadata.planner=p09时格式化结构化S/W/E及类型，坐标与真实名称照原值显示。GPX导入器接受的原name/desc/type继续原样存储和显示，未增加翻译写回。RouteRepository格式、点数上限和原子保存保持原实现。

## 并发与地图生命周期

计算和搜索仍使用原后台worker、generation/searchGeneration校验、取消与资源预算；旧任务结果保护未改。地图管理返回时重开所选本地地图并保留视口和草稿。缺失或损坏地图显示本地化错误，不在失败路径构造直线路线。新入口没有GPS权限申请、定位、Workout、BLE或TrackRecordingService启动调用。

## 响应式布局与实际失败修复

- 首次Instrumentation编译发现Intent泛型推断为Activity，新增入口测试显式指定RouteLibraryActivity类型。
- 实际Mapsforge单击确认晚于Espresso idle；测试等待真实回调并核对实际选点距离。
- 真实节点附近的UI点击得到DISCONNECTED，改为已知连通真实道路段内部位置、高缩放地图点击；道路成功断言和原有断路保护均保留。
- 横屏大字体整行超过可见区域，测试改点实际可见路线名称，不缩小原数据内容或移除详情断言。
- 实际截图发现搜索提示仍横向截断，改为原生多行并关闭水平滚动。
- 横屏原上下布局地图过矮，实际预览不可读；新增横屏原生左右分栏，地图高度专项断言大于160dp。详情横屏使用原滚动容器包含全部原操作。

原始失败XML、日志和PNG持续保存在独立证据分支，失败未转计通过。最终候选要求重新执行专项及完整回归、实际审查全部截图。

## 原业务和发布边界

source-protection.json记录15个关键文件与fb04基线逐字节相同，包含Mapsforge依赖、Manifest、道路引擎、schema43、GPS、BLE、记录、GPX、仓库及跟随。p091_preserve.py进一步拒绝允许清单外的产品、历史发布文档和P0.9.0工作流改动。全部原P09断言保留，仅适配资源标签及删除确认。

独立签名/发布审批初始关闭。3次实际负向准入探针在密钥访问或网络前拒绝未审批操作，未修改审批文件。签名阶段必须使用既有android-release固定密钥，验原P090 APK与同证书，再执行install-r、逐项数据快照和真实签名UI。独立发布还需签名截图审查、正常PR合并、相同APK资产及匿名下载验证。相关未执行阶段保持待审批；真实GNSS、BLE及OEM行为保持NEEDS_DEVICE_VALIDATION。
