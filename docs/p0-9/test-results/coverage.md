# P0.9 原始用例索引

精确产品/测试源码：`57bcab439ae46e302ab4b3dd2798b4b500055529`；完整运行：[run 49052692010](https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/49052692010)。本表从完整原始JUnit XML逐项读取并校验，不使用专项重复结果。完整汇总见同目录对应结果收据；全部旧343项JVM、600项API35测试在完整运行内保留，旧Skip单独披露。

| 要求 | 直接相关测试与证据 |
|---|---|
| 节点/跨Way连接与去重 | sharedVerticesConnectAcrossWays、duplicateAndReverseTileRoadsAreDeduplicated |
| 桥隧、不同高度层及视觉交叉 | visualCrossingWithoutSharedVertexDoesNotJoin、bridgeInteriorDoesNotJoinSurfaceEvenSameEncodedLayer、tunnelInteriorDoesNotJoinSurface、differentLayerCoincidenceDoesNotJoin |
| A*最短道路、权重、通行限制 | shortestDistanceUsesShortcut、roadWeightsPreferPedestrianCorridor、privateNoAndFootNoAreExcluded及单行/foot相关用例 |
| 起终点线段吸附及失败索引 | sameSegmentSnapsUsePartialRoadNotEndpointDetour、startOutsideSnapRadiusNamesPoint、endOutsideSnapRadiusNamesPoint |
| 20途经点、顺序/替换/插入/移动/删除及存储 | twentyWaypointsAreSupported、orderedWaypointsCauseFullBacktracking、draftAddDeleteMoveAndReplacePreserveOrder、twentyViaOrderReplacementDeletionAndUiReorder |
| 不可达/无道路/边界/资源/取消 | disconnectedViaNamesFailingLeg、noRoadsNeverProduceStraightLine、nodeAndSegmentCapsFailExplicitly、elapsedBudgetFailsClosed、realMapBoundsAndTileBudgetFailExplicitly |
| 真实105MB地图道路 | actualWaysFormContinuousNonStraightRoadPath、realRoadGraphAndMultiLegRouteRenderWithoutRecording及real-map-route-receipt.json |
| 离线真实POI/坐标/无匹配 | actualNamedPoiSearchAndNoMatchAreHonest、coordinateInputAndActualOfflinePoiSearch、noMatchingOfflinePoiDoesNotChangeStops及整图索引收据 |
| 单击/长按与拖动/双击/双指冲突 | tapAndLongPressSelectStartEndAndVia、dragAndPinchDoNotCreateSelections |
| 保存、详情、原路线库及跟随几何 | plannedRouteUsesExistingRepositoryAndFollowGeometry、saveReopenLibraryDetailAndExistingFollowGeometry；实际签名APK另有独立升级/跟随收据 |
| 缺失/损坏地图、生命周期/主线程和运动隔离 | missingAndCorruptMapKeepStopsAndNoFakeRoute、cancellationRotationAndBoundsFailureDoNotBlockMainThread、activeWorkoutKeepsItsGpsOwnerAndHistoryDuringPlanning |
| 四主题八模式32截图 | eightThemeRealMapScreenshotsAndSavedDetails；16份实际地图帧收据；实际像素审查独立记录 |
| 签名升级菜单大小写 | Python P09ExecutionTests.test_android_action_menu_title_uppercase_and_accessibility_label；实际签名升级必须另外完整通过 |

核心构造图单测用于验证算法及限制语义；真实地图集成使用原105MB地图，不用构造数据替代。原图缺少foot标签，单测通过不表示已恢复现实世界的完整通行权限。API35均为模拟器，真实GNSS/BLE/OEM/户外验收仍为NEEDS_DEVICE_VALIDATION。

| 范围 | 原始新增用例 | 本次结果 | 原始XML路径 |
|---|---|---|---|
| JVM | `RoadGraphTest.startOutsideSnapRadiusNamesPoint` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.motorwayAndTrunkAndConstructionAreExcluded` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.orderedWaypointsCauseFullBacktracking` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.nodeAndSegmentCapsFailExplicitly` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.roadWeightsPreferPedestrianCorridor` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.elapsedBudgetFailsClosed` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.duplicateAndReverseTileRoadsAreDeduplicated` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.strictCoordinatesDoNotCreateFakePlaces` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.disconnectedViaNamesFailingLeg` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.explicitDirectionalFootRestrictionsAreRespected` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.noRoadsNeverProduceStraightLine` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.plannedRouteUsesExistingRepositoryAndFollowGeometry` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.tunnelInteriorDoesNotJoinSurface` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.draftAddDeleteMoveAndReplacePreserveOrder` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.reversedUndirectedRoadIsTraversable` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.sameSegmentSnapsUsePartialRoadNotEndpointDetour` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.nonBooleanBridgeAndTunnelTypesKeepGradeSeparation` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.explicitPedestrianOnewayIsRespected` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.cancellationIsNotNoRoute` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.uncertainConditionalAccessFailsClosed` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.endOutsideSnapRadiusNamesPoint` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.explicitFootPermissionOverridesGeneralAccess` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.duplicateStopsDoNotInventDistance` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.reversePedestrianOnewayIsRespected` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.bridgeInteriorDoesNotJoinSurfaceEvenSameEncodedLayer` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.cyclewayRequiresExplicitFootAccess` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.bridgeTerminalOnSameLayerJoinsExplicitSharedVertex` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.excessiveWaypointsFailBeforeSearch` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.visualCrossingWithoutSharedVertexDoesNotJoin` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.pedestrianIgnoresMotorVehicleOneway` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.shortestDistanceUsesShortcut` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.sharedVerticesConnectAcrossWays` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.privateNoAndFootNoAreExcluded` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.distanceIsGeodesic` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.twentyWaypointsAreSupported` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RoadGraphTest.differentLayerCoincidenceDoesNotJoin` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RoadGraphTest.xml` |
| JVM | `RealMapRoutingTest.actualNamedPoiSearchAndNoMatchAreHonest` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RealMapRoutingTest.xml` |
| JVM | `RealMapRoutingTest.realMapBoundsAndTileBudgetFailExplicitly` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RealMapRoutingTest.xml` |
| JVM | `RealMapRoutingTest.actualWaysFormContinuousNonStraightRoadPath` | Passed | `build/test-results/testReproducibleDebugUnitTest/TEST-de.dennisguse.opentracks.p0.routes.planner.RealMapRoutingTest.xml` |
| API35 | `P09PlannerUiTest.realRoadGraphAndMultiLegRouteRenderWithoutRecording` | Passed | `build/outputs/androidTest-results/managedDevice/debug/flavors/reproducible/mediumPhone/TEST-mediumPhone.xml` |
| API35 | `P09PlannerUiTest.dragAndPinchDoNotCreateSelections` | Passed | `build/outputs/androidTest-results/managedDevice/debug/flavors/reproducible/mediumPhone/TEST-mediumPhone.xml` |
| API35 | `P09PlannerUiTest.cancellationRotationAndBoundsFailureDoNotBlockMainThread` | Passed | `build/outputs/androidTest-results/managedDevice/debug/flavors/reproducible/mediumPhone/TEST-mediumPhone.xml` |
| API35 | `P09PlannerUiTest.twentyViaOrderReplacementDeletionAndUiReorder` | Passed | `build/outputs/androidTest-results/managedDevice/debug/flavors/reproducible/mediumPhone/TEST-mediumPhone.xml` |
| API35 | `P09PlannerUiTest.eightThemeRealMapScreenshotsAndSavedDetails` | Passed | `build/outputs/androidTest-results/managedDevice/debug/flavors/reproducible/mediumPhone/TEST-mediumPhone.xml` |
| API35 | `P09PlannerUiTest.coordinateInputAndActualOfflinePoiSearch` | Passed | `build/outputs/androidTest-results/managedDevice/debug/flavors/reproducible/mediumPhone/TEST-mediumPhone.xml` |
| API35 | `P09PlannerUiTest.missingAndCorruptMapKeepStopsAndNoFakeRoute` | Passed | `build/outputs/androidTest-results/managedDevice/debug/flavors/reproducible/mediumPhone/TEST-mediumPhone.xml` |
| API35 | `P09PlannerUiTest.activeWorkoutKeepsItsGpsOwnerAndHistoryDuringPlanning` | Passed | `build/outputs/androidTest-results/managedDevice/debug/flavors/reproducible/mediumPhone/TEST-mediumPhone.xml` |
| API35 | `P09PlannerUiTest.saveReopenLibraryDetailAndExistingFollowGeometry` | Passed | `build/outputs/androidTest-results/managedDevice/debug/flavors/reproducible/mediumPhone/TEST-mediumPhone.xml` |
| API35 | `P09PlannerUiTest.noMatchingOfflinePoiDoesNotChangeStops` | Passed | `build/outputs/androidTest-results/managedDevice/debug/flavors/reproducible/mediumPhone/TEST-mediumPhone.xml` |
| API35 | `P09PlannerUiTest.tapAndLongPressSelectStartEndAndVia` | Passed | `build/outputs/androidTest-results/managedDevice/debug/flavors/reproducible/mediumPhone/TEST-mediumPhone.xml` |
