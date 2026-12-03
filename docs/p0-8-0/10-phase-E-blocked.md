# P0.8.0 阶段 E 阻断报告（2026-12-03）

结论：阶段 E **未通过验收**。候选代码已提交到独立开发分支与 Draft PR #7，但实际 Android 编译、Lint、完整 JVM/API35 和新增原生截图均未执行完成。没有进入阶段 F，没有 P0.8.0 签名 APK、Tag 或 Release。已完成的 P0.7.1 保持独立交付，未重建、替换或覆盖任何资产。

## 具体阻断与证据

候选产品源码：`274b3b4cedf9955a7c8e5c1892f406fa2e6a53b9`；分支 `feature/p0-8-0-gpx-route-follow`；[Draft PR #7](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/pull/7)。[Actions 47131625836](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/47131625836) 失败于下载原有真实地图测试夹具，发生在安装 SDK、编译和测试之前。日志显示 `Found 0 artifact(s)` / `None of the provided artifact IDs were found`。后续原始证据门禁按缺失报告判失败，没有将 skipped/NO-SOURCE 当成通过。

原地图构建运行 `43470716313`，Artifact `14061852955`。当前该运行的 Artifact 清单为空，单个 Artifact API 返回 HTTP404；原地图工作流保留期为14天。此前通过的 P0.7.1 和 P0.8.0 A–D 收据是当时实际执行结果，不能代替当前候选源码测试。

所需原始文件：`RunnerGardenia_GD_PRD_Zhangzhou_Dongshan.map`，**105834033 字节**，SHA-256 **`5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e`**；原完整 ZIP SHA-256 `a00ee8a2f30667b27a33a97a25aea81a22e19cd2d031765c16c54956666209f7`，配套 build-manifest.json / ATTRIBUTION.txt。检查了所有现有 Release 资产、剩余地图/大体积 Actions Artifact 清单、当前工作区及已有大型 ZIP 内容，未找到可恢复的同一原始地图。Release 中的 real-map-screenshots.zip 只有截图，不能替代地图文件。没有重新构建地图、替换摘要、删除真实地图测试或降低断言。

失败 Artifact `15737540364`，1322 字节，ZIP SHA-256 `97d60665db10bade986d497086600f24d45de1acb0fd2100fdf84f3fbe516a5a`。已独立下载、核对长度和摘要并保存原始 plan/gate 与完整 job 日志；见 [证据目录](evidence/stage-E-attempt1/)。门禁前置检查已实际通过：已验收 D 的历史 raw gate 重跑、原生审查收据绑定、P071 祖先关系、保护 refs/测试和版本分配审计。

## 已完成但尚未获得 Android 验收的候选修改

静态地图：独立 RouteMapActivity、地图覆盖提示、视口适配/恢复、多 Segment 的保留几何与 Mapsforge 规划路线层。静态页面不绑定定位服务、不请求 GPS、不创建运动记录；全应用已有前台定位仍可能运行，不能把“该页不新增请求”描述为“整个应用没有 GPS”。

前台跟随：RouteMatcher 实现球面最近线段投影、累计/剩余距离与进度、真实偏离距离、过期/精度/跳点拒绝、交叉与环路歧义、连续三点重新确认；不修改原始 GPS 数据。RouteFollowController 仅消费原有 TrackRecordingService 预览，bind flags=0，不启动服务或新增定位 owner。状态写入独立 AtomicFile，进程重启时原 FOLLOWING 恢复为 PAUSED，要求显式继续，不恢复陈旧进度。详情提供选择、开始/暂停/结束及静态地图；四种首页共享规划路线层而保留原有主题结构。

新增测试代码包括8个静态地图、9个原生跟随场景，以及独立于 JUnit 总数的实际 FOLLOWING 进程终止/新进程恢复验证；前代8个实际事务终止验证保留。新增24张地图/跟随截图计划和原有截图校验保留。这些是待执行测试，不能记为已通过。

所有已验收 D 的测试文件逐字节保留。没有修改 services、sensors、历史运动数据仓库、旧 GPX 导入导出、GPS/BLE 生命周期、P071 一级导航或数据库 schema43。候选完整变更文件清单见 [changed-files.txt](evidence/stage-E-attempt1/changed-files.txt)；实际 Android 兼容性仍须编译和设备验证，不能由静态审查推定。

## 当前候选测试状态

|范围|Tests|Executed|Passed|Failures|Errors|Skipped|
|---|---:|---:|---:|---:|---:|---:|
|本地独立路线纯 Java（192MiB 堆）|141|141|141|0|0|0|
|本地全部 Python 辅助测试|188|188|188|0|0|0|
|本次 Actions 完整 JVM|未执行|0|0|—|—|—|
|本次 API35 专项（计划73）|未执行|0|0|—|—|—|
|本次事务终止8项+跟随终止1项|未执行|0|0|—|—|—|

本地141包含之前98、匹配29、地图几何14；原始输出保存在证据目录。Android build/Lint 未执行；新原生截图实际审查数0。阶段 D 的56个原生测试通过与49张截图审查不适用于新候选。完整原有 API35 回归、签名、P071覆盖升级、公开下载验证、真机 GNSS/BLE/OEM 手势仍不能宣称通过。

## 历史保护与恢复路径

阻断后重新审计：13个既有 Release、121项资产的 ID/大小/摘要/链接及历史 Release 身份均与已有交付收据一致；全部保护 refs 保持不变；P071 Tag 解引用仍为 `857c744321825a2656d77f45d57c6e43b4334962`；未创建 P08 Tag/Release。详见 `protected-release-audit.json`。

最小恢复条件是从原始备份或已下载的手机/电脑取回上述同一 SHA-256 地图及署名/manifest，保存到**新的独立测试 Artifact**或新的受控测试文件来源；不可改写旧版本 Release 资产。恢复后先验证长度、摘要、Reader/Writer0.25.0及署名，再只调整 P08 夹具获取位置，重跑完整阶段 E，实际审查新截图并提交验收报告；全部通过后才进入 F。没有要求用户安装 Android SDK/Studio。缺失文件恢复之前保持阻断，不推送假通过或提前签名发布。
