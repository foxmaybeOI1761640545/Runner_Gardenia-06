# 道路修复与尚未解决的问题

已实现并单测：OSM共享节点连接桥梁入口/出口、隧道入口/出口；不同OSM ID同坐标不连接；桥梁跨越地面道路保持隔离；同ID跨块去重；冲突ID坐标失败关闭；第二候选可发现合法道路；所有候选仍受150米限制和步行方向约束。

sidecar生成器：tools/routing-lab/build_topology.py，需要pyosmium和固定PBF；先校验PBF SHA，再建立nodes、ways、way_nodes、metadata，保留所有道路标签和ID，并关联.map SHA。输出清单记录整个数据库SHA、源PBF、地图和计数。生成不覆盖已有文件。

应用规划菜单可以导入匹配sidecar：私有临时拷贝→大小限制→integrity_check/foreign_key_check→地图SHA→原子替换，随后请求中核对checksum。现有地图显示仍用Mapsforge。

未解决：原PBF不可用，未给现有.map交付真实sidecar。几何fallback仍无法证明同坐标是同OSM节点；不得把这一信息丢失说成已修复所有桥隧断连。候选选择只解决已读到且合法的几何之间的吸附，不会凭空增加道路或放宽通行限制。

补充生产器检查：pyosmium4.2.0实际运行4项合成PBF测试，全部通过。验证64位OSM ID/共享节点/同坐标不同ID、全部步行与桥隧方向标签、SHA关联、拒绝错误源SHA及拒绝覆盖已有输出。原XML和驱动在evidence/synthetic-producer。输入为明确的7节点/4道路合成PBF和假地图身份文件，不是原真实PBF、真实地图生产或手机sidecar验收。
