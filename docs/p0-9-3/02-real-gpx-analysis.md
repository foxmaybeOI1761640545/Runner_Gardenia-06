# 真实 GPX 与合成输入

两份原文件只在本地以只读方式解析。公开材料不包含轨迹点、绝对时间、截图、录屏或可还原位置的路径。[汇总](evidence/replay.txt)按 Workout-1、Workout-3 顺序排列，gaps 每行表示秒、端点球面直距米、直线均速 km/h。

| 已保存文件 | 点 | 段 | 最高 km/h | 超过 72 的已存点 | 断段 | 断段总秒 | 端点直距合计 m |
|---|---:|---:|---:|---:|---:|---:|---:|
| Workout-1 | 4872 | 6 | 71.964 | 0 | 5 | 810.078 | 11915.5 |
| Workout-3 | 3927 | 9 | 71.928 | 0 | 8 | 633.000 | 13816.8 |

第一份中最明显的是 559.006 秒、11795.8 米、75.965 km/h 的一处，另外四处低速间断不能都归于限速。第二份八处均为高速，直线平均速度范围为 73.766 至 81.607 km/h。按 6371000 米球半径计算，直距不计入运动里程。

## 对保存点的回放

GPX 缺少设备的 elapsedRealtimeNanos、速度置信度和拒绝日志。Probe 在每个原段重置，按该段相对时间构造单调时间，以原始已存点的精度、速度、位置输入新驾驶策略。接受 4872/4872 与 3927/3927，段数仍为 6 与 9。此实验只能检验已有数据的兼容性，无法恢复旧程序丢弃的点，也不能量化驾驶中的实际误差。

在可信本地环境从项目根目录执行，两个路径变量由本地设置，切勿在 CI 提供原始文件。

```sh
classes=$(mktemp -d)
gps=src/main/java/de/dennisguse/opentracks/p0/gps
javac -d "$classes" "$gps"/GpsActivityProfile.java "$gps"/GpsReadiness.java "$gps"/GpsEvent.java "$gps"/GpsMotionFilter.java tools/p093/Probe.java
PROBE_CP="$classes" python3 -u tools/p093/replay.py "$WORKOUT_ONE" "$WORKOUT_THREE"
```

## 独立合成实验

P093DrivingTest.syntheticGapStatistics 只取 9 个高速间断的均速和取整秒数，生成彼此独立的匀速直线。其他输入包括 22 档恒速、长时间停车、反向反射、瞬移、缺速与隧道恢复。它们没有被追加到用户轨迹。API 35 的定位由测试夹具输入，真机 GNSS 和道路验证仍需单独进行。
