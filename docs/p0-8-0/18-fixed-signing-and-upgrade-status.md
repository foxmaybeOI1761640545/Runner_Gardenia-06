# 固定签名与覆盖升级执行状态

2026-12-11，产品尚未交付。源码44f6b9d52cc21166731b7ad9822321556ac248cd；签名审批226522393d44011cdd6445c2afdfb796d32e7067；[签名运行48784798984](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48784798984)。

既有android-release原固定密钥构建、apksigner、zipalign、R8与资源优化、Manifest/离线及四个路线组件审计通过。候选APK3350432 bytes，SHA-256 eed7ccc4f0d3960383084c65f7bbbc9e5e68a785bcb97fc69f91fd160310cf48，证书SHA-256 E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22，com.fox.runner /v0.1.0-p0.8.0 /6782。独立下载候选Artifact16522601667并核对1895061 bytes/ZIP SHA-256 446c52d67fc91ec9474f9001f2164124a1c0d78844e65a1f58112461aab207c2及CRC，再用独立密码学实现验证APK v2签名和整包内容摘要、签名证书公钥与证书摘要、ZIP未压缩项对齐及无.map/.jks；未安装本地Android SDK。候选不等于最终发布资格。

首轮实际P071 APK install-r升级前后收据已独立复核：6781→6782，schema43，1条历史/1个原GPS点/2个原始HR样本的完整行摘要、全部偏好文件及指定8项配置、地图索引/选择、105834033-byte原地图SHA/inode/UID全部一致。测试使用隔离API35 AOSP模拟器的既有基线合成数据，不冒充真实用户手机数据。

首轮整体运行失败，不计完整通过：原p071_runtime GPX导出观察器find抓到了原子提交前的.pending目录，随后目录提升为batch，adb pull旧路径报不存在。产品导出本身的原子提升逻辑和原测试断言未改。原始失败日志、ZIP、PNG、前后JSON与摘要见[evidence/signed-attempt1](evidence/signed-attempt1/)。原报告Artifact16523731325，5553614 bytes，SHA-256 6a428dcda28bfda836a41c14049df5e77d182660413cbb6c6deed18a12ee72bb。

已触发同一运行的signed任务重试，复用原不可变候选APK，不重建/重签，不改变源码或跳过测试，也不重复590项已接受F回归。当前完整签名运行、124图审查与publication-approval仍待完成，未创建产品Tag/Release。此记录会在实际完成后更新。

真实GNSS、BLE射频、OEM后台/返回手势和真实微信接收保持NEEDS_DEVICE_VALIDATION。

## 第二轮失败及新源码重新验收

第二轮旧88项页面、11项地图采集和GPX1.1已实际执行；新P08路线脚本在首个主题标题等待中失败，实际XML/PNG可见该标题，根因是Python空Element真值错误。没有生成完整正式Artifact或接受124图。最小观察器修复及新完整F要求见19号报告，原失败证据保留；不得将此旧候选直接发布。
