package de.dennisguse.opentracks.p0.routes.planner;

import org.junit.*;
import static org.junit.Assert.*;
import java.io.*;import java.nio.file.*;import java.security.*;import java.util.*;
import org.mapsforge.map.reader.MapFile;
import org.mapsforge.core.model.BoundingBox;
import de.dennisguse.opentracks.p0.routes.planner.RoadGraph.*;

/** Mandatory immutable 105MB fixture. Absence is a failure, never Assume/Skip or a synthetic fallback. */
public class RealMapRoutingTest {
    private static final String SHA="5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e";
    private static Path path;private static MapsforgeRoadReader.Extracted data;private static Plan result;private static String poiName="";
    private static String sha()throws Exception{try(var f=Files.newInputStream(path)){return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(f.readAllBytes()));}}
    @BeforeClass public static void load()throws Exception{
        String configured=System.getenv("RG_REAL_MAP");assertNotNull("RG_REAL_MAP is required",configured);path=Path.of(configured);assertEquals(105834033,Files.size(path));assertEquals(SHA,sha());
        var map=new MapFile(path.toFile());try{data=new MapsforgeRoadReader().read(map,List.of(new Geo(23.701,117.429)),new Budget(Limits.DEFAULT));}finally{map.close();}
    }
    @Test public void actualWaysFormContinuousNonStraightRoadPath()throws Exception{
        var graph=data.graph();assertTrue(data.roadWays()>100);assertTrue(graph.nodes().size()>1000);assertTrue(graph.segments().size()>1000);assertTrue(data.tiles()<=Limits.DEFAULT.tiles());
        var adj=new ArrayList<List<Integer>>();for(var p:graph.nodes())adj.add(new ArrayList<>());for(var e:graph.segments()){adj.get(e.a()).add(e.b());adj.get(e.b()).add(e.a());}
        var seen=new HashSet<Integer>();List<Integer> biggest=List.of();
        for(int i=0;i<adj.size();i++)if(seen.add(i)){var group=new ArrayList<Integer>();var q=new ArrayDeque<Integer>();q.add(i);while(!q.isEmpty()){int n=q.remove();group.add(n);for(int v:adj.get(n))if(seen.add(v))q.add(v);}if(group.size()>biggest.size())biggest=group;}
        assertTrue(biggest.size()>1000);var a=graph.nodes().get(biggest.get(0));var b=biggest.stream().map(graph.nodes()::get).max(Comparator.comparingDouble(a::distance)).orElseThrow();
        result=graph.plan(List.of(a,b),new Budget(Limits.DEFAULT));assertTrue(result.meters()>1000);assertTrue(result.geometry().size()>20);assertTrue(result.meters()>a.distance(b)*1.02);
        var edges=new HashSet<String>();for(var e:graph.segments()){edges.add(graph.nodes().get(e.a())+"/"+graph.nodes().get(e.b()));edges.add(graph.nodes().get(e.b())+"/"+graph.nodes().get(e.a()));}
        for(int i=1;i<result.geometry().size();i++)assertTrue("Every path edge is an extracted road segment",edges.contains(result.geometry().get(i-1)+"/"+result.geometry().get(i)));
        assertEquals(0,result.snaps().get(0).meters(),.001);assertEquals(0,result.snaps().get(1).meters(),.001);
        var via=result.geometry().get(result.geometry().size()/2);var ordered=graph.plan(List.of(a,via,b),new Budget(Limits.DEFAULT));assertEquals(2,ordered.legs().size());assertEquals(via,ordered.snaps().get(1).road());
    }
    @Test public void actualNamedPoiSearchAndNoMatchAreHonest()throws Exception{
        assertFalse(data.places().isEmpty());var p=data.places().get(0);poiName=p.name();var map=new MapFile(path.toFile());
        try{var b=new BoundingBox(p.position().latitude()-.002,p.position().longitude()-.002,p.position().latitude()+.002,p.position().longitude()+.002);var reader=new MapsforgeRoadReader();assertTrue(reader.search(map,b,p.name(),new Budget(Limits.DEFAULT)).contains(p));assertTrue(reader.search(map,b,"P09-NO-SUCH-POI-c4e38268",new Budget(Limits.DEFAULT)).isEmpty());var index=reader.indexAll(map,new Budget(new Limits(120000,240000,80000,20,90000,150)));assertTrue(index.places().size()>100000);var global=index.find(p.name(),new Budget(Limits.DEFAULT));assertTrue(global.complete());assertTrue(global.blocks()>60000);assertTrue(global.places().stream().anyMatch(found->found.name().equals(p.name())&&found.position().distance(p.position())<1));var empty=index.find("P09-NO-SUCH-POI-c4e38268",new Budget(Limits.DEFAULT));assertTrue(empty.complete());assertTrue(empty.places().isEmpty());}finally{map.close();}
    }
    @Test public void realMapBoundsAndTileBudgetFailExplicitly()throws Exception{
        var map=new MapFile(path.toFile());try{
            try{MapsforgeRoadReader.inside(map,List.of(new Geo(1.3,103.8)));fail();}catch(Failure f){assertEquals(Reason.OUTSIDE_MAP,f.reason);assertEquals(0,f.pointIndex);}
            try{new MapsforgeRoadReader().read(map,List.of(new Geo(23.701,117.429)),new Budget(new Limits(120000,240000,1,20,20000,150)));fail();}catch(Failure f){assertEquals(Reason.RESOURCE_LIMIT,f.reason);}
        }finally{map.close();}
    }
    @AfterClass public static void unchangedAndReceipt()throws Exception{
        assertEquals(SHA,sha());if(data==null)return;var out=Path.of("build/reports/p09");Files.createDirectories(out);
        String source=System.getenv().getOrDefault("GITHUB_SHA","WORKTREE");String json="{\n  \"source\":\""+source+"\",\n  \"mapBytes\":105834033,\n  \"mapSha256Before\":\""+SHA+"\",\n  \"mapSha256After\":\""+sha()+"\",\n  \"nodes\":"+data.graph().nodes().size()+",\n  \"segments\":"+data.graph().segments().size()+",\n  \"roadWays\":"+data.roadWays()+",\n  \"tiles\":"+data.tiles()+",\n  \"pathPoints\":"+(result==null?0:result.geometry().size())+",\n  \"roadMeters\":"+(result==null?0:result.meters())+",\n  \"namedPoiVerified\":"+!poiName.isEmpty()+",\n  \"footTagsAvailable\":"+data.footTagsAvailable()+"\n}\n";
        Files.writeString(out.resolve("real-map-jvm.json"),json);
    }
}
