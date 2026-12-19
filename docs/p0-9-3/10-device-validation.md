# 真机与覆盖升级验收

工作环境没有 USB 设备、adb 或真实定位源。GitHub Actions API 35 模拟器使用测试输入。没有操作用户设备、卸载、清数据，或以不同包名的全新安装冒充升级。

| 项目 | 状态 | 取证要求 |
|---|---|---|
| 真机 GNSS 首次定位 | NEEDS_DEVICE_VALIDATION | 冷启动、TTFF、可见和参与卫星、定位精度 |
| 高速公路正常行驶 | NEEDS_DEVICE_VALIDATION | 依法行驶，原始回调和拒绝原因、段边界 |
| 国道和城市道路 | NEEDS_DEVICE_VALIDATION | 启停、红灯、停车漂移、匝道 |
| 隧道失联和恢复 | NEEDS_DEVICE_VALIDATION | 重捕另起一段，缺口不计直距 |
| 长时间锁屏 | NEEDS_DEVICE_VALIDATION | 前台通知、采样间隔和耗电 |
| 后台连续采集 | NEEDS_DEVICE_VALIDATION | 切换应用、系统省电和重建 |
| 驾驶时速 | NEEDS_DEVICE_VALIDATION | 同步参考仪器及速度精度 |
| 实际累计里程 | NEEDS_DEVICE_VALIDATION | 同路段参考里程，分开报告失联时间 |
| 运动结束立即导出 | NEEDS_DEVICE_VALIDATION | 暂停、恢复、结束，随即分享和保存，重启后复查 |
| 实际三条 ZIP | NEEDS_DEVICE_VALIDATION | 逐文件解析和 CRC，对照选中 ID 和心率 |
| 实际离线路线 | NEEDS_DEVICE_VALIDATION | 原失败选点、同地图 SHA、原始错误和规划结果 |
| 历史版本覆盖升级 | NEEDS_DEVICE_VALIDATION | 必须核对签名、包名、数据和恢复状态 |

另需真机验证 BLE 心率设备和不同文档提供方。道路期间仅乘客操作，驾驶员在安全停车后查看结果。高速边界只用离线模拟，禁止为测试超速。

## 已授权范围内的升级准备

主路径为 P0.9.1 6785 → P0.9.3 6787。正式候选包未签名，不能执行正式原位升级。另行批准固定身份签名后，核验两端均为 com.fox.runner 且证书 SHA-256 与 build-manifest 一致，在保留旧数据的设备上执行 `adb install -r <已批准且已核验的APK>`。只允许同签名 P0.9.2 追加验证，旧候选清单为 unsigned。Diagnostic 只比较 com.fox.runner.diagnostic 内部签名，具体证书对照见交付清单。

安装前后逐 ID 对照记录、GPS 点和分段、原始心率、旧 GPX 字节、已导入和选中离线地图、路线库与当前选择、POI 索引命中及排序、四套主题和明暗、速率偏好。分别保留暂停态与已完成记录，验证恢复、继续和已完成导出。任何证书不匹配立即中止该路径，不卸载、不清空。

## 本次核对的诊断证书

* P0.9.2 Diagnostic 证书 SHA-256 为 `60398e50807af28f6bb5040727a367618db6810ae10c4ddf6c5931ecbfd5c6fc`。
* P0.9.3 Diagnostic 证书 SHA-256 为 `3393da51ddf7639516ca67f701fc8d734cd0b874904fc833238754572af0d532`。

两包的应用 ID 相同但证书不同。该对组合不满足覆盖条件，未尝试安装。请保留旧安装与数据。诊断包测试使用独立测试环境。
