# 阶段 F：原始证据独立复核与源码视觉验收

2026-12-11。**F自动化和源码视觉门禁通过；签名、升级、签名视觉及产品发布待实际执行。** 本报告不把无签名检查APK冒充最终产品。

## 不可变身份和原始证据

产品源码 `44f6b9d52cc21166731b7ad9822321556ac248cd`，src/main树 `6440869fc6790135b6218a92e323c2bbb3798ae5`。重新读取远端HEAD仍为该源码。原分支feature/p0-8-0-gpx-route-follow及PR #7 Open/Draft保留，base为fix/p0-7-1-navigation-backstack。无reset/rebase/强推/覆盖后来提交。审批及文档提交不改变产品、构建或测试代码。

[F运行48749734701](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48749734701)，p08-stage.yml的stage-validation实际成功。原Artifact `16510853272 / P08-phase-F-48749734701-1`，255552510 bytes，SHA-256 `d88a878227a13c9f042e1a0148bb378c201657ac0d856c86e4a13901086c029d`。

原始ZIP下载后独立核验大小/SHA、CRC及2530个目录项，无危险路径、缺失PNG、APK、地图或JKS。release-plan与gate.plan相同：phase F、stage4、fullRegression=true、源码44f6b9d、v0.1.0-p0.8.0 /6782、signed=false、publishing=false。读取原始XML及完整Gradle日志，将该源码既有p08_stage.py gate重新执行于下载证据上成功。**只复核证据，没有重跑590项Android，也不计成新测试。**

原ZIP依序保存为30MiB分片raw-artifact.zip.part01～09；[artifact-parts.json](evidence/phase-F/artifact-parts.json)记录每片摘要，独立拼接摘要再次匹配。每个普通Git文件小于100MiB，原地图不入Git。原始XML、完整日志、收据、633张原PNG及联系表另保存，原文件不为格式检查改写。

## 实际执行统计

| 套件 | Tests | Executed | Passed | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|---:|---:|
| 完整API35 | 590 | 589 | 589 | 0 | 0 | 1 |
| Gradle JVM | 308 | 308 | 308 | 0 | 0 | 0 |
| Python辅助 | 221 | 221 | 221 | 0 | 0 | 0 |

唯一历史Skip：de.dennisguse.opentracks.services.TrackRecordingServiceStateMachineTest.recording_stopGPS_noop，没有执行，不计通过。F中旧“Actual API35 routes…”步骤由phase!=F条件跳过；后续“F complete API35 regression…”实际执行完整590项，不能将条件步骤误报为新增测试Skip。

E的117项是完整原生回归的派生子集，不累计。导航T01～T18、GPS/BLE47项、首页2项、权限3项另有专项重跑原始收据，与完整集重叠，不计算成不同功能总数。GPX1.1、SAF/路线库、真实地图/跟随、生命周期、离线分享及持久化原门禁逐项复核通过。

8种新增冷启动恢复的实际PID：损坏2140→2362、schema2441→2492、已删除路线2551→2601、更换选择2660→2712、暂停2771→2821、结束2882→2933、未选择2991→3044、备份3102→3152。生产者实际强制终止，新进程验证恢复规则，中间不清数据/重装。原8种事务中断和FOLLOWING恢复另保留探针；故意中断的生产者不算通过JUnit。

原地图再次独立核验105834033 bytes / SHA-256 `5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e`。来源、四片、原manifest/署名见14、15号报告。[长期测试资源](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/tag/test-data-mapsforge-5412067262da)固定URL/长度/摘要由既有脚本及Actions实际校验，不是短期Artifact，不入产品APK。

## 633张真实原生PNG审查

唯一清单来自原gate.delivery.screenshots。633文件逐路径/摘要验证，627种不同像素。78张分类联系表全部实际打开，由Codex查看PNG像素；另打开6张原图。6个重复内容共用像素检查，但每个文件路径独立登记。不是只统计文件、自动颜色检测或声称真人/硬件通过。

[逐项审查](evidence/phase-F/review/index.json)包括633行file/sha256/reviewed/contactSheet、78组发现、6张原图复查和非阻断观察；[审批清单](../../../.github/p08/visual-approval.json)与原633行集合完全一致。联系表头review pending是生成辅助图时的状态，最终结果以带时间index为准；原PNG未修改。

| 分组 | 像素审查结果 |
|---|---|
| 旧心率/运动页 | 连接、重连、无样本、图表、历史和记录控件/状态正常，模拟输入不写成射频通过 |
| 旧主题矩阵 | 三尺寸、八配色、空闲/准备/运动/暂停/结束的结构与操作保持；UI FIXTURE不当作底图证明 |
| 历史/指标/设置 | 批量操作、删除确认、分享和大字体可读；Quiet长时长疑似贴边的两张原图另查，数字完整有右边距 |
| 合成地图 | 导入/错误保留/缩放拖动/分段实时与历史轨迹/八配色正常，保留合成身份 |
| 真实原地图 | 多城市z7/z12/z16、新进程/重建、实际道路/汉字/缩放/署名正常；不虚构稀疏或地图外细节 |
| 导航/权限 | 原T01～T18、返回恢复、横屏、对话框、GPS/BLE记录、拒绝权限无启动窗口或遮挡回归 |
| P08导入/库/详情 | 合法/非法路线、选择数、Segment/source/name和操作入口清楚，八配色可读 |
| 静态地图 | 原图、多Segment断段/起终点/途经点、拖动/主动居中、过期Fix清除、缺图/不可读/部分覆盖/地图外/日期线/投影限制如实显示 |
| 跟随 | Following/Paused/Waiting GPS/Resumed/Ended、偏离、环线/交叉歧义、三点重确认，保留可靠进度，不伪造新Fix |
| 运动与跟随 | 正式Pause/Finish、142bpm和Following同时可见；结束运动保留路线，像素与收据一致 |

非阻断观察 **F-V01**：p06-offline-map/p06-current-position.png，SHA `d63d5ada8c3a9fdcc302d702ec7e5704245572ee29f5b8a310583b5b273d4e09`。实际原图是灰色地图视口，工具栏、控件、比例尺、署名完整，不是启动白窗。旧测试先点My position，再替换GPS驱动、注入随后不同坐标；图片未记录视口中心或Fix坐标，**不将其作为居中成功/可见位置/真实底图证明，也不臆称图上有道路或标记**。源码一次点击居中后不为随后坐标变化强抢视口，本图不能单独证明灰底原因。当前必需居中/过期/地图外行为由专门P08真实地图用例的视口/坐标断言及before-recenter/recenter/position/expired/position-outside原图证明，本次均已审查；签名APK仍需独立验证。没有修改或削弱旧测试。

未发现阻断产品交付的实际布局、错误状态或地图几何缺陷，不修改已经测试的src/main。**只接受源码视觉门禁，不接受尚不存在的124张签名图。**

## 后续门禁

仅visual-approval.json与docs以[p08-sign-reviewed-source]提交原分支；由原android-release环境固定Secrets签名。等待真实签名APK身份/证书/优化/alignment、P071实际APK install-r及升级前后数据收据通过，再逐项审查124张签名图。publication-approval通过后只由既有工作流发布，等待independent-public-verification实际成功，不手工Tag/上传/发布、不绕开环境审批。

固定证书SHA-256 `E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22`。真实GNSS、BLE射频、OEM后台/返回手势和真实微信接收仍NEEDS_DEVICE_VALIDATION。P0.9寻路/重规划/语音/POI不在范围。
