# P0.9.1 临时APK交付执行报告

当前状态：源码`982b2afc37b01d98be4808d42e6841f33bbc5bae`的完整回归、原始证据核验和68张原生PNG实际审查通过。已单独批准重新执行固定密钥构建及真实P090覆盖升级。新的签名APK、完整升级验收、PR合并和公开发布尚未完成，不计通过。

## 身份与精确源码测试

`com.fox.runner` / `v0.1.0-p0.9.1` / `6785`；产品树`815670d6ab0a5c231f3f84c21faebb72b3493730`，全部src树`b26791a474889cecb6bc981219e9b11e7675cec5`。[PR #10](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/pull/10)仍为Draft，目标feature/p0-8-0-gpx-route-follow。P090集成基线fb04、原APK源码57bc和已发布资产均未变化。

[完整回归49152138329](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/49152138329)，完整作业151201218451、证据导出151220077549均成功。下表从实际原始XML/helper收据重算，专项另列、不叠加。

| 范围 | Tests | Executed | Passed | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|---:|---:|
| JVM / 原真实地图 / A* | 382 | 382 | 382 | 0 | 0 | 0 |
| API35完整回归 | 618 | 617 | 617 | 0 | 0 | 1 |
| P09/P091原生专项 | 18 | 18 | 18 | 0 | 0 | 0 |
| Python helper | 278 | 278 | 278 | 0 | 0 | 0 |

唯一Skip为原历史TrackRecordingServiceStateMachineTest.recording_stopGPS_noop，未计通过。Lint无Error/Fatal，完整保留1220 Warning、191 Hint；Actions原有弃用提示也未屏蔽。测试编译及Debug构建实际执行通过，沿用Wrapper/AGP、JDK21/source17、API35和Asia/Singapore；未在Cloud安装Android SDK。[实际命令](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/blob/982b2afc37b01d98be4808d42e6841f33bbc5bae/.github/workflows/p091-checks.yml)。

## 原始Artifact及真实地图

完整Artifact16695135331，180277666 bytes，SHA-256`2b90936abb31ff5843795230abfb80f99905fb34427d4fbd57593a599aed17ac`。整个ZIP已下载，大小、API digest、源码/Run、CRC与安全路径逐项核对。永久导出另有SHA-256`99dcb0eb0c8de5e01226c91abf0cd08ebbead54cd1c3b73c0f652d701e6d49ab`，857文件逐一核验。68张原图和两个门禁JSON在原始ZIP/永久导出中逐字节相同，两种归档身份不混用。

[原始XML/日志/Lint归档](test-results/accepted-49152138329/raw-test-reports.zip)、[独立统计](test-results/accepted-49152138329/independent-summary.json)、[Artifact身份](test-results/accepted-49152138329/reports-artifact.json)、[整ZIP核验](test-results/accepted-49152138329/original-archive-verification.json)、[两种导出比对](test-results/accepted-49152138329/original-vs-permanent-crosscheck.json)、[永久原图与报告](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/blob/delivery/p0-9-1-ci-evidence/runs/49152138329-1/evidence.zip)。

真实地图105834033 bytes，SHA-256`5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e`，JVM及Android测试前后相同。原道路/POI/全图67808块索引、缓存、无匹配与取消保护执行通过。原P09案例186点/约5249米；本轮入口案例真实从路线库Create开始，经地图点击和编辑器精确替换三点，得到187点/5145.366908177733米/2段道路，保存返回、重开、静态地图和原跟随选择成功。[P09收据](test-results/accepted-49152138329/results-p09.json)、[入口及坐标收据](test-results/accepted-49152138329/results-p091.json)。

## 产品与实际像素审查

路线库固定显示「新建路线」和独立「导入 GPX 路线」，空/有路线均可见，48dp触摸目标，创建与备用菜单共用opening和fromLibrary返回栈。保留原导入、仓库、重命名/删除、静态地图和跟随。76对中英资源覆盖规划菜单、状态、稳定错误码、POI、保存及P09详情；不改写用户/POI名称、坐标、GPX内容或持久化格式。[入口](route-library-entry.md)、[本地化](localization.md)、[完整代码审查](code-review.md)。

[本轮68张原图实际审查](evidence/release-redo/visual-review-982b2afc.json)：已实际打开20张联系图、8张全尺寸道路预览、3张横屏关键原图及额外英文P08库图。四主题明暗、320dp/360dp/横屏、中文1.3字号及中英对话框通过应用界面技术审查。小屏规划/详情使用原生滚动，初始视口下方控件需滚动；横屏库两操作并排，规划左地图/右滚动，原地图>160dp断言保留。未观察到应用操作重叠或入口文字截断；系统栏保留原Android/项目行为，不声称新增OS栏对比度修复。

![中文空路线库](evidence/release-redo/ui-982b2afc/p091-precision-light-library-empty.png)

![横屏真实道路预览](evidence/release-redo/ui-982b2afc/p091-zh-large-1920x960-preview.png)

[本仓库P090修复前原图](evidence/release-redo/p090-before-ui/provenance.json)：底部只有导入，原Toolbar规划快捷项在该宽度可见但挤占标题；当前额外英文原图标题完整并有两个底部入口。唯一产品依据是本项目源码和原生证据。

[15项关键实现逐字节保护](evidence/release-redo/source-protection-982b2afc.json)：道路引擎、Mapsforge0.25、桥隧/高度层/步行/A*/吸附、原子仓库、schema43、GPS/BLE/记录、GPX及跟随与P090相同。20途经点、120000节点、240000边、20秒、150米、POI90秒/100结果等未放宽。原P09断言保留；P071T10只增加两个根重建等待保护，所有原断言/动作/超时保持，负例验证不能删除或放宽。

## 无效产物隔离与签名准入

错误13a11/run49108472678已撤回，运行当时已失败，无需取消；UNACCEPTED16674037330永不接受。Run49140366399最终规划失败，原始11MB报告、失败PNG/XML/日志及部分保留数据结果完整保留；部分通过不等于整轮通过。Run49150873395因实际复现Python/Java标签半位舍入差异而主动取消，密钥清理成功，无正式候选。两轮材料见[test-results/failed-signing-49140366399](test-results/failed-signing-49140366399/README.md)、[cancelled-signing-49150873395](test-results/cancelled-signing-49150873395/README.md)。

当前修正仅为验收输入/显示：原生Ctrl+A/Delete和完整回读，签名重放绑定同源码实际道路成功三点，三个原生坐标标签仍精确匹配；新增实际执行未改项目Java格式器的边界回归。无原始坐标改写、算法重写、假直线、Skip新增或断言/限制放宽。全部src与05e9逐字节一致，仍重新执行当前源码完整回归。

用户明确委托「参考之前的版本，由你完成审核。」本轮为用户委托Agent技术审查，`independentHumanReview=false`，不冒充独立人工。[当前精确源码/Artifact审批](evidence/release-redo/source-and-test-review-982b2afc.json)只激活固定密钥构建及真实升级；发布审批仍为false。新签名APK、完整install-r数据保留和35张实际签名PNG产生后，另行审查和批准。

20:17UTC重新核验24分支、17Tag，6785无外部分配；历史Release/Tag/资产不变，P081保持Latest Stable，PR7仍Open Draft，目标集成头fb04。历史P08专用流程在P090合并时已因旧版号约束拒绝新版本，记录在[旧流程审计](evidence/release-redo/legacy-p08-integration-ci.json)；不将其当作本轮测试执行，也不修改其历史约束。

待实际完成：新固定签名构建、完整P0906784→6785 install-r及35张签名图/实际APK审查、正常PR10合并、独立Draft上传后Pre-release公开、全新环境匿名下载核验。真实GNSS/BLE/OEM/户外手势/长期稳定性仍 **NEEDS_DEVICE_VALIDATION**，见[真机清单](40-device-test-checklist.md)。
