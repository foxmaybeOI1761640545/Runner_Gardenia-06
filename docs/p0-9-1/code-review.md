# P0.9.1 代码审查记录

本轮审查源码 `982b2afc37b01d98be4808d42e6841f33bbc5bae`；完整PR #10 diff基于P0.9.0集成提交`fb04f33c02095aa0467c5feee5164635f4c14f2e`。产品树`815670d6ab0a5c231f3f84c21faebb72b3493730`，全部src树`b26791a474889cecb6bc981219e9b11e7675cec5`。唯一产品依据为Runner Gardenia自己的源码、P090原APK和原生测试证据。审查为用户明确委托的Agent技术审查，`independentHumanReview=false`；源码与实际签名产物批准分别记录。

## 入口、保存及原业务

路线库固定显示原生「新建路线」主按钮及独立「导入 GPX 路线」次按钮。两者不受列表加载、空状态或列表内容的可见性控制；48dp最小高度、资源化可访问性描述及固定底部操作区域保留。创建按钮与备用Toolbar item9共用`openPlanner()`，同步`opening`保护；原`p09.fromLibrary`、SINGLE_TOP、返回栈、列表滚动状态及onStart刷新继续复用。导入仍启动原RouteImportActivity。

保存沿用原RouteRepository原子保存；从路线库进入的规划在保存完成后finish回原库。新建路线不会自动选择跟随，不创建Workout、不申请新权限、不启动GPS或TrackRecordingService、不改变BLE连接。后续用户显式选择、开始/暂停/结束仍由原RouteFollowController处理。

## 本地化和数据边界

76对默认英文/values-zh资源覆盖标题、操作菜单、排序/插入/替换/删除确认、坐标错误、POI索引/取消、道路状态/分段/吸附、资源限制、保存及P09详情。PlannerMessages在Android展示层把稳定Reason及点位序号转换为资源；不将原算法英文异常直接作为界面提示。NO_MAP、CORRUPT_MAP、OUTSIDE_MAP、NO_ROADS、SNAP_FAILED、DISCONNECTED、RE982b2afc37b01d98be4808d42e6841f33bbc5bae_LIMIT、CANCELLED全部保留。纯算法层不引入Android Context。

详情仅对metadata.planner=p09生成本地化说明/类型；用户路线名、真实POI名、坐标和GPX导入原描述保持原值。PlannerRoutes及持久化格式与P090逐字节一致，未把翻译写回既有数据。

## 生命周期、布局和道路保护

原worker、generation/searchGeneration、取消、资源预算和SavedStateHandle恢复保持原有机制。地图管理返回重新加载原选中地图，保留草稿和视口；缺失/损坏地图显示当前语言提示并提供原地图管理入口，失败不构造直线结果。

竖屏使用原生滚动规划面板；输入改为可换行且关闭横向滚动，选点Spinner使用多行原生行。横屏规划采用左地图/右滚动面板、详情将原操作纳入滚动容器；横屏库底部两入口并排、空提示可滚动。保留地图高度大于160dp和可读空状态视口的原生断言。具体像素结果只在实际查看对应Run原图后写入该Run审查文件。

[本轮15个关键文件逐字节核对](evidence/release-redo/source-protection-982b2afc.json)覆盖Mapsforge0.25.0依赖、Manifest、道路/桥隧/层/A*/步行策略、实际Way提取、原子仓库、schema43、GPS/BLE/记录/GPX及跟随。20途经点、120000节点、240000边、20秒、150米、POI90秒/100结果等原限制未放宽。p091_preserve.py拒绝允许清单外的产品变更及任何P090工作流/历史发布证据变更。

## 真实失败与最小修复

原始失败XML、日志、PNG和取消记录保留；失败不计通过。入口Instrumentation显式指定RouteLibraryActivity泛型；地图测试等待实际回调及真实连通道路段；横屏点击实际可见名称。原P09所有测试断言保留，仅适配资源标签及新增删除确认。原P071T10只在两个既有等待谓词中防止Activity根重建时空指针，完整assert/action/deadline保持，负例拒绝删断言和放宽超时。原生地图点击在实际绘制/缓存/布局/焦点就绪后注入一对真实事件，不重试整测试或用直接选点冒充点击。

签名Run49140366399最终规划失败：旧多行MOVE_END/删除留下尾部，且重放坐标未绑定已验证道路。05e9增加原生Ctrl+A/Delete、完整输入回读，并让签名重放使用同源码真实入口E2E已成功的起终点及途经点；原地图点击保留，追加编辑器三点精确等值/道路点数、距离及两段断言。

05e9签名Run49150873395因审核发现并实际复现Python f6与原Java坐标标签的半位舍入差异而主动取消，无正式候选或发布。当前982b只修正QA显示匹配为Decimal HALF_UP，新增实际执行未改动项目PlannerDraft.Stop.coordinates的正负/近零边界回归；精确原始坐标、三个原生标签匹配及全部道路限制/断言保留。全部src字节与05e9相同，仍为当前源码重新执行完整回归，而非借用旧绿灯。

## 发布边界

错误原审批13a11/run49108472678已撤回，其UNACCEPTED资产永不接受；两次后续失败/取消产物也隔离。未通过原始Artifact源码/Run/整ZIP哈希及XML重算、68张实际PNG审查的源码不得签名。只使用原protected android-release固定密钥，临时JKS在RUNNER_TEMP且所有结果清理。签名APK必须通过实际P0906784→6785 install-r、原始DB/私有文件比对、原生35PNG和新旧路线验收，随后另行实际审查和发布批准；正式产物不重建重签。

正常合并PR10至原P08目标后逐树核对，独立新Tag/Draft上传校验再公开Pre-release、make_latest=false，并由全新环境匿名下载核验。P081 Latest Stable及所有历史Tag/Release资产保持不变。真实GNSS、BLE、OEM、户外手势和长期稳定性始终NEEDS_DEVICE_VALIDATION。

精确Run、原始Artifact身份、测试和像素结论、实际APK/升级/合并/公开结果统一见[交付报告](30-final-delivery.md)；原始报告内的PENDING字段保留其生成时语义，不篡改原收据。


最终落地：完整Run49152138329及原始XML/真实地图/68图通过；固定签名与实际P090 install-r Run49158848771、实际APK字节/35图审查通过；正常PR10合并bb26095e逐树相同；独立发布/全新匿名验证Run49161992739及额外Cloud匿名下载通过。正式APK SHA-256为65c018a8ff4a5aa44283b50292f4d2c5e455b454945bee2d8062b897b3d59a0a。所有旧无效候选排除。遗留P08字节锁在任何测试前拒绝本轮两个原断言不变的等待保护，原日志保留而不计通过；硬件限制及完整身份见最终报告。
