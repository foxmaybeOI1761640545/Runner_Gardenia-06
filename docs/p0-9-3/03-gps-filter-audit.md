# 从 GNSS 到历史和导出

源码位于 src/main/java/de/dennisguse/opentracks。取证时从基线树检索 20 m/s、72 km/h、max speed、accuracy、distance、stale、elapsed、reconnect、segment、stationary、jump 等关键字，并跟踪具体调用者。

| 组件 | 风险与处理 |
|---|---|
| sensors/driver/GpsInternal | Android GPS_PROVIDER，P0 内部采样目标 1 Hz。设备、系统电源策略仍影响实际频率。提供者停用与未授权分开记录。 |
| services/TrackRecordingService、GpsReadiness | 定位准备阶段先检查权限和坐标、精度、速度、时效。3 个合格点横跨至少 1 秒，最大年龄 5 秒，60 秒超时。空间上限改用启动时活动策略。准备期不创建运动。 |
| sensors/GpsHandler、GpsStatusManager | 原回调先计数，再校验采集窗口及用户精度阈值。地图预览和记录有独立过滤器。单调时钟和速度精度进入运动判断。状态管理器的传统丢失阈值为 30 秒加采样间隔，界面另做 5 秒新鲜度检查，诊断按原始回调计时。 |
| GpsMotionFilter | 旧 20 m/s 同时限制速度与位移。新策略保留准确度余量、迟滞、跳点和加速度保护。缺原始速度可用位移参与判断，不把推算值写回原始速度字段。 |
| services/handlers/TrackPointCreator、TrackRecordingManager | 自动断段请求等到含坐标的点，由 BLE 独立通知触发的点不能消耗标志。P0 保存距离门槛为零。保留既有最大记录距离保护，恢复点与手动暂停分开处理。 |
| data/statistics/TrackStatisticsUpdater | P0 实时自动断段不跨段累计直线距离。保留独立传感器距离和历史导入算法。旧导入器也使用 AUTOMATIC 标记，不能一概改动。 |
| DashboardState、DashboardRenderer | 只对新鲜有效定位显示当前运动指标。区分无回调、精度、过期、速度、跳点和存储异常。地图使用已接受的实际定位。 |
| HistoryVisualization、HistoryTrackData、HistorySpeedChartModel | 由记录本身的类型确定合理速度范围。历史图分别保留断线和推算标志。路线抽稀沿用分段，图表不再套用全局跑步上限。 |
| P0GpxExporter、P0GpxFiles | 从 SQLite 读取，保持活动、实测速度、定位精度和心率扩展，时间倒退、暂停和长间断分段。保存、分享之前验证暂存数据。 |
| RouteFollowController、地图预览 | 继续用独立的实际位置进行路线跟随和预览。未将路线插值或规划道路长度作为定位或里程输入。 |

## 阈值复测

[旧版](evidence/legacy-speed.csv)及[驾驶策略](evidence/driving-speed.csv)列为 km/h、接受数、输入数。每档 60 个 1 Hz 采样，精度 4 m。旧版 72.0 为 60/60，72.1 至 200 每档为 0/60。驾驶策略 22 档共 1320/1320。另见[合成拒绝原因](evidence/rejections.csv)，十轮固定扰动序列，90 次拒绝、30 次正常接受、10 次恢复。未用合成统计代表用户设备。

```sh
d=$(mktemp -d)
g=src/main/java/de/dennisguse/opentracks/p0/gps
git show a7bc4187100eee35a39ed2fe792545ec3259871c:$g/GpsMotionFilter.java > "$d/GpsMotionFilter.java"
javac -d "$d/old" "$d/GpsMotionFilter.java" tools/p093/Boundary.java
java -cp "$d/old" Boundary
sed 's/new GpsMotionFilter()/new GpsMotionFilter(de.dennisguse.opentracks.p0.gps.GpsActivityProfile.CAR)/' tools/p093/Boundary.java > "$d/Boundary.java"
javac -d "$d/new" "$g"/GpsActivityProfile.java "$g"/GpsEvent.java "$g"/GpsReadiness.java "$g"/GpsMotionFilter.java "$d/Boundary.java" tools/p093/Rejections.java
java -cp "$d/new" Boundary
java -cp "$d/new" Rejections
```
