# 阶段 E 恢复验收：真实原地图、共享 GPS 重新居中与路线跟随

2026-12-11，阶段 E 接受；自动进入阶段 F。**这不是固定签名 APK、覆盖升级或产品发布的交付报告。**

## 身份和原始证据

实际候选源码：`874d5c2c0225671069ec06903cd7e148d6b23e5a`。原分支 `feature/p0-8-0-gpx-route-follow`，没有重建、reset、rebase 或强推。PR #7 保持 Open/Draft，base 为 `fix/p0-7-1-navigation-backstack`，没有合并任何 PR。

运行：[48739436997](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48739436997)，实际 API35 AOSP mediumPhone，设备 `Android SDK built for x86_64`，CI/设备时区 Asia/Singapore。原 Artifact `16499820314 / P08-phase-E-48739436997-1`，**32187805 bytes**，SHA-256 `75e220c3c1164a764ca0e02693928f7d50f85a5a37b0c1e99ffda3615dc89f89`。

已独立下载并核对 ZIP 大小、摘要和 CRC，读取全部原始 JUnit XML/Gradle 日志；另将该源码的原始门禁重新运行于下载证据上，成功。原 PNG、XML、完整日志、下载收据、进程探针、逐项方法清单与截图审查在 [evidence/phase-E](evidence/phase-E/)，[验收收据](evidence/phase-E/acceptance.json)、[逐图审查](evidence/phase-E/visual-review.json)、[全部文件摘要](evidence/phase-E/evidence-sha256.json)。原始日志保留空格和换行，不为格式检查改写。

## 原地图恢复和长期获取

四个用户附件已分别用系统 sha256sum 校验，再使用原分支 `map-transfer.py join` 依序重组，独立复核整文件；完整身份见[14号恢复报告](14-original-map-restored.md)。

| 分片 | bytes | SHA-256 |
|---|---:|---|
| part01 | 31457280 | 3449544940643daf2bce925251757b174a6dd48e22eb3907f04c4cd5af01dbfa |
| part02 | 31457280 | eb76a34d65fe2b85dcbe9897bf2d56b62e527456e30d33975e41f848f41afb71 |
| part03 | 31457280 | de772bf410128b6a129ae74b904159d334353adfc208254f0aaa8f75b32a838a |
| part04 | 11462193 | 080328f91b7385a3d1b6eee648f961cfe31b79cda6a07c95b22d640a16063ba1 |

原 `.map` **105834033 bytes**，SHA-256 **5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e**。本轮 CI 下载后、测试结束后均再次核验；本地原附件重组文件在本轮测试结束后也再次经系统 sha256sum 核验不变。没有把原 `.map` 当作历史完整 ZIP，没有修改、重制或将其放入普通 Git/产品 APK。

长期来源：[独立测试数据 Pre-release](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/tag/test-data-mapsforge-5412067262da)，固定 Tag/Release ID/地址/长度/SHA 记录于 `.github/p08/map-fixture.json`；不是产品 Release，不占 Android versionCode，非 Latest。原 manifest、OpenStreetMap 署名、ODbL 许可和来源完整保留。六项公开资产曾逐项匿名重新下载；本轮 Actions 又实际从相同固定版本下载验证成功。获取脚本检查 HTTP、长度、摘要和完整资产身份，失败清理不完整文件并使测试失败，不依赖短期 Artifact 或缓存。许可、资产清单和保留策略详见[15号报告](15-persistent-map-fixture.md)。

真实配置为 Mapsforge Reader/Writer **0.25.0**；原图格式 version4，边界 **21.025508,111.349484 → 25.222025,118.488622**，文件元数据、实际瓦片 ways/POI、两次关闭重开均经实际 Android 读取。测试地图只在专用资源和隔离的 debug/test APK/模拟器夹具中使用，没有访问实际用户数据目录。

## 实现审查和实际修复

保留 A～D 的 GPX、独立二进制 Route Repository、SAF 预览/多路线导入及路线库/别名/删除实现。原 P071 业务/导航、GPS/BLE/记录服务、数据库及旧 GPX 源码未改；schema43。阶段 D 已验收的204个 Java测试/辅助文件逐字节保持，原 P071 测试断言没有削弱。

静态 RouteMapActivity 新增明确的 My position 入口，消费同一个 RouteFollowController 的现有 TrackRecordingService 预览。控制器仍 bindService flags=0，不使用 BIND_AUTO_CREATE，不创建 GPS owner/第二服务/正式运动。静态页本身没有 service bind、定位请求或权限请求；原应用级 ForegroundGpsController 的既有前台定位策略仍然存在，不能据此声称整个应用没有 GPS。

新鲜定位才显示标记并允许重新居中；超过5秒/非法或未来越界数据移除标记、禁用入口。GPS 更新不移动静态视口；只有用户主动点击重新居中才移动。实际验证先手动拖动、保留视口、点击后恢复真实当前位置，及覆盖范围外明确提示。

复用 Mapsforge/既有离线地图仓库和共享地图组件；多 Segment/空 Segment/单点、断段、绿起点/红终点/命名途经点、缩放拖动/适配、重建/关闭重开保持正确。跨日期线视口和高纬 Mercator 显示限制明确说明，不改原 GPX 坐标、不虚构道路。不可读地图错误此前误写成路线库错误，已修正；静态页加入既有 Mapsforge/OSM 可见署名。

沿用候选球面最近线段投影、累计/已完成/剩余/百分比/真实偏离距离，不改变 GPS 原点。检查非法/过期/低精度/跳点、环线/交叉歧义、长时间丢失后保留可靠进度及三个不同新点重新确认。AtomicFile 只持久化路线身份和阶段；新进程 FOLLOWING 恢复 PAUSED，无旧定位/进度自动恢复，必须明确继续。结束跟随不结束正式运动；结束运动保留路线及其原摘要并继续跟随。

Precision Pro、Quiet Minimal、Outdoor Explorer、Neon Pulse 保留各自布局与8种明暗配色，复用同一地图/路线状态；开始/暂停/结束、指标、心率和原导航保留。发现实际 Release Manifest 的 application replace 漏了四个路线 Activity，已补齐为私有页面，且由实际优化 Release APK 的组件审计确认。

## 实际测试统计

| 套件 | Tests | Executed | Passed | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|---:|---:|
| 完整 Python 辅助测试 | 207 | 207 | 207 | 0 | 0 | 0 |
| 完整 Gradle JVM | 308 | 308 | 308 | 0 | 0 | 0 |
| API35 阶段 E 专项 | 117 | 117 | 117 | 0 | 0 | 0 |

API35 分项为解析8、仓库6、导入10、路线库/详情14、原导航18、静态地图8、跟随9、原图14、匹配29、设备捕获环境1，均按 class/method 与原始 XML 逐名核对。[方法清单](evidence/phase-E/executed-methods.json)保留全部名称。29项匹配断言与原 JVM 测试主体逐字节相同，是 Android 上的重复执行覆盖，不将两者相加冒充新增功能数量。设备环境1项验证实际系统三个动画比例为0，属于证据质量检查。

另有8项外部强制终止事务（准备/提升/提交/删除/重命名等阶段）及1项 FOLLOWING 终止恢复，均验证生产者和新进程 PID 不同、没有中间清数据/重装。故意被中断的生产者不算通过的 JUnit；独立验证收据在 p08-transactions 中，不重复加到117项。

Debug、实际无签名优化 Release、Debug/Release Lint、R8和资源优化、原始地图读取/离线渲染、测试后原图摘要均通过。该无签名 Release 仅用于检查：com.fox.runner，v0.1.0-p0.8.0 /6782，3346336 bytes，SHA-256 `155547f1ebfcefe6cadfa7bb20882a5ef68a021f2c70f30971647b79fc28cef6`。**无签名且不可发布，不是最终交付 APK。** 默认正式签名路径仍要求既有固定密钥；没有创建或提前使用 JKS。

## 原生像素审查

原始 PNG **116张**，包括25张既有导航、8张导入、16张路线库/详情、8张合成地图、16张无底图跟随、43张原图专项。按原始摘要去重为113种像素，所有116个路径均登记。原图读取场景不额外伪造截图；缺图、损坏副本、覆盖范围外/投影限制视口明确标识无原底图，合成地图不冒充原图。

Codex 实际打开全部13张审查联系表，逐图检查文字、布局、颜色、地图、路线/定位、状态和遮挡；另打开修复后的两张路线库、不可读地图、重新居中、横屏导航及正式运动中原 PNG。原图未修改，联系表仅为审查缩略副本。所有图绑定该源码/API35/设备/场景/SHA；没有用阶段 D 或旧候选截图替代。本轮未发现空白窗口、过渡叠层、关键控件裁切或错误状态。

正常跟随8%、暂停/结束8%可辨认；继续后的图如实显示 Waiting GPS8%，没有把保留进度说成最新定位。交叉与环形起终重合显示 Ambiguous match，GPS恢复先 Confirming position5% 再 Following33%。正式运动中可见合成142bpm/Recording/路线跟随，结束后 Finished 且跟随12%和原路线保留。四套首页布局和8配色均实际查看，地图仍使用原离线渲染样式。

前轮两张路线库截图停在启动/过渡窗口，因此即使自动化全部通过仍拒绝视觉验收。仅对测试设备启用 animationsDisabled，并新增实际三比例断言和91张P08图根背景色门禁；用两个真实失败PNG作反例回归。原 P0UiCapture 和 P071/A～D用例/断言保持原样。配色门禁不替代本轮实际逐图审查。

## 历史和后续门禁

原10/12/13号阻断报告保持原样。attempt1过期地图Artifact、attempt2顺序错误、attempt3/4上传/下载通道、attempt5 API/运动样本问题、attempt6清理掉收据/明暗元数据、attempt7/8无签名配置、attempt9后续补足组合场景、attempt10错误文案/署名、attempt11 Maven429、attempt12过渡截图等证据全部保留。此前绿色自动化不追认成已通过视觉或发布门禁。

原始地图资源和阶段 E 门禁现已解除。接下来自动执行 F：完整旧业务 API35/JVM/Python/Lint/Release/GPX1.1、GPS/BLE/权限/持久化/进程验证、全部新源码截图，再用原固定签名环境构建、真实 P071 APK `adb install -r` 覆盖升级、独立产品 Tag/非Latest Pre-release和匿名下载复核。未完成这些门禁前不发布、不宣称 P08已完成。真实手机 GNSS、BLE射频、OEM后台/返回手势继续 **NEEDS_DEVICE_VALIDATION**；本轮仍不实现 P0.9 道路规划/重规划、转向/语音导航或 POI搜索。


## 补充覆盖发现（2026-12-11，尚待实际执行）

原报告绑定874d5c2的117项API35、116张实际图像和8+1外部进程验证均保持真实有效。后续完整性核查发现，它们未执行损坏跟随状态文件、已删除路线的冷启动恢复、切换选中路线和后台过期定位的明确用例；因此117项成功不能涵盖用户要求的全部生命周期门禁。签名与发布保持未激活。新增独立生命周期2项及8种冷进程恢复将在完整F之前实际执行，并在完整F对最终源码再次回归。此处不是补充用例的通过声明，也不修改任何旧测试或历史失败证据。

## F补充恢复门禁执行结果（2026-12-11）

原E117项成功保留；此前发现的2项原生生命周期与8种损坏/schema/删除/切换/暂停/结束/未选择/备份冷启动恢复，已在源码44f6b9d的F运行48749734701实际执行、原始证据复核通过。各进程PID不同且不清数据/重装，见17号报告和phase-F原始收据；不将它们重复累计为完整590之外的新功能总数。此补充不改写历史E结果或失败证据。
