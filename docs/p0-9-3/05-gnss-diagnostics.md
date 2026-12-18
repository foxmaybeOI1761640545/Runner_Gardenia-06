# GNSS Diagnostics

诊断包首页底部打开 GNSS Diagnostics。在设备支持且有定位权限时，GpsInternal 注册 Android GnssStatus.Callback，停止驱动时解除注册。不要求 Google 定位服务或在线连接。发布候选包不提供实验入口。

| 观察项 | 含义 |
|---|---|
| visible / used | 可见卫星总数和 usedInFix 数。GPS、BeiDou、Galileo、GLONASS 分别统计可见数，另列平均 C/N0 与首次定位耗时。未获得时显示 unavailable、负值或缺失值。 |
| callbacks / raw | 当前驱动收到的回调，先于策略判定。首次与末次回调的单调时间用于估算平均更新频率。 |
| accepted / rejected | 通过检查的定位及逐原因拒绝计数。准备期间等待连续样本、已经失效的传感器生命周期和前台预览会影响各项，不能把原始回调数当作数据库行数。 |
| DB GPS / errors | TrackRecordingManager 记录的含位置写入数及 SQLite 异常次数，独立于 BLE 原始采样。 |
| map | 最近一次给首页地图显示的有效定位的设备开机后时间。不是地图渲染帧率，也不是当前道路吸附结果。 |
| GPX | 最近一次批处理的暂存校验结果、文件数、点数、分段、心率扩展数，或准备、分享、保存、取消状态。 |
| service / foreground / Session | 服务生命周期、前台定位请求和活动 ID 或会话恢复状态。进程重建后诊断计数不作为恢复证据。 |

GPS_PROVIDER_DISABLED 与 GPS_PERMISSION_DENIED 指向提供者或授权。GPS_ACQUIRING、GPS_RAW_FIX_RECEIVED、GPS_FIX_ACCEPTED 描述正常采集过程。GPS_LOW_ACCURACY、GPS_SPEED_REJECTED、GPS_JUMP_REJECTED、GPS_STALE_FIX 以及坐标、时间、加速度、方向明细定位拒绝环节。原始回调间隔超过 5 秒报 GPS_NO_CALLBACK，已有回调后超过 15 秒报 GPS_SIGNAL_LOST。GPS_RECOVERING 和 GPS_RECOVERED 区分重新收到回调与接受恢复点。GPS_STORAGE_FAILURE 独立报告写入失败。

诊断包括速度、速度精度、水平精度、策略和设备开机后相对时间。只维护内存统计，主动选择系统文档位置才会保存 GNSS.txt。没有后台上传或精确坐标日志开关。用户主动导出的运动 GPX 本身含敏感运动、位置和设备信息，请自行选择接收者。
