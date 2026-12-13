# 路线库的新建与导入入口

P0.9.0 的实际布局只有底部导入按钮；新建只通过工具栏 item 9 进入规划。原菜单直接 startActivity，未共用 opening 保护。

P0.9.1 在列表下方固定放置 p08_library_create，保留独立的 p08_library_import。新建使用原生主题主要按钮，导入使用原生次要按钮；两者最小高度 48dp、各自完整业务文字与可访问性描述。列表、空状态和后台刷新均不控制这两个按钮的可见性。

按钮及备用工具栏菜单统一调用 openPlanner()，沿用 SINGLE_TOP、opening、p09.fromLibrary 和原 Activity 栈。导入按钮仍只启动原 RouteImportActivity。规划成功保存且来源为路线库时显示本地化成功提示并 finish；原路线库 onStart 重新读取仓库，列表位置恢复逻辑继续保留。

Instrumentation 从 RouteLibraryActivity 实际按钮进入，覆盖空/非空、真实 Activity 和参数、返回、导入、快速两次点击，以及真实地图点击起终点、道路规划、输入名称、保存返回、详情、静态地图和原跟随选择。道路来自校验过的原 105834033 字节地图，不使用直线伪造。

修复前依据为[实际P0.9.0布局](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/blob/57bcab439ae46e302ab4b3dd2798b4b500055529/src/main/res/layout/p08_route_library.xml)及同提交RouteLibraryActivity：原布局底部仅p08_library_import，新建只在menu item 9。本轮修复后的实际原生图见evidence/final-ui，全部68图及逐张技术审查见evidence/final-visual-review.json；原始报告见test-results。

## 实际验收发现的响应式修复

大中文字体和横屏的原始失败截图保留在证据分支。路线库空状态改用可滚动区域，避免短屏完全挤掉创建/导入说明。备用菜单放入 overflow，为页面标题留空间。规划横屏使用原生左右分栏：左侧地图、右侧滚动控件，避免原上下布局仅剩约100dp地图导致整条路线缩放失去可读性；竖屏继续沿用原布局。路线详情新增横屏布局，将全部原操作放进原滚动容器，保证短屏可以逐项访问，未修改任何跟随命令。

测试实际点击可见路线名称进入详情，保留完整路线行及其可滚动元数据；并要求横屏地图可见高度大于160dp。保存截图等待系统成功提示自然退出后采集，不删除成功提示。是否最终通过以确切候选的原始报告和像素审查为准。

当前重新验收见 [7cb原生图](evidence/release-redo/ui-7cb5d338/) 和 [68图审查](evidence/release-redo/visual-review-7cb5d338.json)，原ad3图保留为历史。真正P090修复前原生图与来源记录已补入 [p090-before-ui](evidence/release-redo/p090-before-ui/)。横屏库新增并排底部操作，避免系统48dp导航栏下空状态说明被挤压；横屏规划工具栏为56dp，原大于160dp地图断言未放宽。

最新精确源码05e9cd5f的68图实际审查见[evidence/release-redo/visual-review-05e9cd5f.json](evidence/release-redo/visual-review-05e9cd5f.json)，完整Run49142724535原生入口案例包含地图点击以及精确坐标替换/途经点，再保存返回和重开；187个真实道路点、约5145米、2段。旧ad3/7cb证据保留为历史，不代替本候选。
