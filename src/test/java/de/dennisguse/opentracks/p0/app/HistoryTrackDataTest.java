package de.dennisguse.opentracks.p0.app;

import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class HistoryTrackDataTest {
    private HistoryTrackData.Sample p(int type,long t,Double lat,Double lon,Double speed){return new HistoryTrackData.Sample(type,t,t,lat,lon,speed,2d);}
    private HistoryTrackData normal(){var d=new HistoryTrackData();d.accept(p(0,1000,1.3,103.8,3d));d.accept(p(0,2000,1.30002,103.8,5d));return d;}
    @Test public void normalGpsRouteAndSavedSpeed(){var d=normal();assertEquals(2,d.route().size());assertFalse(d.route().get(1).breakBefore());assertEquals(5,d.speeds().points().get(1).metersPerSecond(),0);assertFalse(d.speeds().includesEstimates());}
    @Test public void noGpsAndNoSpeedIsEmpty(){var d=new HistoryTrackData();d.accept(p(0,1000,null,null,null));assertTrue(d.route().isEmpty());assertTrue(d.speeds().points().isEmpty());}
    @Test public void onePositionProjectsOnlyOneMarker(){var d=new HistoryTrackData();d.accept(p(0,1000,1.3,103.8,null));assertEquals(1,RouteGeometry.project(d.route(),300,250,20).size());assertTrue(d.speeds().points().isEmpty());}
    @Test public void automaticSegmentsStaySeparate(){var d=normal();d.accept(p(-1,3000,1.31,103.8,3d));assertTrue(d.route().get(2).breakBefore());assertTrue(d.speeds().points().get(2).breakBefore());}
    @Test public void manualPauseResumeStaysSeparate(){var d=normal();d.accept(p(1,3000,null,null,null));d.accept(p(-2,5000,null,null,null));d.accept(p(0,6000,1.30003,103.8,null));assertTrue(d.route().get(2).breakBefore());assertEquals(2,d.speeds().points().size());}
    @Test public void idleDoesNotBecomeFakeZeroSpeed(){var d=normal();d.accept(p(3,3000,1.3,103.8,0d));d.accept(p(0,4000,1.30003,103.8,4d));assertTrue(d.route().get(2).breakBefore());assertTrue(d.speeds().points().get(2).breakBefore());}
    @Test public void gpsInterruptionDoesNotConnectOrEstimate(){var d=normal();d.accept(p(0,18000,1.3001,103.8,null));assertTrue(d.route().get(2).breakBefore());assertEquals(2,d.speeds().points().size());}
    @Test public void invalidCoordinatesCreateGap(){for(double bad:new double[]{91,Double.NaN,Double.POSITIVE_INFINITY}){var d=normal();d.accept(p(0,3000,bad,103.8,3d));d.accept(p(0,4000,1.30003,103.8,3d));assertEquals(3,d.route().size());assertTrue(d.route().get(2).breakBefore());assertTrue(d.speeds().points().get(2).breakBefore());}}
    @Test public void impossibleJumpIsNotDrawnOrEstimated(){var d=normal();d.accept(p(0,3000,40d,20d,null));d.accept(p(0,4000,1.30004,103.8,null));assertEquals(3,d.route().size());assertTrue(d.route().get(2).breakBefore());assertEquals(2,d.speeds().points().size());}
    @Test public void dateLineUsesShortProjection(){var d=new HistoryTrackData();d.accept(p(0,1000,0d,179.99999,3d));d.accept(p(0,2000,0d,-179.99999,3d));assertFalse(d.route().get(1).breakBefore());var projected=RouteGeometry.project(d.route(),300,250,20);assertTrue(projected.stream().allMatch(v->v.x()>=20&&v.x()<=280));}
    @Test public void bleOnlyIndoorSpeedStillAppears(){var d=new HistoryTrackData();d.accept(p(0,1000,null,null,4d));d.accept(p(0,2000,null,null,6d));assertTrue(d.route().isEmpty());assertEquals(2,d.speeds().points().size());assertFalse(d.speeds().points().get(1).breakBefore());}
    @Test public void legacyBleSensorPointsAreUsable(){var d=new HistoryTrackData();d.accept(p(2,1000,null,null,4d));assertEquals(4,d.speeds().points().get(0).metersPerSecond(),0);}
    @Test public void gpsEstimationUsesDistanceAndPositiveShortTime(){var d=new HistoryTrackData();d.accept(p(0,1000,0d,0d,null));d.accept(p(0,2000,.00001,0d,null));assertEquals(1.11195,d.speeds().points().get(0).metersPerSecond(),.001);assertTrue(d.speeds().includesEstimates());}
    @Test public void savedSpeedWinsOverGpsEstimate(){var d=new HistoryTrackData();d.accept(p(0,1000,0d,0d,3d));d.accept(p(0,2000,.00001,0d,7d));assertEquals(7,d.speeds().points().get(1).metersPerSecond(),0);assertFalse(d.speeds().includesEstimates());}
    @Test public void noEstimateForZeroOrNegativeTime(){for(long t:new long[]{1000,999}){var d=new HistoryTrackData();d.accept(p(0,1000,0d,0d,null));d.accept(p(0,t,.00001,0d,null));assertTrue(d.speeds().points().isEmpty());assertTrue(d.route().get(1).breakBefore());}}
    @Test public void invalidSpeedBreaksRatherThanInterpolates(){for(double bad:new double[]{-1,21,Double.NaN,Double.POSITIVE_INFINITY}){var d=normal();d.accept(p(0,3000,null,null,bad));d.accept(p(0,4000,null,null,3d));assertEquals(3,d.speeds().points().size());assertTrue(d.speeds().points().get(2).breakBefore());}}
    @Test public void longBleGapBreaksCurve(){var d=new HistoryTrackData();d.accept(p(0,1000,null,null,4d));d.accept(p(0,17000,null,null,6d));assertTrue(d.speeds().points().get(1).breakBefore());}
    @Test public void heartOnlySamplesDoNotSplitGps(){var d=normal();d.accept(p(0,2500,null,null,null));d.accept(p(0,3000,1.30003,103.8,3d));assertFalse(d.route().get(2).breakBefore());}
    @Test public void longTracksAreBoundedWithBothEndpointsAndPeaks(){var d=new HistoryTrackData();for(int i=0;i<100000;i++)d.accept(p(0,1000L+i*1000,1.3+i*.000001,103.8,i==12345?19d:3d));assertTrue(d.route().size()<=4000);assertEquals(1.3,d.route().get(0).latitude(),0);assertEquals(1.399999,d.route().get(d.route().size()-1).latitude(),.0000001);assertTrue(d.speeds().points().size()<=2000);assertTrue(d.speeds().points().stream().anyMatch(v->v.metersPerSecond()==19));}
    @Test public void reductionDoesNotBridgeOmittedBreaks(){var d=new HistorySpeedChartModel();for(int i=0;i<20000;i++)d.add(new HistorySpeedChartModel.Point(i,3,i%7==0,false));var result=d.points();for(int i=1;i<result.size();i++){var a=result.get(i-1);var b=result.get(i);boolean skippedBoundary=a.elapsedMillis()/7!=b.elapsedMillis()/7;if(skippedBoundary)assertTrue("Omitted boundary at "+b.elapsedMillis(),b.breakBefore());}}
}
