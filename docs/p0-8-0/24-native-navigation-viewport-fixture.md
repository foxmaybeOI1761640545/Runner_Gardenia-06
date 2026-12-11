# 导航专项的测试视口隔离

2026-12-11，产品尚未交付。c13c6b3194d0715bbe5d33cb2fb0902cc97088f9的[运行48847136837](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48847136837)在导航前置18项中17通过、1失败，0 Errors、0 Skipped，完整591项尚未执行。失败仍为原T16第184行暂停按钮的90%可见点击约束；计数提高591/590的修正保持不变。

原生时序记录显示02:36:41.119 user_rotation=0、auto=0、display=0；.583创建首页时user_rotation已变1，应用requestedOrientation=-1；.832实际display变1、Activity配置变横屏。全部观测UiAutomation flags=0，未发生所怀疑的flags切换；后续系统设置写入的发起者尚未确定，不宣称已定位具体系统调用。仅在用例开始写竖屏系统基线不能隔离后续环境设置变化。原产品代码没有请求横屏，原测试自身也没有把T16定义为横屏滚动场景。

修正仅位于此前新增的P08SettingsReturnRunner：普通P071导航用例的四个根Activity使用固定竖屏测试视口；在创建和恢复时应用该测试请求，跨Activity重建保留首次原请求，结束后恢复仍存活实例原方向请求并清空测试记录。T14_actualRotationRetainsSelectedRoot完整保留原OS真实旋转，不应用固定视口，照常执行原配置变化断言。其余测试、专用Runner和正式APK均不应用此夹具。

全部原有820个主源码及测试文件仍逐字节一致，生产主树6440869fc6790135b6218a92e323c2bbb3798ae5不变。没有改原导航用例、90%可见约束、点击方式、原Skip、GPS/BLE/服务/数据库，没有通过滚动或直接调用按钮命令代替原点击断言，也没有增加@Test、Ignore或测试内重试。完整原生要求仍591 Tests/590 Executed/唯一历史Skip，Python仍225。

原Artifact16555679896，5129714 bytes，SHA-256 `f8d22ab193d34b55bf8cf1082a101aab067ed6aab57903bf1432024fbfe18fa7`，大小/摘要/CRC和安全路径独立核验通过；原ZIP、XML、JSON、逐例logcat、Gradle/完整工作日志及本地Python225/225保留[evidence/phase-F-revalidation-attempt9](evidence/phase-F-revalidation-attempt9/)。

测试夹具的Android效果尚待新源码的导航18项和完整F实际验证，不能先批准。后续必须完成新原始证据核验、633张实际像素审查、既有固定签名、真实P071 install-r无损保留、124张签名图审查、工作流Pre-release和独立匿名下载复验，全部成功后才可交付。原10/12/17及全部失败记录保留；PR7仍Open/Draft、不合并，两个审批未批准。真实手机GNSS/BLE射频/OEM后台仍NEEDS_DEVICE_VALIDATION。
