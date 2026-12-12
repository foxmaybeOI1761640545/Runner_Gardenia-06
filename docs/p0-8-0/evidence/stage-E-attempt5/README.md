# 阶段 E 实际 API35 首轮真实地图验收失败（保留）

源码 `bb35c8fde645e1507b1566e6052d95c2bf61ddbf`，运行 [48720873723](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48720873723)。完整下载及原始 ZIP 身份见 attempt.json；ZIP 保存原始 Gradle 日志、JUnit XML 与105张原生 PNG，未包含 map/APK/密钥。

实际结果：Python199/199；JVM308/308；API35 Tests83、Executed83、Passed73、Failures10、Errors0、Skipped0。原有73项通过；新增真实地图测试有9项在最终 JSON 证据写入时触发 API35 的 Files.writeString NoSuchMethodError，另1项重新居中断言失败。实际定位样本未设置速度，被原有静止过滤器锚定在旧坐标；不能删除该过滤器或降低精确坐标断言。进程终止测试未执行，视觉验收未通过。

后续修复：JSON 使用 API35 支持的 UTF-8 字节写入；移动场景明确提供速度，并等待共享现有 GPS 预览实际消费新坐标后点击重新居中。补充日期变更线/投影边界、交叉及环线歧义、GPS 丢失后三点重确认原生场景。首页明确显示歧义和重新确认状态。这些修改必须在新源码上重新执行全部86项；本失败记录不能转写为成功。
