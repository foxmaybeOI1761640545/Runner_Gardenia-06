# P0.9.1 完整临时APK交付执行报告

状态：精确源码 `05e9cd5fc65349a508b90c65d43d9145e8885839` 的完整回归和68张原生PNG实际审查已通过，现单独批准重新执行固定密钥构建与P090覆盖升级。尚未宣称新签名包、完整升级验收、PR合并或公开发布完成。

## 源码、版本与原始报告

`com.fox.runner` / `v0.1.0-p0.9.1` / `6785`，产品树 `815670d6ab0a5c231f3f84c21faebb72b3493730`。[PR #10](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/pull/10)仍为Draft，目标feature/p0-8-0-gpx-route-follow，基线fb04；P090实际APK源码57bc不变。P091 Tag尚未创建。

[完整回归 Run49142724535](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/49142724535)，complete-regression作业151171148260和export-review-evidence作业151194246173均成功。以下实际重算原始XML及helper收据；专项与完整总数不相加。

| 范围 | Tests | Executed | Passed | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|---:|---:|
| JVM / 原真实地图 / A* | 382 | 382 | 382 | 0 | 0 | 0 |
| API35完整回归 | 618 | 617 | 617 | 0 | 0 | 1 |
| P09/P091原生专项 | 18 | 18 | 18 | 0 | 0 | 0 |
| Python helper | 277 | 277 | 277 | 0 | 0 | 0 |

唯一历史Skip：TrackRecordingServiceStateMachineTest.recording_stopGPS_noop，未计通过。Lint0 Error/Fatal，保留1220 Warning与191 Hint。原Wrapper/AGP、JDK21/source17、API35及Asia/Singapore环境下的测试编译和Debug构建均执行通过；本地未安装Android SDK。实际命令在[精确源码工作流](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/blob/05e9cd5fc65349a508b90c65d43d9145e8885839/.github/workflows/p091-checks.yml)。

原始完整Artifact ID16691625297，179447453 bytes，SHA-256 `04dfa233d33219c85e0a47eceb136b79f517a11a6b7640e48e18ce531ba252b6`。整个ZIP已实际下载，核对API digest、源码、Run、大小、CRC及路径；选择性展开不改变或删除原始ZIP。永久筛选导出另有身份 SHA-256 `7d066060b29f8bf0a3567c1acf2f14d4c2ab80628ca536afeae7d6c9ae2470c1`，857文件逐一核验，两种ZIP身份不混用。

[原始XML/Lint/helper归档](test-results/accepted-49142724535/raw-test-reports.zip)、[独立统计](test-results/accepted-49142724535/independent-summary.json)、[Artifact元数据](test-results/accepted-49142724535/reports-artifact.json)、[P09真实地图门禁](test-results/accepted-49142724535/results-p09.json)、[P091入口及坐标门禁](test-results/accepted-49142724535/results-p091.json)、[永久原始报告与PNG导出](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/blob/delivery/p0-9-1-ci-evidence/runs/49142724535-1/evidence.zip)。

## 产品、真实道路与实际视觉审查

路线库固定显示「新建路线」及独立「导入 GPX 路线」，空库/有路线均可用，48dp触摸目标、无覆盖，创建与备用菜单共用opening保护和fromLibrary返回栈。原导入、重命名、删除、静态地图、跟随继续复用。76对中英资源覆盖菜单、状态、POI、坐标、八类稳定错误、保存和P09详情；仅显示层翻译P09描述，用户/POI名称、坐标、GPX和存储不改写。实现说明见[入口](route-library-entry.md)、[本地化](localization.md)。

地图105834033 bytes，SHA-256 `5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e`，JVM/Android前后均一致。全图POI67808块、真实索引/缓存/无匹配及取消/资源保护执行通过。原P09道路案例与截图使用186点/约5249米；本轮实际路线库入口案例先通过地图原生点击规划，再通过编辑器精确替换三点，得到187点/5145.366908米/2段，保存返回、重开详情、静态地图和原跟随选择成功。两个不同案例的距离分别保留原收据。

[68原图逐张审核](evidence/release-redo/visual-review-05e9cd5f.json)：实际打开20张联系表覆盖全部原图，并另行打开8张全尺寸道路预览、3张横屏关键原图及额外英文P08库图。四主题明暗、空/有路线、320dp/360dp/横屏、中文1.3字号及中英对话框通过应用界面技术审查。小屏规划/详情用原生滚动访问；横屏库两操作并排、规划左右分栏，地图保持原大于160dp断言。没有把视口外的可滚动内容误报成控件重叠，也没有仅凭文件存在批准。

![中文空库入口](evidence/release-redo/ui-05e9cd5f/p091-precision-light-library-empty.png)

![横屏道路预览](evidence/release-redo/ui-05e9cd5f/p091-zh-large-1920x960-preview.png)

[本仓库P090实际修复前图及来源](evidence/release-redo/p090-before-ui/provenance.json)：底部只有Import planned routes；该宽度Toolbar规划快捷入口可见但挤压标题。新图标题完整且两底部操作独立。产品依据只有Runner Gardenia自己的源码和原生证据。

[15项源码逐字节保护](evidence/release-redo/source-protection-05e9cd5f.json)：Mapsforge0.25、道路/桥隧/层/步行/A*/吸附/多段、POI/取消/草稿、原子仓库、schema43、记录/GPS/BLE/GPX/跟随及构建/权限关键文件与P090相同。20途经点、120000节点、240000边、20秒、150米、90秒、100结果及原路线点数限制未放宽。

## 签名失败保留与此次修复

错误原审批13a11/run49108472678已撤回；当时运行已完成失败，无需取消，UNACCEPTED16674037330永不交付。第一次有效委托审查后的签名Run49140366399也在最终规划门禁失败，未冻结正式候选、未合并或发布。该运行即时P0906784→P0916785 install-r、原始数据库/行摘要/私有文件/地图/偏好/已选路线保留，以及32张历史原生图和40点实际GPX导出属于部分通过，整轮仍为失败。

[完整原始报告ZIP、失败PNG/XML/日志及处置](test-results/failed-signing-49140366399/README.md)均保留；32图已实际打开作诊断，不作为新候选的签名产物批准。原多行MOVE_END/删除命令遗留坐标尾部，且硬编码路口未绑定已验证UI道路片段。修复采用原生Ctrl+A/Delete和完整文本回读；保留原地图点击断言，追加编辑器三点输入、精确点位、真实道路长度/点数及两段断言，签名验收只能重放该精确源码UI成功的三点，并再核对原生途经点XML。两个新增Python负例拒绝残留尾部、错误控件、错误源码/地图和缺失道路执行证明。无算法重写、假直线、断言删除、Skip新增或超时放宽。

## 分阶段批准和待完成事项

用户明确委托「参考之前的版本，由你完成审核。」本轮是用户委托Agent技术审查，`independentHumanReview=false`，不冒充独立人工。新的[源码/原始Artifact审查](evidence/release-redo/source-and-test-review-05e9cd5f.json)仅激活固定密钥构建及真实升级重跑。发布审批仍为false，实际签名APK、完整升级及35张新签名PNG产生后另行审查并批准。

19:01UTC重新审计24分支、17Tag，6785无外部占用；原所有历史Release/Tag/资产不变，P081保持Latest Stable，PR7仍Open Draft，集成头仍fb04。

待实际完成：重新固定签名与完整P090 install-r验收、实际新签名APK/35PNG审查、正常PR10合并、独立Draft上传后Pre-release公开、全新环境匿名APK/源码下载核验。未完成不计通过。真实手机GNSS/BLE/OEM/户外手势/长期稳定性仍 **NEEDS_DEVICE_VALIDATION**，见[真机清单](40-device-test-checklist.md)。

最新状态：签名Run49150873395因技术审核复现验收脚本跨语言舍入差异而主动取消；密钥清理成功，无正式候选/合并/发布。只修正验收显示格式匹配，原始坐标、原生精确回读、道路/段数/距离及全部原测试保留，新增实际项目Java格式器对照回归。源审批已关闭，修正后重新执行完整精确源码测试。取消证据见[test-results/cancelled-signing-49150873395](test-results/cancelled-signing-49150873395/README.md)。
