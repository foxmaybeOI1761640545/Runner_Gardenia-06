# 离线地点搜索

旧代码readPoiData只读点状POI，索引在ViewModel内存中。新生产搜索读取readNamedItems，包括POI、Named Way和道路名；保存源数据中存在的name、中文/英文name、alt_name、official_name、short_name、int_name、loc_name、ref。Mapsforge生产阶段未保留的别名无法在客户端恢复。

NFKC归一化、Locale.ROOT小写和空白归一化支持中文及全角英文。SQLite以原名/坐标去重，按完全匹配、归一化名称、原名、纬经度排序。全图和当前视野使用同一完成索引与明确边界过滤，前100条截断会标记不完整。

索引版本2与地图SHA绑定；逐批事务checkpoint可恢复，未完成不出结果；进程重启复用；换图使用不同文件；损坏重建，不在主线程建立。当前为后台SQLite instr包含查询，未引入未经验证的FTS中文分词。

Native专项测试包含真实地图完整索引、重开后同查询同排序、视野范围和损坏文件重建。重开数据库不是Android进程被杀死的同义词；真正进程终止重启仍需独立设备/ADB流程核验。
