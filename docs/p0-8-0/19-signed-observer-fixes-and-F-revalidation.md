# 签名原生观察器修复与F重新验收

2026-12-11，产品尚未交付。原44f6b9d的590/589 API35、308 JVM、221 Python及633图验收作为真实历史成功保留；签名运行48784798984两次整体失败，没有正式Artifact、产品Tag或Release。旧源审批快照、全部失败ZIP/日志/XML/PNG保留于signed-attempt1、signed-attempt2，未把局部成功转写为整体成功。

第二次运行中旧88项原生页面和11项地图截图采集已执行，首轮GPX观察竞态未再次触发，GPX1.1实际校验通过；新增P08路线场景在第一步主题选择即失败，25项没有完成，不能接受124图签名验收。第二次原始Artifact16526322150，16564195 bytes，SHA-256 4d2256aa842236224f4e5988f9b3d93bfc0dcb45586c09e0e0c90961298f0b7a，大小、摘要及ZIP CRC独立复核通过。

失败原PNG和两个原生XML都明确显示Theme and appearance，焦点为P0SettingsActivity。真正根因是新p08_signed_routes的wait以`if value`判断匹配对象，而无子节点的ElementTree.Element为假，因此标题和GPX复选框即使存在也会必然超时。最小修复把等待器提至可验证的模块函数，并明确接受实际Element对象；False/None仍等待，超时仍失败。没有删除断言、Ignore或跳过原生场景，没有以增加超时掩盖问题。

同时修复首轮真实观察竞态：GPX导出先写.pending-*，fsync后原子提升至batch-*；原观察器可在提升前抓到临时文件，随后pull旧路径失败。现在只接受实际batch-*已发布文件；多份已发布GPX仍保持多份，原唯一性/1个GPS点/2个原HR样本及GPX1.1校验原样保留，不降低断言。

新增4项辅助回归覆盖叶节点、None/False重试、真实超时及pending排除/多文件歧义；本地完整Python225/225通过，Failures0/Errors0/Skipped0。此结果仅是本地辅助验证，不冒充新的Android或Actions通过。原有测试文件和src/main、GPS/BLE/TrackRecordingService、schema43及导航代码未改，产品树仍6440869fc6790135b6218a92e323c2bbb3798ae5。

由于验收脚本变更，撤回当前签名审批，保留旧源接受记录，提交后重新执行完整F：Debug、优化Release检查、Lint、JVM、Python、API35完整590/589/唯一历史Skip以及外部进程/地图/分享等全部原门禁。新原始Artifact、XML、日志、633图须重新核验、实际审查后才能再次固定签名。旧已签名候选APK保留历史摘要，不冒充新源码最终产品；不手工Tag/上传/发布，不绕开现有审批工作流。
