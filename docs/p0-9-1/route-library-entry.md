# 路线库的新建与导入入口

P0.9.0 的实际布局只有底部导入按钮；新建只通过工具栏 item 9 进入规划。原菜单直接 startActivity，未共用 opening 保护。

P0.9.1 在列表下方固定放置 p08_library_create，保留独立的 p08_library_import。新建使用原生主题主要按钮，导入使用原生次要按钮；两者最小高度 48dp、各自完整业务文字与可访问性描述。列表、空状态和后台刷新均不控制这两个按钮的可见性。

按钮及备用工具栏菜单统一调用 openPlanner()，沿用 SINGLE_TOP、opening、p09.fromLibrary 和原 Activity 栈。导入按钮仍只启动原 RouteImportActivity。规划成功保存且来源为路线库时显示本地化成功提示并 finish；原路线库 onStart 重新读取仓库，列表位置恢复逻辑继续保留。

Instrumentation 从 RouteLibraryActivity 实际按钮进入，覆盖空/非空、真实 Activity 和参数、返回、导入、快速两次点击，以及真实地图点击起终点、道路规划、输入名称、保存返回、详情、静态地图和原跟随选择。道路来自校验过的原 105834033 字节地图，不使用直线伪造。

修复前界面证据可在历史源码布局和 P0.9.0 资产中核对；本轮实际新截图及审查在 test-results、evidence 中记录，未取得截图前不宣称视觉通过。
