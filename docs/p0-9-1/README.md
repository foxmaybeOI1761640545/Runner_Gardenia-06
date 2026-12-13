# P0.9.1 已交付：路线库可见新建入口及中文规划

[安装APK](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.9.1/RunnerGardenia-P0-Release.apk) · [独立Pre-release](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/tag/test-p0-v0.1.0-p0.9.1) · [完整报告](30-final-delivery.md)

com.fox.runner / v0.1.0-p0.9.1 / 6785，3437533 bytes。APK SHA-256：65c018a8ff4a5aa44283b50292f4d2c5e455b454945bee2d8062b897b3d59a0a。固定证书与P090相同；实际P0906784→6785 adb install -r、受控数据保留、新旧路线操作及两个环境匿名公开下载均通过。

打开路线库即可直接看到「新建路线」和独立「导入 GPX 路线」。空/有路线均可用；创建后可地图/离线POI/坐标选点、途经点管理、真实道路规划、保存返回、重开详情及使用原跟随。规划菜单/状态/错误/保存和P09详情中英资源化，原生中文大字号/横屏适配。

精确源982b2afc37b01d98be4808d42e6841f33bbc5bae；PR10正常合并bb26095ebf081af8dab3c6ef9994e1d2c6b4048b。完整Run49152138329：JVM382/382、API35共618/617执行通过/1原历史Skip、专项18另列、Python278/278；Lint0Error/Fatal，1220Warning/191Hint保留。签名/升级Run49158848771，公开/独立下载Run49161992739；68张Debug及35张实际Release原图均实际审查。

- [入口及GPX保护](route-library-entry.md)
- [本地化与数据边界](localization.md)
- [代码审查](code-review.md)
- [真机清单](40-device-test-checklist.md)

P090/P081历史Tag/Release/资产不变，P081仍Latest Stable，PR7仍Open Draft。审核为用户明确委托Agent技术审查，independentHumanReview=false。遗留P08代际CI字节锁失败原样记录、不计通过；独立P091门禁已通过。真实GNSS/BLE/OEM/户外及长期稳定性仍NEEDS_DEVICE_VALIDATION。
