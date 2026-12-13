# P0.8.0 阶段 F 发布门禁状态（2026-12-11）

**NOT_ENTERED / BLOCKED_BY_PHASE_E**。此文件是交付门禁状态记录，不是成功交付报告。E 原始地图附件被执行器 32 MiB 传输限制阻挡，尚未完成实际字节校验和可持续获取；此外 E 候选存在需要补齐的当前位置入口与真实地图测试/截图差距，详见 [12](12-phase-E-recovery-blocked.md)。

| 门禁 | 当前事实 |
|---|---|
| 原始地图 105834033 bytes / 固定摘要 | 未读取原地图，未通过 |
| manifest / attribution | 已原样恢复并记录自身摘要；完整来源链未通过 |
| 持久化夹具来源 / Actions 重复下载 | 尚未建立；只提出独立测试数据 Release 方案 |
| E Debug/Release/Lint/JVM/API35 | 本轮未执行 |
| E 跟随/进程重启/全部原生截图审查 | 本轮未执行，截图 0 |
| F 全量 Python/JVM/原生/API35/GPX1.1/权限/离线回归 | 未进入 |
| 原固定 Secrets 签名 | 未访问或验证，不创建新 JKS |
| APK 身份 / SHA-256 / apksigner / alignment | 无本轮 APK，未执行 |
| P071 正式 APK install -r 升级 | 未执行；无卸载、无清数据 |
| GPS/原始心率/schema43/偏好/旧地图/路线保留 | 本轮升级未验证 |
| P08 Tag / Pre-release / 非 Latest | 未创建 |
| 匿名 APK 下载及再次验证 | 无 P08 资产，未执行 |

版本 `v0.1.0-p0.8.0 / 6782` 仍为本分支唯一预留；产品源码候选仍为 `274b3b4cedf9955a7c8e5c1892f406fa2e6a53b9`。本报告提交不是新 APK 源码，未产生最终产品/Tag/APK摘要。PR #7 继续 Draft，不自动合并。所有历史分支、Tag、Release 和资产保留。

E 全部门禁实际通过后，按用户本轮已授予的授权自动继续 F：对最终源码执行完整回归，原 Environment 固定签名，实测 P071→P08 覆盖升级和数据保留，通过后创建独立 Pre-release 并独立匿名下载核对。任何必需门禁失败继续阻断发布，不能以本状态报告或历史成功代替。

真实手机 GNSS、BLE 射频、OEM 返回手势/后台策略仍需 NEEDS_DEVICE_VALIDATION，不把模拟器合成数据写成真机结果。
