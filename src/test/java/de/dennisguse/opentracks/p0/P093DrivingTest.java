package de.dennisguse.opentracks.p0;

import static org.junit.Assert.*;
import org.junit.Test;
import de.dennisguse.opentracks.p0.gps.*;
import de.dennisguse.opentracks.p0.app.HistoryTrackData;
import static de.dennisguse.opentracks.p0.gps.GpsActivityProfile.*;

public class P093DrivingTest {
    private final GpsMotionFilter filter = new GpsMotionFilter(CAR);
    private GpsMotionFilter.Fix point(double m, double v, long s) {
        return new GpsMotionFilter.Fix(Math.toDegrees(m/6371000),0,true,3,true,v,s*1000000000L,0.3);
    }
    private void run(double kmh, int count) {
        double mps=kmh/3.6;
        var f=new GpsMotionFilter(CAR);
        for(int i=1;i<=count;i++) {
            var r=f.update(point(mps*i,mps,i));
            assertTrue(kmh+" km/h", r.accepted());
            assertFalse(r.segmentStart());
            assertEquals(mps,r.speedMetersPerSecond(),1e-6);
        }
    }
    @Test public void drivingAcceptsContinuousHighwayFixes() {
        for(double speed:new double[]{0,5,10,20,30,50,60,70,71.9,72,72.1,75,80,90,100,110,120,130,140,160,180,200}) run(speed,60);
    }
    @Test public void drivingAcceptsSpeedAbove72Kmh(){ run(72.1,120); }
    @Test public void drivingAccepts120Kmh(){ run(120,600); }
    @Test public void drivingDoesNotDropAccurateHighSpeedFixes(){ run(200,1800); }
    @Test public void syntheticGapStatistics() {
        for(double[] segment:new double[][]{{75.965,559},{78.076,41},{74.742,23},{73.766,13},{74.911,171},
                {81.607,311},{77.155,22},{76.550,28},{76.278,24}}) run(segment[0],(int)segment[1]);
    }
    @Test public void drivingRejectsImpossibleTeleport() {
        filter.update(point(0,30,1));
        assertFalse(filter.update(point(3000,30,2)).accepted());
        assertEquals(GpsEvent.GPS_JUMP_REJECTED,filter.decision());
        assertTrue(filter.update(point(60,30,3)).accepted());
    }
    @Test public void singleReflectionDoesNotBreakHighwayContinuity() {
        filter.update(point(0,55,1));
        assertFalse(filter.update(point(2000,55,2)).accepted());
        var result=filter.update(point(110,55,3));
        assertTrue(result.accepted());
        assertFalse(result.segmentStart());
    }
    @Test public void drivingRejectsInvalidSpeed() {
        for(double v:new double[]{-1, Double.NaN, Double.POSITIVE_INFINITY,71}) assertFalse(filter.update(point(0,v,1)).accepted());
        filter.update(point(0,0,1));
        assertFalse(filter.update(point(20,50,2)).accepted());
        assertEquals(GpsEvent.GPS_ACCELERATION_REJECTED,filter.decision());
    }
    @Test public void drivingHandlesMissingSpeed() {
        for(int i=1;i<60;i++) {
            var r=filter.update(new GpsMotionFilter.Fix(Math.toDegrees(i*30d/6371000),0,true,3,false,Double.NaN,i*1000000000L));
            assertTrue(r.accepted());
            if(i>3) assertEquals(30,r.speedMetersPerSecond(),.01);
        }
    }
    @Test public void drivingHandlesTunnelRecovery() {
        filter.update(point(0,32,1));
        assertTrue(filter.update(point(640,32,21)).segmentStart());
        assertEquals(GpsEvent.GPS_RECOVERED,filter.decision());
        assertFalse(filter.update(point(672,32,22)).segmentStart());
    }
    @Test public void drivingPreservesSegmentBoundaries() {
        var history=history();
        history.gap();
        history.accept(sample(3));
        assertTrue(history.route().get(2).breakBefore());
        assertTrue(history.speeds().points().get(2).breakBefore());
    }
    @Test public void drivingDoesNotAccumulateStationaryDrift() {
        for(int i=1;i<300;i++) assertEquals(0,filter.update(point((i-1)%5,0,i)).latitude(),0);
    }
    @Test public void gpsFilterDoesNotReportFalseSignalLoss() {
        var gate=new GpsReadiness(0,CAR.readiness());
        for(int i=1;i<=3;i++){
            var f=point(i*55,55,i);
            assertEquals(i==3,gate.add(new GpsReadiness.Fix(f.latitude(),0,true,3,f.elapsedRealtimeNanos()),f.elapsedRealtimeNanos()));
            assertTrue(filter.update(f).accepted());
            assertEquals(GpsEvent.GPS_FIX_ACCEPTED,filter.decision());
        }
    }
    @Test public void activityEnvelopesRemainIndependent() {
        for (var profile:new GpsActivityProfile[]{WALK,RUN,BIKE}) {
            assertFalse(new GpsMotionFilter(profile).update(point(0,50,1)).accepted());
        }
        assertTrue(new GpsMotionFilter(BIKE).update(point(0,25,1)).accepted());
        assertFalse(new GpsMotionFilter(WALK).update(point(0,7,1)).accepted());
    }
    private HistoryTrackData.Sample sample(int i) {
        return new HistoryTrackData.Sample(0,1000L*i,1000L*i,Math.toDegrees(40d*i/6371000),0d,40d,3d);
    }
    private HistoryTrackData history() {
        var data=new HistoryTrackData("DRIVING");
        data.accept(sample(1)); data.accept(sample(2)); return data;
    }
    @Test public void historyDisplaysHighSpeedTrack(){ assertEquals(2,history().route().size()); assertFalse(history().route().get(1).breakBefore()); }
    @Test public void historyPreservesHighSpeedChart(){ assertEquals(40,history().speeds().points().get(1).metersPerSecond(),0); }
}
