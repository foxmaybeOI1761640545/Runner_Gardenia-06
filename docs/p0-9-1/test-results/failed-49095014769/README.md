# 原始失败记录：49095014769 / fa9fd9b1

JVM 382/382、Python 269/269 实际通过；Lint 0 Error、1212 Warning、191 Hint。API35 专项18执行、16通过、2失败、0错误、0跳过。完整回归没有运行，不计为通过。

- createPlanSaveReturnAndReopenFromLibrary：原地图节点周围像素点击产生微小坐标变化，实际吸附到不连通道路，正确返回 DISCONNECTED；保留算法及失败断言，测试改点选已知连通道路段内部、高缩放地图真实点击。
- eightThemeLibraryActionsAndLargeChineseSmallScreens：横屏大字体路线行高403px、可见高度不足90%，Espresso拒绝点击整行；改为真实可见路线名称的坐标点击，详情和全部原操作仍继续验证。
- 实际英文截图证实原 singleLine=false 未抵消 inputType=text 的水平滚动，输入框提示仍截断；改为原生 textMultiLine、禁用水平滚动并重新验收。
- 保存截图撞上系统成功Toast，响应式截图等待Toast正常退场，不移除成功提示。

原始 XML、日志与 PNG 原封保留于 delivery/p0-9-1-ci-evidence 的 runs/49095014769-1/evidence.zip，SHA-256 de80d394d704d5cb3cc416ab5ddcd7f5dd1ae31ba63be09cdca9dd3d89194682；249份原始文件哈希已独立验证。此前失败同样保留。
