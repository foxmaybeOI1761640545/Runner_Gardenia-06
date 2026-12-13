package de.dennisguse.opentracks.p0.routes.follow;
import de.dennisguse.opentracks.p0.routes.*;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class RouteMapGeometryTest {
    private RoutePoint p(double lat,double lon){return new RoutePoint(lat,lon,null,Map.of());}
    private RouteMapGeometry shape(List<RouteSegment> segments){return new RouteMapGeometry(new Route(UUID.randomUUID(),"Geometry","geometry.gpx","f".repeat(64),1,Route.SourceType.TRK,1,Map.of(),segments));}
    private RouteMapGeometry line(RoutePoint...points){return shape(List.of(new RouteSegment(List.of(points))));}
    private RouteCoverage.Bounds box(){return new RouteCoverage.Bounds(-1,-1,1,1);}
    @Test public void retainsEverySegmentAndEmptyBoundary(){var g=shape(List.of(new RouteSegment(List.of(p(0,0))),new RouteSegment(List.of()),new RouteSegment(List.of(p(5,5),p(5,6)))));assertEquals(3,g.segments().size());assertEquals(3,g.pointCount());assertEquals(2,g.drawableSegments());assertTrue(g.segments().get(1).isEmpty());}
    @Test public void endpointIdentityAndOriginalCoordinatesRemainExact(){var g=line(p(1,2),p(3,4));assertEquals(1,g.start().latitude(),0);assertEquals(2,g.start().longitude(),0);assertEquals(4,g.end().longitude(),0);assertFalse(g.mercatorLimited());}
    @Test public void dateLinePreprojectionUsesShortArc(){var g=line(p(0,179.9),p(0,-179.9));assertTrue(Math.abs(g.end().x()-g.start().x())<.001);assertEquals(-179.9,g.end().longitude(),0);}
    @Test public void extremeLatitudeIsExplicitWithoutMutatingSource(){var g=line(p(90,0));assertTrue(g.mercatorLimited());assertEquals(90,g.start().latitude(),0);assertTrue(Double.isFinite(g.start().y()));}
    @Test public void standalonePointHasBothEndpoints(){var g=line(p(0,0));assertEquals(g.start(),g.end());assertEquals(1,g.drawableSegments());}
    @Test public void namedMarkersAreBoundedButGeometryNeverDiscarded(){List<RoutePoint> points=new ArrayList<>();for(int i=0;i<100;i++)points.add(new RoutePoint(0,i*.001,null,Map.of("name","Waypoint "+i)));var g=shape(List.of(new RouteSegment(points)));assertEquals(100,g.pointCount());assertEquals(32,g.namedPoints().size());}
    @Test public void labelTruncationDoesNotSplitUnicodeSurrogate(){var point=new RoutePoint(0,0,null,Map.of("name","x".repeat(39)+"🌸"+"end"));var g=line(point);assertTrue(g.start().name().endsWith("…"));assertFalse(Character.isHighSurrogate(g.start().name().charAt(g.start().name().length()-2)));}
    @Test public void completeInsideMapIsReportedInside(){assertEquals(RouteCoverage.Coverage.INSIDE,RouteCoverage.inspect(line(p(0,0),p(.5,.5)),box()));}
    @Test public void mixedInsideOutsideIsPartial(){assertEquals(RouteCoverage.Coverage.PARTIAL,RouteCoverage.inspect(line(p(0,0),p(4,4)),box()));}
    @Test public void bothOutsideButCrossingMapIsPartial(){assertEquals(RouteCoverage.Coverage.PARTIAL,RouteCoverage.inspect(line(p(0,-2),p(0,2)),box()));}
    @Test public void disconnectedOutsidePointsDoNotInventCrossingEdge(){var g=shape(List.of(new RouteSegment(List.of(p(0,-2))),new RouteSegment(List.of(p(0,2)))));assertEquals(RouteCoverage.Coverage.OUTSIDE,RouteCoverage.inspect(g,box()));}
    @Test public void fullyOutsideMapIsExplicit(){assertEquals(RouteCoverage.Coverage.OUTSIDE,RouteCoverage.inspect(line(p(4,4),p(5,5)),box()));}
    @Test public void mapBoundaryPointIsIncluded(){assertEquals(RouteCoverage.Coverage.INSIDE,RouteCoverage.inspect(line(p(1,-1)),box()));}
    @Test public void dateLineRouteDoesNotFalselyCrossGreenwichMap(){var g=line(p(0,179),p(0,-179));assertEquals(RouteCoverage.Coverage.OUTSIDE,RouteCoverage.inspect(g,box()));assertEquals(RouteCoverage.Coverage.PARTIAL,RouteCoverage.inspect(g,new RouteCoverage.Bounds(-1,179.5,1,180)));}
}
