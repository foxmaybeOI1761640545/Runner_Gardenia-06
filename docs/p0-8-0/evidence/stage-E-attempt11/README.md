# 阶段 E attempt11：构建工具依赖服务限流

Gradle clean配置阶段从Maven Central获取BouncyCastle BOM等构建工具依赖遇HTTP429。未进入Android/JVM测试；不能算测试通过。此时清理在地图下载前，因此最后地图校验文件缺失是前置失败的结果，不代表持久化夹具丢失。保留原始日志和失败ZIP。正常等待后重试；允许持久化Gradle依赖缓存，但所有验证Gradle调用禁用build cache，不复用测试执行结果。未更换依赖版本、删除测试、削弱断言或添加Ignore。
