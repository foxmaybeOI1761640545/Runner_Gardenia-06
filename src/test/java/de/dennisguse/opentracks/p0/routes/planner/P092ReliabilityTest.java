package de.dennisguse.opentracks.p0.routes.planner;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;
import static de.dennisguse.opentracks.p0.routes.planner.RoadGraph.*;
public class P092ReliabilityTest {
    private static Geo p(double x,double y){return new Geo(y*.001,x*.001);}
    private static Budget b(){return new Budget(Limits.DEFAULT);}
    private static Road id(long way,int layer,Map<String,String> tags,long[] ids,Geo...p){return new Road(List.of(p),tags,layer,Arrays.stream(ids).boxed().toList(),way);}
    private static final Map<String,String> FOOT=Map.of("highway","footway"),BRIDGE=Map.of("highway","footway","bridge","yes"),TUNNEL=Map.of("highway","footway","tunnel","yes");
    private static RoadGraph graph(Road...r)throws Exception{var builder=new Builder(b());for(var row:r)builder.add(row);return builder.build();}
    @Test public void sharedOsmNodeConnectsBridgeApproachAndExit()throws Exception{var g=graph(id(1,0,FOOT,new long[]{1,2},p(-1,0),p(0,0)),id(2,1,BRIDGE,new long[]{2,3},p(0,0),p(2,0)),id(3,0,FOOT,new long[]{3,4},p(2,0),p(3,0)));assertEquals(4,g.plan(List.of(p(-1,0),p(3,0)),b()).geometry().size());}
    @Test public void sharedOsmNodeConnectsTunnelEntranceAndExit()throws Exception{var g=graph(id(1,0,FOOT,new long[]{1,2},p(-1,0),p(0,0)),id(2,-1,TUNNEL,new long[]{2,3},p(0,0),p(2,0)),id(3,0,FOOT,new long[]{3,4},p(2,0),p(3,0)));assertTrue(g.plan(List.of(p(-1,0),p(3,0)),b()).meters()>400);}
    @Test public void sameCoordinateDifferentOsmNodesNeverJoin()throws Exception{var g=graph(id(1,0,FOOT,new long[]{1,2},p(-3,0),p(0,0)),id(2,0,FOOT,new long[]{3,4},p(0,0),p(3,0)));assertEquals(2,g.statistics().components());try{g.plan(List.of(p(-3,0),p(3,0)),b());fail();}catch(Failure f){assertEquals(Reason.DISCONNECTED,f.reason);}}
    @Test public void bridgeCrossingWithDistinctIdsStaysSeparate()throws Exception{var g=graph(id(1,1,BRIDGE,new long[]{1,2,3},p(-3,0),p(0,0),p(3,0)),id(2,0,FOOT,new long[]{4,5,6},p(0,-3),p(0,0),p(0,3)));assertEquals(2,g.statistics().components());}
    @Test public void sharedOsmNodeAcrossTilesDeduplicates()throws Exception{var g=graph(id(1,0,FOOT,new long[]{1,2},p(0,0),p(1,0)),id(1,0,FOOT,new long[]{1,2},p(0,0),p(1,0)),id(2,0,FOOT,new long[]{2,3},p(1,0),p(2,0)));assertEquals(3,g.nodes().size());assertEquals(2,g.segments().size());}
    @Test public void conflictingOsmCoordinatesFailIntegrity()throws Exception{try{graph(id(1,0,FOOT,new long[]{1,2},p(0,0),p(1,0)),id(2,0,FOOT,new long[]{2,3},p(2,0),p(3,0)));fail();}catch(Failure f){assertEquals(Reason.MAP_FILE_INVALID,f.reason);}}
    @Test public void secondCandidateFindsLegalConnectedRoad()throws Exception{var g=graph(new Road(List.of(p(-1,0),p(1,0)),FOOT,0),new Road(List.of(p(-1,.2),p(4,.2)),FOOT,0));var stops=List.of(p(0,0),p(4,.2));try{g.plan(stops,b());fail();}catch(Failure expected){assertEquals(Reason.DISCONNECTED,expected.reason);}var result=g.plan(stops,b(),3);assertEquals(2,result.snaps().size());assertEquals(.0002,result.snaps().get(0).road().latitude(),1e-8);assertTrue(result.snaps().get(0).meters()<150);}
    @Test public void candidatesNeverIncrease150mRadius()throws Exception{var g=graph(new Road(List.of(p(0,0),p(1,0)),FOOT,0));assertTrue(g.candidates(p(0,2),10,b()).isEmpty());try{g.plan(List.of(p(0,2),p(1,0)),b(),10);fail();}catch(Failure f){assertEquals(Reason.SNAP_TOO_FAR,f.reason);}}
    @Test public void directedCandidatesDoNotCreateReversePath()throws Exception{var g=graph(new Road(List.of(p(0,0),p(5,0)),Map.of("highway","footway","oneway:foot","yes"),0));try{g.plan(List.of(p(5,0),p(0,0)),b(),3);fail();}catch(Failure f){assertEquals(Reason.NO_LEGAL_PATH,f.reason);}}
    @Test public void statisticsSeparateWeakComponentsAndDanglingNodes()throws Exception{var g=graph(new Road(List.of(p(0,0),p(1,0)),FOOT,0),new Road(List.of(p(4,0),p(5,0)),FOOT,0));var stats=g.statistics();assertEquals(2,stats.components());assertEquals(4,stats.dangling());assertEquals(.5,stats.largestRatio(),0);}
    @Test public void chineseAndFullWidthNamesNormalizeDeterministically(){assertEquals("揭东区人民政府",PlaceNames.normalize(" 揭东区 人民政府 "));assertEquals("gardenia",PlaceNames.normalize("ＧＡＲＤＥＮＩＡ"));}
    @Test public void staleLocationIsNotPresentedAsFresh(){var f=new PlannerLocation.Fix(p(0,0),10,"gps",1,1,false,false);assertEquals(PlannerLocation.Status.LOCATION_UNAVAILABLE,PlannerLocation.classify(f,PlannerLocation.MAX_AGE_NANOS+2));assertFalse(PlannerLocation.recent(f,0));}
    @Test public void approximateLocationShowsAccuracyWarning(){var f=new PlannerLocation.Fix(p(0,0),180,"gps",1,1,false,true);assertEquals(PlannerLocation.Status.LOCATION_APPROXIMATE,PlannerLocation.classify(f,2));}
    @Test public void cachedLocationNeverBecomesFresh(){var f=new PlannerLocation.Fix(p(0,0),10,"gps",1,1,true,false);assertEquals(PlannerLocation.Status.LOCATION_CACHED,PlannerLocation.classify(f,2));}
    @Test public void lowAccuracyIsExplicit(){var f=new PlannerLocation.Fix(p(0,0),180,"gps",1,1,false,false);assertEquals(PlannerLocation.Status.LOCATION_LOW_ACCURACY,PlannerLocation.classify(f,2));}
    @Test public void invalidAccuracyRejected(){for(float accuracy:new float[]{0,-1,Float.NaN,Float.POSITIVE_INFINITY})try{new PlannerLocation.Fix(p(0,0),accuracy,"gps",1,1,false,false);fail();}catch(IllegalArgumentException expected){}}
    @Test public void matrixContainsExactly72Configurations(){assertEquals(72,RoutingExperiments.FILTERS.size()*RoutingExperiments.RADII.size()*RoutingExperiments.KS.size());}
}
