# 原始地图已恢复；阶段 E 继续开发（2026-12-11）

四个用户附件分片已实际读取、逐片校验并重组。使用当前分支 map-transfer.py join 后，又使用系统 sha256sum 独立计算完整文件摘要：**105834033 bytes / 5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e**，与要求完全相同。原文件位于执行工作区 `/tmp/RunnerGardenia_GD_PRD_Zhangzhou_Dongshan.map`，没有进入普通 Git 或用户正式地图目录。此前 10、12、13 号失败/阻断报告保持原样。

| 分片 | 实际 bytes | 独立 SHA-256 |
|---|---:|---|
| part01 | 31457280 | 3449544940643daf2bce925251757b174a6dd48e22eb3907f04c4cd5af01dbfa |
| part02 | 31457280 | eb76a34d65fe2b85dcbe9897bf2d56b62e527456e30d33975e41f848f41afb71 |
| part03 | 31457280 | de772bf410128b6a129ae74b904159d334353adfc208254f0aaa8f75b32a838a |
| part04 | 11462193 | 080328f91b7385a3d1b6eee648f961cfe31b79cda6a07c95b22d640a16063ba1 |

原始工具清单与独立摘要在 [map-restored-2026-12-11](evidence/map-restored-2026-12-11/)。原 build-manifest.json 和 ATTRIBUTION.txt 的自身大小/摘要仍与 12 号报告相同，文件名、地图摘要、原始来源 PBF、构建 Commit/Run 和 Reader/Writer 0.25.0 均对应恢复文件。

## 来源和持久化状态

已读取 OSM 官方 copyright 页面和 ODbL 1.0 完整法律文本。官方说明允许复制、分发、改编数据，但要求署名和同许可再分发；本地图作为区域数据库按 ODbL 1.0 分发，保留原署名、原 manifest、原来源/构建信息并附官方许可。许可地址：https://opendatacommons.org/licenses/odbl/1-0/；来源声明：https://www.openstreetmap.org/copyright 。未购买新服务或启用 LFS；当前没有已验证 LFS 配置、容量/带宽证据。

已创建独立测试数据 **Draft**，预定 Tag `test-data-mapsforge-5412067262da`、Release ID `477697258`、target `7b4a5e002c69ad7400d96aad7b6f325310249313`。它与产品发布分离、Pre-release、非 Latest、不分配 Android versionCode。此时仍无已发布的数据 Tag/资产来源。上传六个准备好的固定摘要文件时，GitHub uploads.github.com 返回 HTTP401；用仅150字节 ATTRIBUTION.txt 再试仍为401。仓库 API 仍报告 push/admin 权限，不能因此认定资产上传通道可用。没有修改旧 Release，也没有公开不完整数据 Release。

`.github/p08/map-fixture.json` 固定预期版本、Release身份、原构建源码、六个资产地址/大小/SHA-256；新下载脚本要求非 Draft、完整资产集合、元数据与实际下载字节匹配，HTTP失败/截断/超限/错误摘要均清理自身临时文件，不覆盖已有文件，不自动跳过真实地图测试。P08 版本审计仅为这一确切数据 Release 增加严格校验路径，不豁免未知 Release 的 build-info 和版本冲突检查。仍需资产上传通道恢复，完成发布、独立重新下载和 Actions 实际下载后，才能宣称可持续获取门禁通过。

## 已实施的阶段 E 候选修改

静态路线页新增“我的位置”、新鲜定位/无定位/地图覆盖范围外状态。它通过同一个 RouteFollowController 读取已经运行的 TrackRecordingService；仍为 flags=0，不启动服务、不登记 GPS owner、不改变来源/采样设置、不创建运动。控制器增加的是 UI 读取者集合，非 GPS owner。只有显式点击移动视口；新定位仅更新标记，过期后移除并禁用重新居中。

新增 10 个 P08RealMapUiTest 原生场景，要求原始地图自身大小/摘要、地图元数据/边界/有要素瓦片、完整可见瓦片渲染、缩放/拖动/释放重开、真实地图断段/途经点、定位/重新居中/过期/范围外、部分/完全超界、缺图/损坏测试副本、四套主题八配色、跟随状态及重建。34 张原始地图场景截图分别绑定实际源 Commit、API35、设备、场景、PNG摘要、地图摘要及飞行模式，必须另作实际像素审查。仅无地图/损坏副本/视口在地图外的截图会明确标记 originalBasemapVisible=false，不冒充真实底图。

原先尚未验收的 E 用例 `staticPageWhileFollowingAddsNoMapGpsOwnerAndNoLivePositionLayer` 与用户本轮新增的当前位置要求冲突，改为验证共享新鲜定位、仍无新增 owner、仍无运动，并将原“覆盖层数<=2”替换为精确的“规划路线+GPS精度+GPS标记=3”；这不是删除用例或降低断言。P071 和 A–D 已验收原测试全部保持。

E 工作流不再使用失效 Artifact ID。它先执行可独立进行的 Debug/Lint/完整JVM/AndroidTest编译/Release Manifest检查，再要求新的持久化地图下载成功，之后才允许实际83项原生场景和独立终止恢复。测试所需地图未下载则任务失败，不伪造通过。新增门禁要求10份原始地图收据、34张真实场景PNG和持久化下载收据；完整 Gradle stdout/stderr 与测试 XML 一并留存。阶段 F 全量回归、完整 Release/原签名/覆盖升级/产品发布仍未通过，不能由这些候选代码推定成功。

## 本地实际执行（不能替代 Android 验收）

| 范围 | Tests | Executed | Passed | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|---:|---:|
| 全部 Python 辅助测试 | 195 | 195 | 195 | 0 | 0 | 0 |
| 独立纯 Java 路线测试 | 141 | 141 | 141 | 0 | 0 | 0 |

纯 Java 使用 JDK21、source/target17、192MiB堆；本环境缺少 `--release17` 所需符号文件，首次编译未启动测试，改用项目兼容设置后实际执行141项。这不是 Gradle完整JVM套件。依赖使用已核对摘要的 Mapsforge 0.25.0 与 JUnit4.13.2。

另外实际用原始地图执行 JVM MapFile Reader：两次打开/关闭/重开、原始元数据和四个城市各两次瓦片读取成功（广州、深圳、漳州、东山；含真实way/POI计数）。前后地图摘要不变。这个独立读取探针不计入上述 JUnit 总数，不是 Android 渲染或真实 GNSS/BLE 证据。

Android 编译、Instrumentation、截图及持久资源下载结果须以接下来绑定候选提交的 Actions 原始结果为准；当前还没有本轮原生截图通过收据。真实 GNSS、BLE射频和 OEM 后台行为继续 NEEDS_DEVICE_VALIDATION。
