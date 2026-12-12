# P0.8.1 最终交付记录

## 当前执行进度（签名升级与合并完成，公开发布待执行）

新的精确源码 `89d5f80b766ec53e79bd2a30212ca37ece697889` 已完成 [全量CI 48971744233](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48971744233)。下载并读取本次原始XML：JVM343/343；API35 Tests600、Executed/Passed599、Failures0、Errors0、原Skip1；专项9/9单列；Python250/250（原231+16发布保护+3驱动导航）；Lint0 Error/Fatal、1125 Warning、191 Hint。实际检查本轮32张原生PNG的四联系表及抽查原图，八种主题四区域通过。产品Java/XML、主题、build.gradle及版本/台账相对740246de完全相同，仅签名驱动/失败证据修正。

[签名与实际升级48976540285](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48976540285)已完整成功。实际固定JKS Release APK：3365272 bytes，SHA `ae0e25be34d9aa8bc70aa8f75b9082640c6d118f0d30d2eae428ce7780027ae2`，原固定证书、身份/权限/ZIP/alignment/R8检查通过；真实公开P080 install-r升级，全部DB文件/行/设置/地图/路线/GPX摘要保留，实际八主题32图已打开检查，GPX分享选择器及40点导出通过。首次失败保留，不冒充通过。

PR #8已Ready并普通merge至原目标，合并提交 `990f02dd7ae1d9b92874d6cd4780c61975ebec0d`；全src及version/ledger Tree与APK源码89d5f80b完全相同。独立Tag/Pre-release/匿名下载门禁仍待执行，不提前写通过。下文保留此前执行经过，最终完成后重写为完整交付报告。

合并后原P080专用阶段工作流 [48977841532](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48977841532) 在版本准入按v0.1.0-p0.8.0/6782拒绝P081/6783；未执行Gradle或产生JUnit，不计通过。旧always收集因无前置产物失败。按用户要求原保护不变；P081必要门禁由独立完整CI48971744233和签名升级48976540285实际通过。失败原始日志和分类收据保留。

## 历史执行记录

当前状态：最终源码 `740246de616e35a79b5ca71c7c0dbbfddd13765e` 的完整 Actions 门禁和32张本次原生图实际检查已完成。**固定签名与安装保留检查已执行，但签名八主题步骤失败，发布停止；未合并、未创建Tag、未发布**。每个阶段完成后以实际收据更新本文件；任何必要门禁失败均停止后续发布。

## A. 已核对的源码与版本

- 仓库：`foxmaybeOI1761640545/Runner_Gardenia-06`。
- 分支：`feature/p0-8-1-history-visualization`，开始 HEAD `825c14335835e599cbf10659faa0095effc074da`，工作区干净。
- [PR #8](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/pull/8) Open/Draft/Mergeable；原目标 `feature/p0-8-0-gpx-route-follow`，HEAD `94029ec806985b0bdf0b7b88173a437931bb5b4c`。没有 Review、评论或未解决 Thread；不绕过任何审核/保护。
- `3caa61e` → `825c143` 的完整 Diff 只有 README、verification 和四张联系表；两者 `src/main` Tree 均为 `c4e0087aaa3aaa2800291333f2cf8e030b198b86`。产品代码和主题资源相同。
- 新分配：Application ID `com.fox.runner`，Version Name / Full `v0.1.0-p0.8.1`，Version Code `6783`。
- 审计所有18远程分支、15 Tag、15 Release（14个产品 build-info），及24次历史版本/台账变更，最大分配6782；6783没有占用。[远程审计](evidence/final/version-audit.json)、[历史分配](evidence/final/historical-allocations.json)。
- `version.properties` 与 ledger 同步；严格检查名称、唯一性、单调增长、原分配逐项不变和 high-water 一致性。`p081_preserve.py` 仅对这一审计版本变更例外；373个其他原测试/受保护文件逐字节不变。
- 产品源码/APK 构建/Tag 解引用/PR 合并/最终文档 HEAD：待最终执行，不将文档提交冒充 APK 源码。

## B. 功能冻结与最终审查

保留原两项功能：历史离线地图和独立 Canvas 轨迹、速度曲线；端点和断点、GPS估算说明、原心率/统计/GPX均保留。已阅读全部产品 Diff、新增测试和开发说明；不修改服务/GPS/BLE、数据库 schema43、WorkoutRepository、GPX、路线跟随业务、权限、在线依赖或签名身份。本轮没有产品代码修改。

现有 P080 工作流和批准文件原样保留。新增独立 `p081-release.yml` 和 P081 专用 admission/signing/upgrade/publication 脚本。流程只接受本仓库、开发分支 push 和精确源码批准，重新读取原始 JUnit 与并发版本分配后才允许 `android-release` 原 Secrets 签名。JKS 仅恢复于 RUNNER_TEMP，trap 和 always 双重清理，不归档密钥。

## C. 测试与视觉证据

已重新核验开发阶段 [48944309674](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48944309674) 的成功身份、Artifact大小/SHA/全部ZIP CRC，重放原始 XML：JVM343/343；API35 Tests600、Executed/Passed599、Failures0、Errors0、Skipped1。唯一 Skip 为原 `TrackRecordingServiceStateMachineTest.recording_stopGPS_noop`。专项9项不重复累计。开发阶段 Python231、Lint0 Error/Fatal/1125 Warning/191 Hint。

原32张PNG逐一重核摘要，实际打开四张联系表（八种主题、地图/回退/速度/心率）再次检查，未见布局或对比度阻断问题。最终版本配置后将重新运行既有完整门禁；当前不把旧结果计为本轮执行。

本地发布脚本预检：Python247/247（原231全部保留 +16项新发布保护测试）；保护检查通过。最终 Actions [48964823335](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48964823335) 实际成功：JVM343/343；API35 Tests600、Executed/Passed599、Failures0、Errors0、原Skip1；专项9/9单列不重复累计；Python247/247；Lint0 Error/Fatal、1125 Warning、191 Hint；Java编译与Debug构建成功。Artifact16615130076共158287686 bytes，SHA-256 `07e6afb27cffd80baf8d3e4f2acc614db829cee1ac578f8c26dfb6c7fbfa6086`，1819成员CRC全部核验。32张本次完整回归PNG的四张联系表已实际打开检查，另看Precision Dark heart和Neon Light standalone两张原图；八组合四区域均无阻断问题。专项目录中的重复截图不混作全量截图。见 [本次收据](evidence/final/final-tests.json) 和 [联系表](evidence/final/visual-ci)。固定签名 APK 原生八主题截图：**待执行、待实际检查**。

## D. 已发布 P080 基线与固定签名

重新匿名下载公开 `test-p0-v0.1.0-p0.8.0/RunnerGardenia-P0-Release.apk`：3350432 bytes，SHA-256 `ba9ff8a514f694b884e65490c9312eb3b9fc97e1fb4317a6599f94ccacbc0c6e`；ZIP CRC正确，二进制 Manifest 身份 `com.fox.runner / v0.1.0-p0.8.0 / 6782`；APK v2签名块证书摘要与固定证书一致。该本地提取不冒充 apksigner 的密码学验签，最终 Actions 会独立重下载并执行 apksigner/aapt/zipalign。

固定证书：`E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22`。新 APK/SHA/大小/实际签名/ZIP alignment：**待执行**。Secrets 列表 API 对 integration 返回403；没有读取秘密、改变凭据或推断密钥不可用，实际受保护 signing job 将验证其可用性。

## E. 覆盖升级与公开发布

升级脚本已准备：全新可丢弃 API35 装公开固定签名P080，受控夹具包含2条历史/88个TrackPoint/80个原始心率样本、设置、选择主题、原始100MB地图、有效路线库和已选路线、GPX；先原APK打开历史，再 force-stop 做摘要，`adb install -r`，比较数据/文件/设置/版本，再打开新签名 APK 检查地图、Canvas、速度、心率、统计、GPX Share。禁止卸载、pm clear 或清空应用数据。

原地图固定105834033 bytes / SHA-256 `5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e`，单独测试资源下载，前后验证，不打包 APK。

实际升级：**待执行**。PR正常合并：**待执行**。独立 Tag `test-p0-v0.1.0-p0.8.1`、Pre-release（非 Latest）、公开匿名下载核验：**待执行**。不会修改P080历史发布资产。

## F. 尚需真实设备

`NEEDS_DEVICE_VALIDATION`：真实GNSS、BLE心率带射频、OEM后台、真实手机返回手势、长期运行稳定性和真实接收应用分享。模拟器不替代硬件验收；全部自动化、原证书和实际签名覆盖升级门禁通过后才可发布测试 Pre-release。

补充宿主实际地图探测已执行：原始105834033字节文件SHA前后相同，广州夹具完整原始包络及实际瓦片覆盖为true，新加坡夹具为false；每条40个GPS点/两段/38个可靠速度点且含估算。不是Android或Gradle测试，不叠加测试数量，亦不替代签名升级。

## 签名升级首次失败，发布已停止

[48969688207](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48969688207) 使用原JKS构建真实Release：com.fox.runner / v0.1.0-p0.8.1 / 6783，3365272 bytes，SHA-256 `df0bacede5bb65179181a5cea91d3162ee8a6c8eddb7aaa77f2a66390e0a862a`，原固定证书、签名、aapt与alignment验证通过。实际install-r从6782到6783成功，前后schema43、2条历史/88点/80原始心率、数据库文件/行、全部设置、地图、路线库/选择、GPX摘要相同。Precision Light地图/Canvas/速度/心率四图已生成，实际看过地图和双图表，真实地图矢量和曲线断点存在。

整体签名验收**失败**：下一主题等待历史列表超时。驱动假设Tab重选重置列表，原P0Navigation/P0History语义明确保留详情；修复为正常Back到列表，并补3项驱动回归，不修改受保护导航或应用业务。改进截图驱动以完整视图尺寸验收，失败时保存最后窗口、focus、logcat和PNG；签名APK以UNACCEPTED Artifact隔离，只有全部门禁和视觉检查通过才允许正式payload。旧237m/43s合成统计不一致，新的独立夹具改为174m、44s总时长/40s运动，统计保护仍逐字段/摘要严格相等。没有放宽数据保留、列表存在、地图/曲线或主题断言。

失败收据：[failed-sign-48969688207](evidence/final/failed-sign-48969688207)。首次候选没有正式APK Artifact或公开资产，不能把元数据当成可下载APK。当前驱动修正后，将针对新的精确源码重新执行完整门禁；原740246de结果作为历史证据保留，不冒充新源码结果。
