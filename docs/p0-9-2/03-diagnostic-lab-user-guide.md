# Offline Routing Lab 使用

1. 安装Diagnostic APK。它与正式版数据隔离；进入地图管理，通过现有文件导入选择相同.map，核对Map Data Diagnostics中的SHA。
2. 路线库→新建路线。可手动选点、离线搜索、定位到我的位置或以我的位置为起点。
3. 规划菜单→Offline Routing Lab。所有实验参数只在诊断包中开放。
4. Routing Experiment Runner 每行输入纬度,经度，顺序S、途经点、E，2–22行；默认东山公开示例不是GPS。
5. Run All Experiments依次运行72组合。相同过滤/读取范围只建图一次，复用4个K。可取消，已完成结果写入历史。
6. 失败路线自动保存在本地；Capture Failed Route / Queue可选取并加入实验输入，运行前验证地图SHA一致。
7. Road Graph Diagnostics / Snap Candidate Experiments查看分量、候选、距离与错误；POI Search Diagnostics检查持久化索引；Location Diagnostics查看权限与GPS_PROVIDER。
8. Experiment History选择历史；Export Reports分别导出JSON/CSV，经系统文件选择器保存，不自动上传。

普通实验报告省略精确坐标。私有输入和失败案例含精确位置；选择“Export selected failed case”时有单独明确隐私确认。不要把诊断日志公开发到不可信渠道。取消、页面销毁保留已完成实验，不声称72项全部执行。

当前局限：过滤参数为固定对照矩阵，不提供任意数值；历史重跑需重新确认输入。屏幕旋转会取消当前实验，已落盘的完成行仍保留。实验队列目前逐案选择，未实现无人值守多案例批队列。
