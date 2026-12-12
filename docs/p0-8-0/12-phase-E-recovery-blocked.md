# P0.8.0 阶段 E 恢复核查与资源传输阻断（2026-12-11）

阶段 E 仍未通过，阶段 F 未进入；本轮没有 Android 编译/测试通过收据、签名 APK、覆盖升级、P08 Tag 或 Release。用户已上传真实地图，但当前附件传输工具拒绝将该大文件传入执行工作区。不能据 manifest 中的声明替代实际地图大小及 SHA-256 校验。历史 [10-phase-E-blocked.md](10-phase-E-blocked.md) 保持原样。

## 已实际核查的源码身份

- 仓库 `foxmaybeOI1761640545/Runner_Gardenia-06`，开发分支仍为 `feature/p0-8-0-gpx-route-follow`；开始核查时远程 HEAD 为 `9bbd0d0773444a7cf526a3a42f980c4283647fdb`，未被其他任务更改。已 fetch 最新远程数据并切换至该分支，没有 reset/rebase/强推或在 main 开发。
- [PR #7](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/pull/7) 仍为 Open/Draft，base 为 `fix/p0-7-1-navigation-backstack` / `f2d57b7440dca0350813313ad9e7ef4a12e55fa6`。407 个变更文件，15 commits ahead、0 behind；Review、issue comments、inline comments 查询均为空。完整变更通过 PR API 获取，产品差异另用本地 Git 读取；本轮未合并或修改 PR 状态。
- P071 实际产品源码及 Tag 解引用仍是 `857c744321825a2656d77f45d57c6e43b4334962`；交付 HEAD 仍为 `f2d57b7440dca0350813313ad9e7ef4a12e55fa6`，前者是后者祖先，两者差异限于文档/证据和审批记录。不能把交付 HEAD 当成 APK 源码。
- E 候选产品源码仍为 `274b3b4cedf9955a7c8e5c1892f406fa2e6a53b9`；其后的原分支提交均为报告/证据。A–D 没有重新开发，P071 没有重建或替换。
- `version.properties` 保持 `v0.1.0-p0.8.0 / 6782`。重新读取全部 17 个远程分支、13 个 Tag 及 Release 清单；只有 P08 分支自己的 `reserved-p08-test` 占用 6782，没有其他同号或更高分配，也没有 P08 Tag/Release。现有最高已交付为 P071 / 6781。正式签名前仍需再次核查。
- 42 个保护 ref 未变；13 个历史 Release、121 个资产的身份、类型、目标和每个资产 ID/名称/大小/摘要/链接与 P08 原基线逐项一致。此处是 API 元数据审计，没有冒充本轮重新下载所有历史二进制资产。
- 原 P071 的 192 个测试文件及已验收 D 的 204 个测试文件逐字节保留；未运行这些测试。schema 常量仍为 43，包名仍为 `com.fox.runner`。本轮没有改动生产代码、旧测试或工作流。

原始审计数据：[repository-audit.json](evidence/recovery-2026-12-11/repository-audit.json)、[remote-refs.txt](evidence/recovery-2026-12-11/remote-refs.txt)、[remote-releases.json](evidence/recovery-2026-12-11/remote-releases.json)。

## 附件恢复的实际结果

| 附件 | 实际读取结果 | 实际 SHA-256 |
|---|---|---|
| build-manifest.json | 10591 bytes，原样保存 | `dafa03db3925611d2dad1c615ad80d7fd0097aab9859ef6e2090de11ffa39426` |
| ATTRIBUTION.txt | 150 bytes，原样保存 | `8d517c41e1208ba2796074806a2099b663626b07ff08ec2082d011f8ed117e8e` |
| RunnerGardenia_GD_PRD_Zhangzhou_Dongshan.map | 工具拒绝传输，未取得本地文件 | **未计算，未验证** |

地图附件指针为 `sediment://file_00000000e7a48209b6b4b83c8224da5f`。调用 `download_file` 实际返回：`file exceeds the executor transfer limit of 32 MiB`。预期文件 105834033 bytes 超过该工具上限。已检查 `/workspace`（含 attachments/library-files/shared/scratch）、`/tmp` 及可用挂载路径，没有找到已落盘的该原始 `.map`。这不是摘要不匹配，也不表示用户未上传；是执行器无法读取已上传文件的传输限制。

manifest 声明的文件名、105834033 bytes、SHA-256 `5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e` 与用户要求一致，Reader/Writer 声明均为 0.25.0。署名含 OSM contributors、copyright URL 和 ODbL。原始构建 [43470716313](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/43470716313) 的 API 显示成功，源码 `7b4a5e002c69ad7400d96aad7b6f325310249313`、分支 `tools/offline-map-custom-area-build`；该源码 `tools/offline-map/build_map.py` 的输出格式、来源 URL、750m buffer、版本和署名与附件一致。未重新构建地图，也未声称能仅凭这些文本证明当前地图完整来源链。

两份附件副本及原始摘要见 [attachment-receipt.json](evidence/recovery-2026-12-11/attachment-receipt.json)。`actualBytes` 和 `actualSha256` 明确为 null，完整来源验证为 false。原 ZIP 摘要不能用于本次单独 `.map` 的比对。

## 可持续获取方式核查

现有 E 工作流 `.github/workflows/p08-stage.yml` 仍使用失效 Artifact `14061852955` / Run `43470716313`。本轮重新获取历史失败 Job 原日志和步骤，仍证实失败发生在 SDK、Android 编译和测试之前，`Found 0 artifact(s)`；不能重跑同一下载步骤后期待资源恢复。

已分页读取当前全部 565 个 Artifact（6 页），完整清单存于 [artifact-inventory.json](evidence/recovery-2026-12-11/artifact-inventory.json)。没有新的原地图持久来源；普通 Artifact 无论当前是否过期，都不作为永久存储。13 个 Release 的 121 资产中没有原地图，real-map-screenshots.zip 只是截图。当前分支及已 fetch 历史没有 `.gitattributes` 的 LFS 夹具配置；本机装有 git-lfs 不等于仓库已启用 LFS，也不能证明容量和 Actions 下载可用，因此没有启用或上传 LFS。

建议在取得并核验原文件后建立**新的独立测试数据 Release**，与 P08 产品发布分开，非 Latest，三项资产为原 `.map`、原 manifest、原 attribution，另提供固定大小及 SHA-256 清单。该方案尚未部署，未创建任何数据 Tag/Release/资产，也未修改历史 Release。

- 存储约 106 MB；不进入普通 Git 对象，避免超过 GitHub 普通单文件 100 MiB 上限。
- 公开仓库资产可匿名读取；公开范围是区域 OSM 地图及其来源元数据，发布时保留 ODbL 署名。
- 写入需要仓库 `contents:write`，消费任务只需下载权限，不增加签名 Secrets 或 PAT。成本遵循 GitHub 当时存储/下载政策，本轮没有购买服务、启用付费配额或承诺未核实的免费容量。
- 数据保留到显式删除，无 Actions 的自动过期；每次下载均先比对固定大小、固定 SHA-256 和两份元数据，再复制到 test APK assets；测试后再核对原文件摘要。存储服务本身不是防篡改保证，摘要门禁必须一直保留。
- Actions 激活前必须独立下载同一资产并校验，固定资产 ID/URL/摘要。旧产品 Release 及原失效 Artifact 均不修改；不能仅改 Artifact ID 或提高其保留天数宣称解决。

目前没有可供 Actions 重复获取的已验证 URL，所以资源恢复门禁未通过。取回后须先实测大小和 SHA-256，再继续任何测试。不能将不同文件、重制地图或截图 ZIP 替代本次原始附件。

用户随后说明无法提供下载地址或工作区路径，要求尝试其他办法。因此本轮又实际下载检查了备份 `14120153708`（285341530 bytes / 2371 ZIP 条目）和 `14781383497`（208149455 bytes / 2028 条目），并检查后者的 Debug APK、前者嵌套截图 ZIP，未发现原 `.map`。下载通过 GitHub connector 转存链接完成；Cloud gh 直接跟随 Azure 下载地址返回 Forbidden，随后 connector 路径确实成功取得完整 ZIP，不能把前一次错误写成所有下载均不可用。具体 ZIP 摘要、完整内容清单、嵌套检查见本证据目录中的 `backup-*.json`。Actions caches API 返回 total_count=0，没有可恢复的 Gradle/测试缓存。没有声称实际解包全部 565 个 Artifact；565 是分页清单核查数。

可行的附件传输替代是**同一原文件按 30 MiB 分成 4 个二进制片段**，上传每片及小型 map-transfer.json 后，在执行器重组，重新比对完整 105834033 bytes 和指定 SHA-256。这不重制地图、不改变其原字节，也不以分片摘要替代完整摘要。已提供 [map-transfer.py](tools/map-transfer.py)，需要 Python 3.11+，不需要 Android SDK：

```sh
python map-transfer.py split "RunnerGardenia_GD_PRD_Zhangzhou_Dongshan.map" --out map-parts
```

工具会先验证原文件的固定身份，再生成 4 个小于工具上限的 `.part01`–`.part04` 和 map-transfer.json；原文件只读，已有输出路径拒绝覆盖。用户可上传这 5 项，随后由 agent 在工作区执行 join 并核对完整原摘要。工具仅完成 AST 语法检查和代码阅读，未取得真实地图前没有运行分片/重组或用假文件模拟通过。二进制分片是传输手段，不能作为永久 Actions 存储；仍需前述独立持久来源门禁。

## E 候选代码初步审查和待修复差距

以下为源码阅读发现，不是 Android 实际运行结论，也不是 E 全项审查已完成。

1. 当前真实依赖 `build.gradle` 使用 Mapsforge map-android/themes 0.25.0。静态 RouteMapActivity 通过现有 OfflineMapRepository 打开选中地图，异步读取路线/地图，使用同一个 OfflineMapView。该页没有 service bind、GPS 请求、定位 owner 或正式运动命令。应用其他已有前台定位策略仍可能运行。
2. PlannedRouteLayer 逐 Segment 绘制，RouteMapGeometry 保留空段/单点/日期变更线展开，路线与真实运动覆盖层分开。起点/终点独立标记；实际道路、颜色、叠加层和断段效果尚须真实地图 Android 审查。
3. 四套首页布局没有被改成统一页面，使用共享 RouteMapView 叠加选中路线；手动拖动/定位按钮沿用既有组件。没有实际八配色新截图通过证据。
4. RouteMatcher 使用球面有限线段投影，不增加断段之间距离；有精度/时效/跳点拒绝、交叉/环路歧义与三点重新确认逻辑。现有 JVM 断言不能代替 Android 跟随和 GPS/BLE 生命周期验收。
5. RouteFollowController 的服务绑定确实为 flags=0，没有 AUTO_CREATE/startService 或 GPS owner；只读原有 GPS preview。AtomicFile 独立保存 route UUID/phase，不保存旧 GPS fix 或进度；新进程 FOLLOWING 转 PAUSED、要求明确继续。Activity/后台及并发时序仍待实测。
6. **静态路线页尚缺“当前位置重新居中”入口**：`p08_route_map.xml` 只有路线适配按钮，RouteMapActivity 传给地图的 Position 始终为 null。需要在不新增定位请求/owner、不启动服务的约束下复用既有数据并明确无新鲜定位/覆盖范围外状态；当前不能宣称满足用户 5.2 的该要求。
7. **本次真实地图专项和状态截图不足**：P08RouteMapUiTest 的地图加载函数打开 `p06/gardenia-synthetic.map`；新增 E focused class 列表没有执行旧真实地图测试。仅把原文件复制到 `p061/real.map` 不能证明新 RouteMapActivity/规划叠加在原地图上工作。现有 E 新增 24 张是 static-map 8 + follow-home 8 + follow-detail 8，不能替代真实地图、偏离/暂停/恢复/结束、缺图/覆盖范围外和典型正式运动状态审查。必须保留原 8 + 9 用例及全部旧断言，并补充真实资源场景和相应门禁；不能为保持旧计数而删测试。

本轮没有在资源仍不可读取时盲目修改产品或降低门禁；新增的工具仅用于传输恢复，不属于产品实现或 Android 验收。阶段 E 仍需实际代码修复、真实地图测试补齐、源码绑定 Android Debug/Release/Lint/JVM/API35、独立终止恢复及全部原生 PNG 实际查看。通过后自动进入 F，不需要再次取得用户阶段授权。

## 本轮执行统计与停止边界

依用户“任何测试前先验证真实文件”要求，本轮未运行 Python/JVM/Instrumentation，不触发已知会在地图下载失败的工作流。Git/API/文件清单与字节比对属于恢复审计，不算产品测试通过数。

| 范围 | Tests | Executed | Passed | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|---:|---:|
| Python 本轮 | 未启动 | 0 | 0 | — | — | — |
| 完整 JVM 本轮 | 未启动 | 0 | 0 | — | — | — |
| API35/E专项 本轮 | 未启动 | 0 | 0 | — | — | — |
| 独立进程终止/恢复 | 未启动 | 0 | 0 | — | — | — |

新原生截图生成 0、实际审查 0；Android Debug/Release/Lint 未执行；签名、APK身份、install -r 升级、匿名下载均未执行。没有虚构 JUnit XML 或成功 Actions URL。历史 Java141/Python188、历史 P071/A–D 成功记录保持其原有源码归属，不沿用为本轮通过。真实手机 GNSS/BLE 射频/OEM 后台行为仍为 NEEDS_DEVICE_VALIDATION。

本轮保存原元数据、远程审计、原失败 Job 的新 API 快照和日志；只提交文档/证据，不创建或移动 Tag、不签名、不发布、不合并 PR。阶段 F 发布门禁状态见 [13-phase-F-gate-status.md](13-phase-F-gate-status.md)。
