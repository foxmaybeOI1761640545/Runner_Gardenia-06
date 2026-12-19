# 运动完成与保护

录制路径为 IDLE → ACQUIRING_GPS → RECORDING ⇄ PAUSED → FINISHING → FINISHED。记录中也能直接结束。最后一次写入和持久化清理成功后才允许用户看到完成。

1. 旧版 P0RecordingViewModel.finish 先令自身完成，服务先发默认状态，再调用管理器写入。SessionStore 还由多处界面回调维护。仅看到完成页并不能证明两个存储标志都已清除。
2. 新版以预期记录 ID 调用 closeWorkout，拒绝过期命令，绑定时核对当前服务状态。界面订阅不再写日志。暂停保留会话，已暂停结束时需确认无待恢复活动 ID。单凭服务消失不会解锁。
3. TrackRecordingManager 在活动 ID 仍有效时提交缓存点、段末和统计。最终提交异常会抛回服务。已入库的点即使统计更新失败也记住，重试不重复计算。TrackIdStorage 与 SessionStore 都检查同步提交结果。活动 ID 与会话分别持久化，发生进程中断时优先保护未确认的记录。
4. SessionStore 只对已确认完成的同一 ID 识别过期会话。新的同 ID 会话会撤除旧完成凭据。WorkoutRepository 仍检查活动 ID 和会话，删除与导出继续受保护。旧版本若仅遗留暂停标志且没有完成凭据，需要用户核实并明确结束，不能自动宣告完成。

## 可重复的故障对照

从仓库根运行 `python3 docs/p0-9-3/evidence/reproduce-finish.py`，也可将目标源码提交作为参数。脚本从 Git 提取两版 finish、服务结束方法、RecordingSession、SessionStore、TrackIdStorage。用内存偏好、同步调度和抛异常的最终写入器模拟一个已记录的 ID。查看[实际输出](evidence/finish-fault.txt)。

旧版故障后 UI 为 FINISHED，活动 ID 和 journal 都还在，重试仍锁定。新版故障后保持 RECORDING 并保护数据，重试成功后 active=false、journal=IDLE、exportProtected=false。此项为 JVM 故障注入。真实 Android 服务、SQLite、旋转和跨进程重启另由 API 35 测试覆盖。未假定手机实际遭遇同一异常。
