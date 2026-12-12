# 阶段 E attempt7：实际 Release 编译门禁失败（保留）

身份、下载后独立 ZIP 摘要见 attempt.json。Android Release 构建实际失败于 AGP validateSigningReproducibleRelease：Keystore file not set。没有读取/申请签名Secrets、没有生成JKS、没有签名或发布。原生测试未开始，执行数0，不能沿用attempt6成功计数。

修复：显式 p08UnsignedCheck=true 只在未提供任何环境/系统属性签名输入时将该检查构建的 signingConfig 置空，真正生成可分析的unsigned APK；检查器强制签名验证不得成功、publishable=false。默认正式Release仍使用原signingConfigs.release，未降低证书/签名门禁，也不使用临时签名。

同时审查发现独立 Release Manifest 使用 application replace 清单，却漏列 RouteImport/RouteLibrary/RouteDetail/RouteMap 四个P08页面，Debug测试无法发现该发布缺陷。补为四个exported=false的私有Activity，严格离线组件门禁要求这些页面全部存在，其余原组件/权限不变；后续实际优化构建和签名版运行必须重新验证。

已知同样缺少unsigned配置的b3b1441运行48726770692作为已知无效候选取消，避免重复必败构建；没有测试通过记录。所有最新候选必要原生测试仍须完整重跑，不能把取消/未开始视为通过。
