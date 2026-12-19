# Runner Gardenia · P0.9.3 预发布版

**安装请下载 [RunnerGardenia-P0-Release.apk](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.3/RunnerGardenia-P0-Release.apk)**，支持 Android 8.0 及以上。使用原有正式签名。安装在 P0.9.1 上时请直接更新，保留旧应用和数据。诊断版使用独立包名，两者的数据和导入地图各自保存。

P0.9.2 为内部测试版本，未进行公开发布。P0.9.3 完整继承 P0.9.2 产品功能，并修复内部实测发现的定位、记录及导出问题。

## 从 P0.9.1 更新了什么

- 首页可选步行、跑步、骑行和驾驶。驾驶默认显示时速，保留平均时速、累计距离、记录时间、定位精度、轨迹地图和可选 BLE 心率。可自动选择时速或配速，也可按活动指定偏好。
- 按活动过滤 GPS，驾驶模式支持连续保存超过 72 km/h 的有效定位。历史轨迹和图表保留高速数据。真实信号中断保留分段，不补画缺失轨迹。
- 改进暂停、恢复和结束时的状态同步。完成写入后可立即导出，记录中和暂停中的数据继续受保护。
- 单条 GPX 可保存和分享，多条可分享 GPX 或保存、分享 ZIP。增加进度、取消、重试和受保护记录提示。
- 离线步行规划可用当前位置作起点。优化地图初始定位，支持持久化地点索引、多候选道路吸附、途经点联合选择、受限范围重试和可选 OSM 道路拓扑。道路吸附仍限制为 150 米。
- 独立诊断版增加 GNSS 状态和本地诊断报告。此页 APK 为正式包名预发布版，不包含诊断实验入口。

## 使用前请留意

- **开车前请先选择驾驶**。误用跑步模式会过滤超过 72 km/h 的定位，可能导致断段和少计里程。本版尚不支持记录中切换活动。请由乘客操作或安全停车后再查看。
- 驾驶模式使用时速时，点击其他指标可能只交换次要位置，无法将其设为主显示。
- 离线规划受读取区域和资源预算限制，长距离可能返回 RESOURCE_LIMIT。途经点按指定顺序访问，可能出现折返或绕行。离线步行路线不适用于汽车导航，请核实实际通行条件。

## 构建与验证

- 正式应用 `com.fox.runner` · 版本 `v0.1.0-p0.9.3` · Version Code `6787`
- [产品源码与 Tag 目标](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/commit/a566a8e82eb4922bc59c4765149eeaa7a0c3e289) · [回归测试](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/50350986824) · [固定签名](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/50467555496) · [覆盖升级](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/50467713951)
- JUnit XML 共 1,353 项，执行通过 1,352 项，原有跳过 1 项。无失败或错误。两个受测变体的 Lint 仍有警告，无 Error 或 Fatal。
- API 35 模拟器已用公开 P0.9.1（6785）执行原位升级至 6787。受控测试中的历史记录、GPS、原始心率、GPX 文件、地图、路线选择及设置得到保留。四套主题的明暗模式均已打开历史详情，已完成记录可调起系统分享并导出 GPX。
- 真机 GNSS、BLE、长时间锁屏与后台、户外路线和不同厂商设备上的升级仍需验证（NEEDS_DEVICE_VALIDATION）。
- APK SHA-256 `b1f895dbd7070a3fbdda7bc88c7e016b25cb0aef1e2beffac796de74edb9a3bb`
- 证书 SHA-256 `E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22`
