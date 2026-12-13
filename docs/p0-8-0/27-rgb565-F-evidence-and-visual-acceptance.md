# P0.8.0 最终 F 原始证据与 633 张截图验收

26号报告的精确RGB565观测器修正后，新的最终候选源码 `c14512c1f13b12a884923007a45c87a8214e31c6` 的 [F 运行48875038309](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48875038309)成功，全部实际 Android 门禁完成。生产 `src/main` 树为 `6440869fc6790135b6218a92e323c2bbb3798ae5`，与原44f6b9d相同；原820个main/test文件逐字节未变。新增设置生命周期回归1项，原生精确要求提高为591/590，唯一历史Skip保留。

| 套件 | Tests | Executed | Passed | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|---:|---:|
| API35 完整原生 |591|590|590|0|0|1|
| Gradle JVM |308|308|308|0|0|0|
| Python辅助 |231|231|231|0|0|0|

唯一Skip仍为 `TrackRecordingServiceStateMachineTest.recording_stopGPS_noop`。117项阶段子集、18项导航和47项GPS/BLE属于完整原生集合，不重复累计。8项外部冷启动、8项事务终止及1项FOLLOWING新进程恢复有实际不同PID收据；正式进程恢复保持PAUSED并要求用户继续。F条件不执行的E专用步骤是预期工作流条件，不是原生测试跳过。

原始Artifact `16574762386 / P08-phase-F-48875038309-1`：255948231 bytes，ZIP SHA-256 `aa0f73e47af6a444633a6ecec810f794b1b7730b5b82c02d9ce2d5bec7b67531`。独立下载原始ZIP并核验大小/摘要、2543成员CRC、安全路径、release-plan源码/F/版本6782/signed=false/publishing=false。逐项读取原始JUnit XML，用该源码原始验证程序独立重放完整门禁通过；原590用例身份和结果与44原Artifact逐项相同，仅新增1项通过。JVM308身份结果完全相同。完整日志、XML和不可变ZIP分片保存在evidence/phase-F-final-rgb565；没有以绿色状态替代原始证据。

`gate.delivery.screenshots` 633个路径全部SHA-256匹配，625种不同内容按页面/主题/明暗/场景生成78联系表，全部实际打开像素审查。另实际打开10张关键原图：两套导航真实横屏/恢复设置/恢复运动、原地图当前位置/过期定位/手动拖动前/重新居中后。完整逐路径登记在visual-approval.json和evidence/phase-F-final-rgb565/selection.json，逐组观察及原图摘要在review/index.json。无阻断视觉问题；缩略联系表疑似边缘裁切已用T15/T16原图排除。首页、历史/详情、BLE/设置、SAF导入预览、路线库/详情/跟随、真实原地图八配色、无地图/范围外/过期/偏离/歧义/重新确认均已检查。滚动页面下折内容不作为裁切；合成地图截图不冒充真实地图。

原地图独立再次核验105834033 bytes、SHA-256 `5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e`，测试后摘要不变。既有独立测试数据Release及固定下载校验有效，测试地图不进入正式APK。

原10/12号阻断及17～26号历史成功/失败报告保持。原始失败ZIP/XML/logcat/PNG均保留，没有删除测试、降低断言或新增Ignore。当前审批仅授权现有android-release固定密钥工作流签署该源码；签名APK、实际P071覆盖升级、124签名截图和公开Pre-release尚待本轮执行，此报告不宣称产品已交付。PR7仍Open/Draft不合并，42保护refs及13历史产品Release/121资产重新核验不变。

真实手机GNSS、BLE射频、OEM后台/手势及真实微信继续 `NEEDS_DEVICE_VALIDATION`。所有模拟器合成定位/心率均按模拟输入报告。
