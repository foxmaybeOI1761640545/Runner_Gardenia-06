# 剩余门禁操作

## 固定输入数据

当前真实 `.map` 已保留并实际测试，不需要重新提供。缺少的是制作它的原始 OSM PBF：

`c2f4fb0e0239219c4b9f02a90355f65c0d2986d7c3c948324acc72000a6f8be3`。

原地图下载/身份见 map-manifest.json。原覆盖 GeoJSON 可从固定提交 `8958de3422e62b6e1ad69e26690754ad8c3d069e` 的 `docs/p0-6-1/map-boundary/target-region.geojson` 取回，SHA-256 为 `c1dcdecec318fadafd854117582f7b603bf4eaf1fa928edf849112ae8a58161e`。

只有找到原 PBF 的现有下载链接或备份，才运行本分支 Actions → P0.9.2 fixed-input map production experiments → Run workflow，填写 pbf_url、pbf_sha256、polygon_url、polygon_sha256。不要填写今天的 PBF 来冒充原数据。输出是独立实验图，不替换用户正式地图。需继续检查六种 writer 变体的生成、道路标签/几何和实际 Reader 结果；该流水线目前未执行，不能预先判为通过。

`tools/routing-lab/build_topology.py` 保存原始 OSM ID、Way ID、全部道路 tags 和几何，并校验固定源 SHA。其真实数据输出的大小/生产耗时/设备导入性能尚未验证；当前全源生成实现并未证明适合手机分发。真实 sidecar 的空间裁取、标签完整性和桥隧连接仍是数据到位后的验收事项，合成 SQLite 测试不能替代。

## 固定签名与原位升级

依用户第11.3节，本次没有 P0.9.2 固定密钥签名批准，release-approval.json/publication-approval.json 均为 false。source-identity.json、构建清单和 APK SHA 可用于审批。不得复用 P0.9.1 的审批，亦不得用调试证书替代正式证书。

明确批准固定密钥签名后，必须对相同经过验证的产品源码构建并核对证书 `E3E7D46BFCB869F5A521A7FBA6FD1BA5790D7DBCAF37F722DDC69D7BB1439A22`。签名不等于授权公开 Release 或合并 PR。使用真实 P0.9.1 正式 APK/数据建立基线后执行 `adb install -r`，不得卸载或清数据。按10-device-test-checklist.md检查全部数据和新位置起点。未签名候选不能直接安装。

## 手机与隐私

诊断包独立安装，先导入同 SHA `.map`。到室外主动点击定位，分别验证 GNSS 冷启动/精度/权限/超时和真实道路吸附。普通导出省略精确坐标；只有主动导出失败案例并确认隐私提示后才包含坐标。若希望重放截图中的具体失败，需在诊断包捕获完整 S/途经点/E 和地图身份；图片中的道路名不够还原精确输入。

所有真机项目仍为 `NEEDS_DEVICE_VALIDATION`。

## 双版本取得后的安装

诊断APK独立包名为com.fox.runner.diagnostic，版本名带-diagnostic。可以在保留正式P0.9.1的情况下安装，并在应用信息核对包名/版本；在诊断应用地图管理中单独导入同SHA的.map。生产数据不会自动复制到诊断应用。初次安装可使用 `adb install RunnerGardenia-P092-diagnostic-debug-certificate.apk` 或手机文件管理器打开该APK。

30-final-delivery.md提供两个独立轻量Actions ZIP：解压后根目录各有一个APK、SHA256SUMS.txt与delivery-origin.json；在解压目录执行 `sha256sum -c SHA256SUMS.txt` 核对。完整原始CI大包中的 `output/p092/`另含两个APK和原始构建清单。候选文件名含candidate-unsigned，当前不可直接安装或覆盖升级。最终证书核对结果和下载地址以30-final-delivery.md/build-manifest.json为准。
