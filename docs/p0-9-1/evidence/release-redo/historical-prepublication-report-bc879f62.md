# P0.9.1 临时APK交付执行报告

当前状态：精确源码982b2afc的完整回归、原始Artifact、68张原生图，以及全新固定签名APK、实际P090覆盖升级和35张签名原图技术审查均通过。PR #10已正常合并为bb26095ebf081af8dab3c6ef9994e1d2c6b4048b；合并后逐树核验通过，已单独绑定正式Artifact/APK完成发布审批，待激活预发布和匿名下载核验，尚未宣称公开完成。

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

用户明确委托「参考之前的版本，由你完成审核。」本轮为用户委托Agent技术审查，independentHumanReview=false，不冒充独立人工。源码审批仅激活构建及升级；实际新签名产物已另行审查，见下文。公开发布审批仍单独关闭。

20:17UTC重新核验24分支、17Tag，6785无外部分配；历史Release/Tag/资产不变，P081保持Latest Stable，PR7仍Open Draft，目标集成头fb04。历史P08专用流程在P090合并时已因旧版号约束拒绝新版本，记录在[旧流程审计](evidence/release-redo/legacy-p08-integration-ci.json)；不将其当作本轮测试执行，也不修改其历史约束。

待实际完成：独立Draft资产核对后公开Pre-release、全新环境匿名下载核验。真实GNSS/BLE/OEM/户外手势/长期稳定性仍NEEDS_DEVICE_VALIDATION。

## 全新固定签名APK与实际覆盖升级

[签名/升级Run49158848771](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/49158848771)，scope151222712787、approved-tests151222774176、signed151223085970及export151226993011成功。审批/流程提交fd1803165349f95590758c2aec23a49b125f8ba6，实际产品/测试/APK源码仍为982b2afc37b01d98be4808d42e6841f33bbc5bae。只使用原protected android-release固定密钥，优化R8/资源任务实际执行，临时密钥清理通过；未重建任何历史版本。

| 项目 | 实际结果 |
|---|---|
| Application ID | com.fox.runner |
| Version Name / Code | v0.1.0-p0.9.1 / 6785 |
| APK大小 | 3437533 bytes |
| APK SHA-256 | 65c018a8ff4a5aa44283b50292f4d2c5e455b454945bee2d8062b897b3d59a0a |
| 固定证书 SHA-256 | E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22 |
| APK检查 | 实际V2签名/内容摘要、二进制Manifest、非debuggable、zipalign/ZIP及无.map通过，权限/minSDK/targetSDK与P090一致 |
| 源码ZIP | 111721252 bytes，SHA-256 55db0d40414abb96c94cdf696af434031b8a055fbf2722f4354b496501568503；2848个Git blob逐一一致 |
| 正式Artifact | 16694628780，136386810 bytes，整个ZIP SHA-256 199b93392e0adcacc831de48c63f7b9b982d8dc0a2bee6cca42ceff938eeec03 |
| 原始签名报告 | 16695336757，12189038 bytes，整个ZIP SHA-256 e612c1a43e05e29adf4d0fc8607615f78e832ee596c1e427536fda34018a2890 |

独立API35实际先安装原公开P090/6784/SHA308135d3...，再对新固定签名6785执行adb install -r，输出Success；没有卸载、pm clear或清空数据。运行器实际从设备拉取SQLite，integrity_check=ok；即时原数据库文件SHA、逐行SHA、schema43、2条运动/88轨迹点/80心率样本，以及所有原私有文件、原始偏好及其字节SHA、地图及其选择、原已选路线、GPX均一致。原地图105834033字节和54120672...SHA不变。

随后实际签名APP打开历史地图/速度/原始心率/Canvas，操作原GPX分享选择器并导出40个真实保留点，使用旧路线跟随。再从真实路线库Create进入规划、原生坐标输入精确回读并匹配三个Java标签，生成187点/5145米/2道路段，保存后返回、重启重开详情，显式选择新路线、开始及暂停跟随。最后旧DB行、计数、地图、GPX、原路线文件仍保留，仅因显式测试新增1条规划路线并改变选择，不把这次用户操作误报为升级丢失。

[原始报告完整ZIP](test-results/signed-49158848771/original-signed-reports.zip)、[build-info](test-results/signed-49158848771/build-info.json)、[原始升级收据](test-results/signed-49158848771/p091-upgrade-retention.json)、[本地独立字节/数据复核](test-results/signed-49158848771/independent-technical-inspection.json)、[实际Release资源ID映射](test-results/signed-49158848771/independent-resource-mapping.json)、[35张实际签名PNG审查](evidence/release-redo/signed-visual-review-49158848771.json)。初始独立检查中的pixelReview=PENDING保留其生成时语义，后续像素批准是另一个实际操作记录，未篡改原始证据。

实际查看8张联系图覆盖32个四主题明暗历史画面，及规划3图联系图和3张全尺寸原图；曲线、GPS断点、端点、地图道路、动作均可读。最终跟随图明确为测试主动暂停后的PAUSED状态，不冒称活动跟随截图。签名原生会话为英文；中文由同源码实际Locale测试及Release中75个已使用P09资源ID/语言配置逐一映射补充，唯一优化移除的是未使用p09_hint，不声称额外签名中文会话。

![实际签名道路规划](evidence/release-redo/signed-ui-49158848771/p091-signed-real-road-preview.png)

![实际签名保存后重开](evidence/release-redo/signed-ui-49158848771/p091-signed-saved-route.png)

所有数据为独立模拟器受控历史GPS/HR/GPX/路线/偏好夹具；不把它写成真实用户手机数据或真实GNSS/BLE/OEM证明。真机清单所有物理项目继续NEEDS_DEVICE_VALIDATION。正式APK只取上述全新已通过Artifact，所有旧UNACCEPTED/失败/取消资产排除。接下来正常PR10合并及独立发布审批，尚未创建Tag/Release。

## 正常合并与独立发布审批

用户委托Agent技术审查以COMMENT提交，Review6322075157，不伪装GitHub人工APPROVE。PR #10从Draft转Ready，锁定已审查头da688c8caf313ee283ea01f1a012de9ec8d617f7，正常merge commit为bb26095ebf081af8dab3c6ef9994e1d2c6b4048b，两个父提交为原fb04集成头和该审查头。完整src、version.properties、release-ledger、build.gradle、Proguard与Wrapper逐树相同于实际签名源码982b2afc；保留开发分支，不推main、不强推、不删分支。

[合并及逐树核验](evidence/release-redo/normal-merge-and-tree-verification.json)、[合并后远程审计](evidence/release-redo/post-merge-publication-preflight.json)。24分支、17Tag、17历史Release/资产身份无未授权变化，6785仅为本轮同源码预留；P081仍Latest Stable。PR #7仍Open Draft，其head随它使用的已授权集成分支自然前进，未手动编辑/合并/关闭PR7。

独立发布审批只绑定实际已审查APK SHA65c018a8...、正式Artifact16694628780/整ZIP SHA199b9339...、源982b2afc、构建Run49158848771、流程fd180316、正常合并bb26095e及35个实际原图哈希。发布只能复用这些字节，不重建/重签、不覆盖历史Tag或资产。此处批准为用户明确委托的Agent，independentHumanReview=false，未声称独立人工。执行激活后才按p091_publish.py先新Tag/Draft上传校验，再draft=false/prerelease=true/make_latest=false；匿名核验尚待实际执行。

### 遗留P08流程，保留失败而不计通过

集成分支合并后自动触发旧P0.8专用阶段流程Run49161244942，作业151230403251。原始错误为Original test/phase/receipt modified: P071NavigationTest.java，发生于构建和测试前；后续always收据又因未下载fixture缺ATTRIBUTION.txt报错。本轮只在该原测试两个既有等待谓词中保护Activity根重建时的空值，所有原断言/动作/超时逐字节保留，P091保护脚本负例拒绝删断言/放宽超时，完整618测试中原P071实际执行通过。旧P08字节锁仍按其历史契约拒绝，未修改、屏蔽或转计通过。该旧流程在P090集成时也已因固定P08版号拒绝新版本；它不是P091测试执行证据。

[本次旧流程完整日志与处置](test-results/legacy-p08-after-merge-49161244942/disposition.json)。当前独立P091精确源测试、固定签名、真实升级和原图门禁均通过；不宣称所有历史代际工作流为绿色。遗留CI代际路由仍保留为配置限制。

本地读取合并Git对象时产生空间不足，已确认无活动Git进程后只移除未索引的失败tmp_pack，并核对合并/头/实际构建源三个Git对象哈希；没有删除任何索引pack、历史提交或原始Artifact。部分已核验的重复展开副本按其仍保留的完整ZIP重建，所有原始归档和仓库证据仍保留。该本地临时问题未影响签名APK、CI或用户数据。
