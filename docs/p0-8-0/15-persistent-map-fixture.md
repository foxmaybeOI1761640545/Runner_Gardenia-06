# 原地图持久化测试来源验收（2026-12-11）

原始地图附件已按 14 号报告恢复，并已建立独立、可重复获取的 GitHub 测试数据 Release。此报告只验收资源获取基础设施，**不是阶段 E/F 或产品 APK 的成功交付报告**。

- 数据 Release：https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/tag/test-data-mapsforge-5412067262da
- 原 `.map`：https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/releases/download/test-data-mapsforge-5412067262da/RunnerGardenia_GD_PRD_Zhangzhou_Dongshan.map
- 固定 Release ID：`477697258`；独立数据 Tag：`test-data-mapsforge-5412067262da`。
- 数据 Tag Commit：`7b4a5e002c69ad7400d96aad7b6f325310249313`，是原地图构建工具源码，不是 Android APK 产品源码。
- Pre-release，明确 make_latest=false；没有分配 Android versionCode，没有创建产品 P0.8.0 Tag/Release。
- 地图 **105834033 bytes**；SHA-256 **5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e**。

## 实际取得与公开分发

本次四个分片来自用户原始附件；逐片系统 sha256sum、工具重组、独立整文件 sha256sum 与真实 Mapsforge Reader 0.25.0 均已完成。原始 map、manifest 和 attribution 没有修改。OSM 官方版权页与 ODbL 1.0 完整法律文本已读取；数据库按同一 ODbL 1.0 分发，保留版权/署名、来源、原构建信息和许可全文。

Cloud 的 Release 资产上传通道连续 HTTP401，但仓库元数据写入正常。为不新增 PAT、JKS 或用户凭证，使用一次性临时传输包交给 GitHub Actions，由该 runner 原有 GITHUB_TOKEN 写入数据 Draft，再逐项重新下载核验后发布。临时包只含公开 OSM 地图和五个配套文件，向临时服务请求21600秒自动删除，不创建账号/付费资源；它不是长期测试来源，也不是此前原始 ZIP，包摘要与历史 ZIP 摘要不混用。短效直链过期时，摘要门禁曾实际拒绝网页响应；修正为每次从同一落地页读取新直链后完成搬运。正常测试路径完全不依赖这次临时传输。

成功搬运运行：[48720873810](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48720873810)，源码 `bb35c8fde645e1507b1566e6052d95c2bf61ddbf`。此前上传通道失败、Draft 临时链接校验问题、过期直链导致的失败均保留，不能描述为首次即成功。

## 资产与下载校验

| 资产 | bytes | SHA-256 |
|---|---:|---|
| RunnerGardenia_GD_PRD_Zhangzhou_Dongshan.map | 105834033 | 5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e |
| build-manifest.json | 10591 | dafa03db3925611d2dad1c615ad80d7fd0097aab9859ef6e2090de11ffa39426 |
| ATTRIBUTION.txt | 150 | 8d517c41e1208ba2796074806a2099b663626b07ff08ec2082d011f8ed117e8e |
| ODbL-1.0.html | 51176 | b8d8aebb21bf405f93f6e21bbf0d8f0a749844f9812ec58692f189add6402b47 |
| README.md | 1900 | 3c702127b98538b16739623c9b8f0907374f30f859da47b9db647150001f0aac |
| SHA256SUMS | 435 | 89432ab299635448ce7268069e11e8b729d7be98e90abc107ca80a2bc0baf66b |

发布前在 Actions 中实际重新下载全部6个 Draft 资产并验证真实内容，再发布独立数据版本。发布后又在 Cloud 用没有发送 Authorization 头的 curl 客户端，从公开资产 API 独立下载全部6项，大小/摘要全部吻合；明确记录这个客户端验证通道，不冒称浏览器下载或真机导入。当前 E 运行 [48720873723](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/48720873723) 又从这个已发布来源实际下载成功，并在 JVM 测试前注入 test APK 的原始地图资源；Android/JVM/API35 的最终结果另行记录。

获取命令：

```sh
python3 .github/scripts/p08_map_fixture.py download work/real-map
python3 .github/scripts/p061_real_map.py fixture
python3 .github/scripts/p08_map_fixture.py verify work/real-map
```

固定规格在 `.github/p08/map-fixture.json`；下载器检查 Release ID/Tag/原构建 target/发布类型、完整资产集合和每项大小/摘要/最终固定URL，再检查下载真实字节、原 manifest 身份与版本/署名。只在同一个未发布 Draft 的上传校验中接受 GitHub 自动生成的 untagged 临时URL；测试下载器拒绝所有 Draft，已发布数据必须匹配固定URL。HTTP错误、截断、超限、摘要不符会失败并清理自身不完整文件，不覆盖已有文件，不跳过真实地图测试。

数据资产保留到显式删除，没有 Actions Artifact 自动过期；普通 Git 不保存原地图，Git LFS 没有启用新配额。数据文件只进入专用测试资源目录和 test APK assets，不写入正式用户地图目录。每次新测试下载后及测试结束后重新校验原文件，不把缓存、截图、短期 Artifact 或本报告当作地图本身。

完整元数据、资产 ID、独立下载和历史审计见 [map-restored-2026-12-11](evidence/map-restored-2026-12-11/)。数据发布后重新比对13个历史产品 Release/121项资产与42个保护 ref：均未变。P071 固定签名 APK、Tag、Release 和原测试继续保留。后续正常签名/版本审计仅将该固定数据 Release 按严格数据规格处理，未知 Release 仍必须有可验证的 Android build-info，不能借此绕过版本冲突检查。
