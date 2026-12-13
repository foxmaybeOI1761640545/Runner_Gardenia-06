# 精确源码测试证据规则

本目录及最终 Release 测试资产只使用实际执行结果。原始 XML、运行日志与地图/截图收据通过 GitHub Actions Artifact 绑定源码 SHA、运行 ID、不可变 Artifact ID 和 SHA-256。网络无法直接取得 Actions 二进制的工作区可读取独立 evidence 分支的原始副本；签名前仍由新 Runner 重新下载并验证原始 Actions Artifact。

完整统计分别读取 `build/test-results/testReproducibleDebugUnitTest` 和 `build/outputs/androidTest-results`；不累加专项或历史结果。Python 从实际 unittest 执行及 helpers.json 交叉确认。Lint保留全部真实 Error、Warning、Information等严重级别。没有 XML、NO-SOURCE、测试中断、缺少类或截图都无法批准发布。

唯一允许的历史 Skip 为 `de.dennisguse.opentracks.services.TrackRecordingServiceStateMachineTest.recording_stopGPS_noop`。P0.8.1 历史343个JVM、600个API35（599通过及1个Skip）、250个Python是重新读取旧Release的基线，不是本次结果。

失败尝试保存在 `../evidence/failed-*`，包括精确源码、原始结果和修复原因；它们不是成功门禁。最终计数和原始证据下载地址由最终交付文档及 Release `test-summary.json`、`raw-test-evidence.zip` 给出。物理手机项目单独标记 NEEDS_DEVICE_VALIDATION。

地图选点/路线预览的16份同帧收据还必须满足整幅地图采样（仅排除边缘及内置缩放控件）空白底色占比不超过1%、连续两帧达到要求；地图View的#eeeeee空白底色与实际#f8f8f8陆地底图区分。原始PNG保持不变，最终仍需32图人工审查。部分底图即使有道路和标记，也不能进入签名门禁。

## 最终实际结果

精确源码`57bcab439ae46e302ab4b3dd2798b4b500055529`；完整[运行49052692010](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/49052692010)。

| 范围 | Tests | Executed | Passed | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|---:|---:|
| JVM | 382 | 382 | 382 | 0 | 0 | 0 |
| API35 | 611 | 610 | 610 | 0 | 0 | 1 |
| Python | 263 | 263 | 263 | 0 | 0 | 0 |

Lint：0Error、1150Warning、191Hint，未屏蔽规则。JVM/API35来自完整JUnit XML；Python来自实际unittest日志、helpers.json和发现用例数。50个新增JVM/API35用例对应原始XML的索引见[coverage.md](coverage.md)。

32张新UI已实际检查，8张原始路线预览另行重新打开；16张原始PNG独立重数与原生收据完全一致，空白底色最高约0.2603%，每份收据要求≤1%及连续两帧完整。签名运行49058082656实际P081覆盖升级和新旧功能通过，35张签名APK截图均已实际审查。失败/遗漏和旧P0.8专用版本门禁失败在最终报告单列，不计为通过。
