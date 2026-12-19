# 自动回归

受测源码 `a566a8e82eb4922bc59c4765149eeaa7a0c3e289`。GitHub Actions [Run 50350986824](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/50350986824)，JDK 21，Java 17，Android API 35 模拟器，固定 Asia/Singapore 测试时区。生产使用设备时区。

| 套件 | XML 条目 | 实际执行 | 通过 | 失败或错误 | 跳过 |
|---|---:|---:|---:|---:|---:|
| JVM | 421 | 421 | 421 | 0 | 0 |
| Python 辅助回归 | 278 | 278 | 278 | 0 | 0 |
| API 35 主分片 | 649 | 648 | 648 | 0 | 1 |
| API 35 独立进程 | 5 | 5 | 5 | 0 | 0 |
| 合计 | 1353 | 1352 | 1352 | 0 | 1 |

仅统计本次 [JUnit XML](evidence/junit) 中的唯一类名和方法名。每个 API 35 普通分片均有执行结果，独立进程组另计。仅继承 TrackRecordingServiceStateMachineTest.recording_stopGPS_noop 跳过。P0.9.2 的 JVM、Python 和主分片用例按名称差集为空，旧 POI 进程对照另核实 PID、版本、顺序和缓存收据。[指定的 30 项](evidence/required-tests.csv)均执行并通过，未重复加入总数。实测脚本、宿主地图实验和 GPX 回放不另计为 JUnit。

[统计 JSON](test-summary.json) · [原始 XML、Lint 与矩阵归档](evidence/raw-JUnit-and-lint.zip) · [独立进程 POI 收据](evidence/process-restart.json) · [完整 CI 资产索引](evidence/artifact-index.json)

| Lint | Fatal | Error | Warning | Hint |
|---|---:|---:|---:|---:|
| [lint-results-diagnosticDiagnosticBuild.xml](evidence/lint-results-diagnosticDiagnosticBuild.xml.zip) | 0 | 0 | 1275 | 191 |
| [lint-results-reproducibleDebug.xml](evidence/lint-results-reproducibleDebug.xml.zip) | 0 | 0 | 1273 | 191 |

两个变体的诊断会重叠，警告和提示未逐项清零。不要把 Lint 的通过理解为没有技术债。

## 复核失败及修正

* Run 50284855009 发现旧导入与旧录制统计、首页驾驶切换及列表删除回归。将自动断段计程规则限定在实时 P0 会话，防止两组单选在取消选中时递归清空。旧断言保留。
* Run 50286749013 发现霓虹主题就绪提示比较了不同类型，改为按已翻译文本比较。
* Run 50287141697 中，列表选择把 64 位 SQLite ID 缩为 32 位，执行删除的匹配行数为零。改为完整长整型并在后台操作前重查保护。诊断模拟器在创建会话的主线程步骤超时，后两个依赖用例随之失败。将 GNSS 监听注册与注销移到串行工作线程，取消过期订阅，保留原有测试和超时。日志不足以确定当时平台内部的阻塞调用。
* 仓库通用发布流水线的 RC 版本表达式不接受 P0 名称。此分支按 P0 惯例使用只读预留校验和专用全回归，未执行通用发布分配、签名或上传 Release 的步骤。
