# 实验矩阵

|轴|取值|单位|
|---|---|---|
|MapFile过滤|ON 20/50/100/250/500，OFF|米|
|读取padding|1500/3000/5000|米|
|吸附候选K|1/3/5/10|个|

共6×3×4=72。生产吸附上限始终150米；GNSS精度、750米生产边界缓冲和Way Filter距离互不替代。诊断上限1024查询瓦片、120000节点、240000段、每组30秒；生产保留256瓦片和20秒。扩大诊断读取范围并不更改生产默认值。

每组绑定地图SHA、源码提交、同一有序输入、步行规则；记录filterPredicateActive与filterEffectiveStatus。当查询zoom<=子文件base zoom时标NOT_TRIGGERED，不算有效对照。OFF是关闭过滤的控制组；谓词生效不等于该参数改变了道路图，必须比较实际ways/nodes/edges。

指标包括raw road ways（跨查询重复计数）、walkable ways、节点、边、弱连通分量、最大分量占比、孤立/悬挂端点、候选道路/层/结构/分量/接受原因、吸附距离、GPS精度（无GPS则null）、路径距离、计算/读图耗时、Java已用堆内存与失败原因。内存不是RSS或峰值。

错误使用稳定分类，未知错误不伪装成DISCONNECTED。旧K=1接口错误经实验适配器映射；无向弱分量不能证明有向步行路径存在。

Mapsforge候选的layer为渲染编码（OSM layer+5）；sidecar候选为原OSM layer。wayId=0和osmIdAvailable=false表示.map未提供OSM身份，不把segment序号冒充Way ID。候选reason描述其是否通过几何/距离筛选；最终联合路线选择由路线状态和吸附距离体现。
