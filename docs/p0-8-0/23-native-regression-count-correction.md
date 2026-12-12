# 完整原生执行成功与汇总计数修正

2026-12-11，产品尚未交付。d772592310ad61c8a8746f197b5365afc01e0d8e的[运行48830972152 attempt2](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48830972152/attempts/2)完成所有实际测试和外部持久化/进程验证，但最终汇总门禁失败，未接受阶段F。

| 原始套件 | Tests | Executed | Passed | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|---:|---:|
| API35完整原生 | 591 | 590 | 590 | 0 | 0 | 1 |
| JVM | 308 | 308 | 308 | 0 | 0 | 0 |
| Python | 225 | 225 | 225 | 0 | 0 | 0 |

已独立读取原XML；全部590项历史原生用例的classname/name和结果与44f6b9d原始ZIP逐项一致，仅新增P08SettingsReturnLifecycleTest.repeatedChildReturnsAndRecreationKeepCategoryBackAheadOfTaskRoot且实际通过。唯一历史Skip仍为TrackRecordingServiceStateMachineTest.recording_stopGPS_noop，不计通过。117项派生专项及聚焦导航18、GPS/BLE47均不重复累计。设置返回、权限、冷启动8项、数据库/指标/批处理/地图持久化及8+1事务/跟随进程验证步骤均成功；原图测试后摘要及本地独立重新摘要均一致。

最终失败来自p08_full.py仍固定590 Tests/589 Executed，漏同步新增1项回归；错误为Complete original and new Android methods or single historical Skip differ。修正仅将这两个精确要求提高为591/590，并保留精确的唯一历史Skip和全部原检查；没有改产品源码、原测试、断言或Skip，没有删除新增测试。

原Artifact16556081121，254033138 bytes，SHA-256 `3e1f065bbbd723113912aa8a4fc0a96d6947169e6ecc38cee9ac03ac73efeb62`，原始ZIP大小/摘要/CRC/安全路径及9分片重组独立核验，完整原ZIP分片、原XML、JSON、GPX、全部Gradle和工作日志、T16原生logcat保留[evidence/phase-F-revalidation-attempt8](evidence/phase-F-revalidation-attempt8/)。T16本轮全量真实通过；62条方向追踪中flags均为0，实际显示始终竖屏，未重现上一轮方向变化，不将未捕获的原因宣称已证实。

修正后的校验器已在独立副本按同一原始XML/收据重新运行完整门禁，所有后续检查通过，633个规范PNG路径及摘要全部独立匹配。此为LOCAL CORRECTED VALIDATOR REPLAY，**不是新的Android执行、不是CI绿色结论、不是视觉审查、不是签名许可**。原始passed=false完全保留。复核副本显式使用仓库Git对象上下文，避免临时目录错误读取父工作区Git；只作用于本地复核环境。

本地Python225/225再次通过，原有820个主源码和测试文件保持不变。包含精确计数修正的最终源码必须重新完成Actions F、原始证据核验和633图实际视觉审查，再激活既有固定签名工作流。后续仍须真实P071 install-r/数据保留、124张签名PNG审查、工作流Pre-release和独立匿名下载验证成功。两项审批保持未批准，PR7保持Open/Draft，不合并。真实GNSS/BLE射频/OEM后台仍NEEDS_DEVICE_VALIDATION。
