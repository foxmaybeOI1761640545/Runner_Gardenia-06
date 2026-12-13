# 规划页面本地化

默认英文为 values/p09_strings.xml，通用中文为 values-zh/p09_strings.xml，覆盖 zh-CN。两份目录具有相同资源键。用户名称、真实 POI、坐标和 GPX 原始元数据保持原样。

覆盖标题、新建与导入、选点目标、起终点及途经点、长按菜单、替换/插入/排序/删除确认、搜索与非法坐标、保存名称及非空校验、路段和道路吸附距离、POI 索引进度/无匹配/前100条、取消、资源限制及地图管理。

PlannerMessages 仅属于 Android presentation 层。RoadGraph、MapsforgeRoadReader 和 PlannerRoutes 的纯 Java 算法与原始诊断保持不变；用户界面按 Failure.reason 和 pointIndex 生成本地化描述，保留 NO_MAP、CORRUPT_MAP、OUTSIDE_MAP、NO_ROADS、SNAP_FAILED、DISCONNECTED、RESOURCE_LIMIT、CANCELLED。内部异常消息不直接拼接到界面。

仅对 metadata.planner=p09 的详情，将结构化 planner.S / planner.W1..20 / planner.E 格式化为当前语言。旧 P0.9.0 路线同样生效。描述和类型在显示时转换，不改写 Repository 文件；普通导入 GPX 描述仍显示原文。中文不写进算法数据。预览与默认路线名来自当前资源，用户最终输入的名称原样保存。

保护：Mapsforge 0.25.0；真实 Way 几何、去重、桥隧与层隔离、步行通行策略、线段吸附、加权 A*、多段规划、POI 全图索引/缓存、后台取消、SavedStateHandle、原子保存不变。20途经点/120000节点/240000边/20秒/150米/90秒/100结果及原路线库点数上限不变。

新增资源与真实中英文 UI 测试；中文失败状态及所有八类错误描述均验证，名称对话框验证空值错误；详情验证中文显示。纯内部诊断不属于需要翻译的 UI。

默认英文与通用中文共有 76 个完全对应的规划资源键。搜索框使用原生多行文本输入并禁用水平滚动，使较长提示在320dp和大字体条件下可换行；继续保留128字符限制和IME搜索操作。途经点目标下拉框使用原生可换行TextView和48dp最小高度。


最终精确源982b2afc的zh-CN和默认英文原生测试及68原图实际审查通过；Release实际resources.arsc逐ID核对75个已使用P09资源的默认英文/通用zh配置，唯一未使用p09_hint正常优化移除，按钮/菜单/错误/保存/详情所需资源均在。签名APK原生会话为英文，不将它写成额外签名中文版测试；中文布局由同源码原生测试和实际Release资源映射共同验证。公开包与审查包字节相同，见[最终报告](30-final-delivery.md)。
