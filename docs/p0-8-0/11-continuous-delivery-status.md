# P0.7.1 → P0.8.0 连续任务交付状态（2026-12-03）

## 已交付的 P0.7.1

[独立 Pre-release](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/tag/test-p0-v0.1.0-p0.7.1)；[固定签名 APK](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-p0-v0.1.0-p0.7.1/RunnerGardenia-P0-Release.apk)；[完整独立交付报告](../p0-7-1/08-final-delivery.md)。版本 `v0.1.0-p0.7.1 /6781`，Application ID `com.fox.runner`，独立维护分支 `fix/p0-7-1-navigation-backstack`，Draft PR #6 保留未合并。

实际产品/APK构建源码和 Tag 解引用 Commit：`857c744321825a2656d77f45d57c6e43b4334962`。最终交付文档 HEAD：`f2d57b7440dca0350813313ad9e7ef4a12e55fa6`，不能冒充 APK 源码。Tag `test-p0-v0.1.0-p0.7.1`。APK 3238755 字节、SHA-256 `1c68922da5052c8b9dc224194e719116ccfafd616905f00d6909b837ebd82759`；固定签名证书 SHA-256 `E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22`。

导航根因、最小代码修复、T01–T18、内部返回/系统返回、Activity 重建/后台恢复、原业务服务回归、实际旧版 install-r 数据保留、不可变 Artifact、非 Latest 发布及匿名下载的原始收据均在独立报告中。实际源码 CI：Python160/JVM167；原生489 Tests、488 Executed/Passed、0 Failures/Errors、1历史Skip；导航18项、合成GPS/BLE业务47项，以及首页2项/权限3项专项收据独立列出，不重复累加冒充总数。实际审查517张源码原生图与3张补充图；99张固定签名运行截图另独立审查。

覆盖升级由正式 P070 APK安装-r至P071，无卸载/清数据，schema43、旧GPS点/原始心率、主题/GPS偏好、设备配置和105834033字节地图摘要保留。合成运动39个GPS点/2段，正式记录不因一级页面切换而中断。真实 GNSS/BLE硬件、OEM返回手势/后台行为仍为 NEEDS_DEVICE_VALIDATION，没有以模拟器代替真机。

## P0.8.0 已推进到阶段 E，当前受阻

独立分支 `feature/p0-8-0-gpx-route-follow` 从上述 P071 最终交付 HEAD 创建；[Draft PR #7](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/pull/7)。预留 `v0.1.0-p0.8.0 /6782`，未发布。A解析、B独立RouteRepository、C SAF多路线预览导入、D路线库/详情/别名/删除均完成对应源码绑定测试、实际截图审查（适用阶段）和独立报告推送。D已验收产品源码 `dae9de23dfbeaf4e324c4222b70182668830eb2c`；D交付 HEAD `71791e6165b76ffcf532b34d43404d3c2e4555c9`。

E新增静态离线地图和前台 GPS 跟随/进度/偏离候选源码 `274b3b4cedf9955a7c8e5c1892f406fa2e6a53b9`。本地纯 Java141/Python188通过，但首次 Actions 47131625836 在编译前因旧真实地图 Artifact 已不可用而失败。当前没有阶段 E Android通过证据/实际新截图审查，没有阶段 F或P08签名、覆盖升级、Tag、APK、Release。必须取回相同SHA-256原始地图后继续，见[具体阻断报告](10-phase-E-blocked.md)。这份状态报告不是P08完成报告。

## 保留与后续边界

P071成功交付和全部13个既有Release/121资产均保留；没有修改 main、移动Tag、强推、改写历史、合并PR5或把两个版本合成一个APK。没有BRouter、.rd5、道路寻路、重新规划、语音/转向或后台导航；这些仍是后续独立工作。完成本轮仍需解除地图夹具阻断，执行 E 实际验收与F全量回归、三种尺寸/主题/字体的像素审查、真实持久化数据隔离、固定签名P071→P08覆盖升级及不可变APK独立Pre-release公开下载验证。
