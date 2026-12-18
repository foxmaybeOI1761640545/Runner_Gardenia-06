# v0.1.0-p0.9.2 candidate / Code 6786

新增规划页面两个当前位置入口与前台单次定位、精度/缓存/失败提示和起点恢复；新建页面优先近期位置与街道视野。新增持久化离线地点索引、Named Way/道路名/Unicode归一化与稳定排序。新增有上限多候选吸附和可选OSM-ID sidecar。诊断包提供独立进程Offline Routing Lab、72组实验、失败本地捕获、图/POI/定位诊断、JSON/CSV导出。

候选版com.fox.runner；诊断版com.fox.runner.diagnostic，数据隔离，需单独导入同SHA地图。正式候选不暴露实验参数。原运动记录、BLE、schema43、GPX和跟随实现保留。

固定证书签名、P0.9.1原位升级、真实GNSS与全部户外可靠性尚未批准/验收。当前不是公开Release，不创建Tag，不更改历史APK及证据。

最终自动化Run49471542804成功；403 JVM/630已执行原生/278 Python/2进程专项全通过，1既有跳过不计通过。轻量双下载包Run49482474297保持同一受测APK字节；Release Candidate仍unsigned。详见30-final-delivery.md。
