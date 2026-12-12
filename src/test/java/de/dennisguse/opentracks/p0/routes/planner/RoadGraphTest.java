package de.dennisguse.opentracks.p0.routes.planner;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;
import java.nio.file.*;
import de.dennisguse.opentracks.p0.routes.*;
import de.dennisguse.opentracks.p0.routes.planner.RoadGraph.*;

public class RoadGraphTest {
    private static Geo p(double x,double y){return new Geo(y*.001,x*.001);}
    private static final Geo A=p(0,0),B=p(1,0),C=p(1,1),D=p(2,1);
    private static Budget budget(){return new Budget(Limits.DEFAULT);}
    private static Road road(Geo... points){return new Road(List.of(points),Map.of("highway","footway"),0);}
    private static RoadGraph graph(Road... roads)throws Exception{var b=new RoadGraph.Builder(budget());for(var r:roads)b.add(r);return b.build();}
    private static Plan plan(RoadGraph g,Geo... points)throws Exception{return g.plan(List.of(points),budget());}
    private interface Checked {void run()throws Exception;}
    private static Failure failure(Reason reason,Checked checked)throws Exception{try{checked.run();fail("Expected "+reason);}catch(Failure e){assertEquals(reason,e.reason);return e;}throw new AssertionError();}
    @Test public void sharedVerticesConnectAcrossWays()throws Exception{var route=plan(graph(road(A,B),road(B,C,D)),A,D);assertEquals(List.of(A,B,C,D),route.geometry());assertEquals(A.distance(B)+B.distance(C)+C.distance(D),route.meters(),.001);}
    @Test public void duplicateAndReverseTileRoadsAreDeduplicated()throws Exception{var g=graph(road(A,B,C),road(A,B,C),road(C,B,A));assertEquals(3,g.nodes().size());assertEquals(2,g.segments().size());assertEquals(3,plan(g,A,C).geometry().size());}
    @Test public void reversedUndirectedRoadIsTraversable()throws Exception{assertEquals(List.of(C,B,A),plan(graph(road(A,B,C)),C,A).geometry());}
    @Test public void visualCrossingWithoutSharedVertexDoesNotJoin()throws Exception{var g=graph(road(p(-2,0),p(2,0)),road(p(0,-2),p(0,2)));failure(Reason.DISCONNECTED,()->plan(g,p(-2,0),p(0,2)));}
    @Test public void bridgeInteriorDoesNotJoinSurfaceEvenSameEncodedLayer()throws Exception{var g=graph(new Road(List.of(A,B,C),Map.of("highway","footway","bridge","yes"),0),road(B,D));failure(Reason.DISCONNECTED,()->plan(g,A,D));}
    @Test public void tunnelInteriorDoesNotJoinSurface()throws Exception{var g=graph(new Road(List.of(A,B,C),Map.of("highway","footway","tunnel","yes"),0),road(B,D));failure(Reason.DISCONNECTED,()->plan(g,A,D));}
    @Test public void differentLayerCoincidenceDoesNotJoin()throws Exception{var g=graph(road(A,B),new Road(List.of(B,D),Map.of("highway","footway"),1));failure(Reason.DISCONNECTED,()->plan(g,A,D));}
    @Test public void bridgeTerminalOnSameLayerJoinsExplicitSharedVertex()throws Exception{assertTrue(plan(graph(new Road(List.of(A,B),Map.of("highway","footway","bridge","yes"),0),road(B,C)),A,C).meters()>100);}
    @Test public void pedestrianIgnoresMotorVehicleOneway()throws Exception{assertTrue(plan(graph(new Road(List.of(A,B),Map.of("highway","residential","oneway","yes"),0)),B,A).meters()>100);}
    @Test public void explicitPedestrianOnewayIsRespected()throws Exception{var g=graph(new Road(List.of(A,B),Map.of("highway","footway","oneway:foot","yes"),0));failure(Reason.DISCONNECTED,()->plan(g,B,A));assertTrue(plan(g,A,B).meters()>100);}
    @Test public void reversePedestrianOnewayIsRespected()throws Exception{var g=graph(new Road(List.of(A,B),Map.of("highway","footway","oneway:foot","-1"),0));failure(Reason.DISCONNECTED,()->plan(g,A,B));assertTrue(plan(g,B,A).meters()>100);}
    @Test public void explicitDirectionalFootRestrictionsAreRespected()throws Exception{var g=graph(new Road(List.of(A,B),Map.of("highway","footway","foot:backward","no"),0));failure(Reason.DISCONNECTED,()->plan(g,B,A));assertTrue(plan(g,A,B).meters()>100);var reversed=graph(new Road(List.of(A,B),Map.of("highway","footway","foot:forward","no"),0));failure(Reason.DISCONNECTED,()->plan(reversed,A,B));assertTrue(plan(reversed,B,A).meters()>100);failure(Reason.NO_ROADS,()->graph(new Road(List.of(A,B),Map.of("highway","footway","foot:forward","no","foot:backward","no"),0)));}
    @Test public void nonBooleanBridgeAndTunnelTypesKeepGradeSeparation()throws Exception{for(var tags:List.of(Map.of("highway","path","bridge","viaduct"),Map.of("highway","path","tunnel","building_passage"))){var g=graph(new Road(List.of(A,B,C),tags,0),road(B,D));failure(Reason.DISCONNECTED,()->plan(g,A,D));}}
    @Test public void motorwayAndTrunkAndConstructionAreExcluded(){for(var h:List.of("motorway","motorway_link","trunk","trunk_link","construction","proposed","raceway"))assertFalse(h,RoadGraph.walkable(Map.of("highway",h,"foot","yes")));}
    @Test public void privateNoAndFootNoAreExcluded(){for(var key:List.of("access","foot"))for(var value:List.of("no","private"))assertFalse(RoadGraph.walkable(Map.of("highway","path",key,value)));}
    @Test public void explicitFootPermissionOverridesGeneralAccess(){assertTrue(RoadGraph.walkable(Map.of("highway","service","access","private","foot","yes")));assertFalse(RoadGraph.walkable(Map.of("highway","path","foot","no","access","yes")));}
    @Test public void uncertainConditionalAccessFailsClosed(){assertFalse(RoadGraph.walkable(Map.of("highway","path","foot:conditional","no @ (night)")));assertFalse(RoadGraph.walkable(Map.of("highway","pedestrian","area","yes")));}
    @Test public void cyclewayRequiresExplicitFootAccess(){assertFalse(RoadGraph.walkable(Map.of("highway","cycleway")));assertTrue(RoadGraph.walkable(Map.of("highway","cycleway","foot","designated")));}
    @Test public void shortestDistanceUsesShortcut()throws Exception{var g=graph(road(A,B,C,D),road(A,D));assertEquals(List.of(A,D),plan(g,A,D).geometry());}
    @Test public void roadWeightsPreferPedestrianCorridor()throws Exception{var middle=p(.5,.2);var g=graph(new Road(List.of(A,B),Map.of("highway","primary"),0),road(A,middle,B));assertEquals(List.of(A,middle,B),plan(g,A,B).geometry());}
    @Test public void sameSegmentSnapsUsePartialRoadNotEndpointDetour()throws Exception{var s=p(.2,.02);var e=p(.8,-.02);var route=plan(graph(road(A,B)),s,e);assertEquals(2,route.geometry().size());assertEquals(A.distance(B)*.6,route.meters(),.01);assertTrue(route.snaps().get(0).meters()>2);assertEquals(0,route.geometry().get(0).latitude(),1e-8);}
    @Test public void startOutsideSnapRadiusNamesPoint()throws Exception{assertEquals(0,failure(Reason.SNAP_FAILED,()->plan(graph(road(A,B)),p(0,10),B)).pointIndex);}
    @Test public void endOutsideSnapRadiusNamesPoint()throws Exception{assertEquals(1,failure(Reason.SNAP_FAILED,()->plan(graph(road(A,B)),A,p(0,10))).pointIndex);}
    @Test public void disconnectedViaNamesFailingLeg()throws Exception{var g=graph(road(A,B),road(p(10,0),p(11,0)));assertEquals(1,failure(Reason.DISCONNECTED,()->plan(g,A,p(10,0),B)).pointIndex);}
    @Test public void orderedWaypointsCauseFullBacktracking()throws Exception{var g=graph(road(A,B,C,D));var r=plan(g,A,C,B,D);assertEquals(3,r.legs().size());assertEquals(List.of(A,B,C,B,C,D),r.geometry());assertEquals(A.distance(B)+3*B.distance(C)+C.distance(D),r.meters(),.001);}
    @Test public void twentyWaypointsAreSupported()throws Exception{
        var points=new ArrayList<Geo>();for(int i=0;i<22;i++)points.add(p(i,0));var g=graph(new Road(points,Map.of("highway","footway"),0));var r=g.plan(points,budget());assertEquals(21,r.legs().size());assertEquals(22,r.snaps().size());
        String label="途".repeat(80);var d=new PlannerDraft(new PlannerDraft.Stop(points.get(0),label),new PlannerDraft.Stop(points.get(21),label),points.subList(1,21).stream().map(point->new PlannerDraft.Stop(point,label)).toList());var route=PlannerRoutes.create(d,r,"20-waypoint saved road",1);
        var folder=Files.createTempDirectory("p09-twenty-store");try{var repository=new RouteRepository(folder.toFile());repository.add(List.of(route),false);var stored=repository.get(route.id());assertEquals(route,stored);assertNotNull(stored.metadata().get("planner.W20"));assertTrue(stored.description().contains("W20"));assertEquals(22,stored.pointCount());assertTrue(stored.description().length()<=RouteLimits.DEFAULT.fieldChars());}finally{try(var files=Files.walk(folder)){for(var path:files.sorted(Comparator.reverseOrder()).toList())Files.delete(path);}}
    }
    @Test public void excessiveWaypointsFailBeforeSearch()throws Exception{var g=graph(road(A,B));var points=new ArrayList<Geo>();for(int i=0;i<23;i++)points.add(A);failure(Reason.RESOURCE_LIMIT,()->g.plan(points,budget()));}
    @Test public void noRoadsNeverProduceStraightLine()throws Exception{failure(Reason.NO_ROADS,()->graph(new Road(List.of(A,B),Map.of("highway","motorway"),0)));}
    @Test public void nodeAndSegmentCapsFailExplicitly()throws Exception{var b=new RoadGraph.Builder(new Budget(new Limits(2,100,1,20,1000,150)));failure(Reason.RESOURCE_LIMIT,()->b.add(road(A,B,C)));var c=new RoadGraph.Builder(new Budget(new Limits(100,1,1,20,1000,150)));failure(Reason.RESOURCE_LIMIT,()->c.add(road(A,B,C)));}
    @Test public void cancellationIsNotNoRoute()throws Exception{Thread.currentThread().interrupt();try{failure(Reason.CANCELLED,()->graph(road(A,B)));}finally{Thread.interrupted();}}
    @Test public void elapsedBudgetFailsClosed()throws Exception{var b=new Budget(new Limits(100,100,1,20,1,150));Thread.sleep(5);failure(Reason.RESOURCE_LIMIT,b::check);}
    @Test public void duplicateStopsDoNotInventDistance()throws Exception{failure(Reason.DISCONNECTED,()->plan(graph(road(A,B)),A,A));}
    @Test public void distanceIsGeodesic(){assertEquals(111195.08,new Geo(0,0).distance(new Geo(0,1)),.1);assertEquals(0,A.distance(A),0);}
    @Test public void draftAddDeleteMoveAndReplacePreserveOrder(){var d=new PlannerDraft(new PlannerDraft.Stop(A,"A"),new PlannerDraft.Stop(D,"D"),List.of()).insert(0,new PlannerDraft.Stop(B,"B")).insert(1,new PlannerDraft.Stop(C,"C"));assertEquals(C,d.move(1,0).vias().get(0).point());assertEquals(C,d.remove(0).vias().get(0).point());assertEquals(D,d.replace(1,new PlannerDraft.Stop(D,"D")).vias().get(0).point());assertEquals(B,d.vias().get(0).point());}
    @Test public void strictCoordinatesDoNotCreateFakePlaces(){assertNotNull(PlannerDraft.coordinates("23.701000,117.429000"));for(var s:List.of("Dongshan","NaN,1","91,1","1,181","1,2,3","1;2"))assertNull(s,PlannerDraft.coordinates(s));}
    @Test public void plannedRouteUsesExistingRepositoryAndFollowGeometry()throws Exception{
        var d=new PlannerDraft(new PlannerDraft.Stop(A,"start"),new PlannerDraft.Stop(D,"end"),List.of(new PlannerDraft.Stop(C,"via")));var result=plan(graph(road(A,B,C,D)),A,C,D);var route=PlannerRoutes.create(d,result,"Saved road route",1);
        var folder=Files.createTempDirectory("p09-store");try{var repository=new RouteRepository(folder.toFile());repository.add(List.of(route),false);assertEquals(route,repository.get(route.id()));assertEquals(1,repository.list().entries().size());assertTrue(route.description().contains("W1"));assertTrue(route.description().contains("via"));assertTrue(route.segments().get(0).points().stream().anyMatch(p->p.metadata().getOrDefault("name","").equals("W1")));assertEquals(result.meters(),route.distanceMeters().orElseThrow(),.01);var direct=new PlannerDraft(d.start(),d.end(),List.of());var other=PlannerRoutes.create(direct,plan(graph(road(A,B,C,D)),A,D),"Same road, different stop contract",2);assertNotEquals(route.sourceSha256(),other.sourceSha256());repository.add(List.of(other),false);assertEquals(2,repository.list().entries().size());}finally{try(var files=Files.walk(folder)){for(var p:files.sorted(Comparator.reverseOrder()).toList())Files.delete(p);}}
    }
}
