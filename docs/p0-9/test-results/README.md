# 精确源码测试证据规则

本目录及最终 Release 测试资产只使用实际执行结果。原始 XML、运行日志与地图/截图收据通过 GitHub Actions Artifact 绑定源码 SHA、运行 ID、不可变 Artifact ID 和 SHA-256。网络无法直接取得 Actions 二进制的工作区可读取独立 evidence 分支的原始副本；签名前仍由新 Runner 重新下载并验证原始 Actions Artifact。

完整统计分别读取 `build/test-results/testReproducibleDebugUnitTest` 和 `build/outputs/androidTest-results`；不累加专项或历史结果。Python 从实际 unittest 执行及 helpers.json 交叉确认。Lint保留全部真实 Error、Warning、Information等严重级别。没有 XML、NO-SOURCE、测试中断、缺少类或截图都无法批准发布。

唯一允许的历史 Skip 为 `de.dennisguse.opentracks.services.TrackRecordingServiceStateMachineTest.recording_stopGPS_noop`。P0.8.1 历史343个JVM、600个API35（599通过及1个Skip）、250个Python是重新读取旧Release的基线，不是本次结果。

失败尝试保存在 `../evidence/failed-*`，包括精确源码、原始结果和修复原因；它们不是成功门禁。最终计数和原始证据下载地址由最终交付文档及 Release `test-summary.json`、`raw-test-evidence.zip` 给出。物理手机项目单独标记 NEEDS_DEVICE_VALIDATION。

地图选点/路线预览的16份同帧收据还必须满足整幅地图采样（仅排除边缘及内置缩放控件）空白底色占比不超过1%、连续两帧达到要求；地图View的#eeeeee空白底色与实际#f8f8f8陆地底图区分。原始PNG保持不变，最终仍需32图人工审查。部分底图即使有道路和标记，也不能进入签名门禁。
