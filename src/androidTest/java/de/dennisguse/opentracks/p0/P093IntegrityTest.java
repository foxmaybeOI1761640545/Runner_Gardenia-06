package de.dennisguse.opentracks.p0;

import android.Manifest;
import android.content.*;
import android.location.Location;
import android.os.SystemClock;
import androidx.test.core.app.*;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.rule.*;
import de.dennisguse.opentracks.data.models.*;
import de.dennisguse.opentracks.p0.app.P0Activity;
import de.dennisguse.opentracks.p0.data.*;
import de.dennisguse.opentracks.p0.export.*;
import de.dennisguse.opentracks.p0.recording.RecordingSession;
import de.dennisguse.opentracks.services.TrackRecordingService;
import de.dennisguse.opentracks.util.TestEnvironmentUtils;
import org.junit.*;
import java.io.*;
import java.util.List;
import java.util.zip.ZipFile;
import javax.xml.parsers.DocumentBuilderFactory;
import static org.junit.Assert.*;

public class P093IntegrityTest {
    @Rule public final ServiceTestRule rule = new ServiceTestRule();
    @Rule public final GrantPermissionRule permissions=GrantPermissionRule.grant(Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.BLUETOOTH_CONNECT,Manifest.permission.POST_NOTIFICATIONS);
    private final Context context = ApplicationProvider.getApplicationContext();
    private final SessionStore journal = new SessionStore(context);
    private final WorkoutRepository repo = new WorkoutRepository(context);
    private final P0GpxFiles files = new P0GpxFiles(context);
    private TrackRecordingService core;
    private Track.Id id;
    private void main(Runnable action) { InstrumentationRegistry.getInstrumentation().runOnMainSync(action); }
    @Before public void setUp() throws Exception {
        TestEnvironmentUtils.resetTrackRecordingServiceAndDeleteTracks();
        journal.save(RecordingSession.ready());
        core=((TrackRecordingService.Binder)rule.bindService(new Intent(context,TrackRecordingService.class))).getService();
        main(()->{ core.beginGpsAcquisition(ActivityType.DRIVING); P0GpsPreparationTest.fixture(core); });
        for(int i=0;i<4;i++) {
            final int index=i;
            main(()->{
                var f=new Location("gps");
                f.setAccuracy(3); f.setSpeed(33.333f); f.setSpeedAccuracyMetersPerSecond(.4f);
                f.setLatitude(1.3+index*.00017); f.setLongitude(103.8);
                f.setTime(System.currentTimeMillis()); f.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
                core.getTrackPointCreator().getSensorManager().getGpsHandler().onDataReceived(f);
            });
            if(i<3) SystemClock.sleep(560);
        }
        assertTrue(core.isRecording());
        id=core.getRecordingStatus().trackId();
        assertEquals(ActivityType.DRIVING,repo.find(id).track().activityType());
    }
    @After public void tearDown(){
        if(core!=null) main(()->{if(core.isRecording()) core.endCurrentTrack();core.stopIdleSensors();});
        journal.save(RecordingSession.ready());
        Thread.interrupted();
    }
    private void pause(){main(()->core.closeWorkout(id.id(),true));}
    private void finish(){main(()->core.closeWorkout(id.id(),false));}
    private byte[] export() throws Exception {
        var out=new ByteArrayOutputStream();
        var counts=new P0GpxExporter(context).write(id,out);
        assertTrue(counts.points()>=2);
        return out.toByteArray();
    }
    private List<Track.Id> three(){
        return List.of(id,P05HistoryFixtures.create(context,"B",true),P05HistoryFixtures.create(context,"C",true));
    }
    @Test public void finishedWorkoutCanExportImmediately() throws Exception {
        finish(); byte[] expected=export();
        try(var batch=files.prepareBatch(List.of(id),false,(d,t,z)->{})) {
            var target=new File(batch.directory(),"saved.gpx");
            files.save(batch.gpx().get(0),android.net.Uri.fromFile(target));
            assertArrayEquals(expected,java.nio.file.Files.readAllBytes(target.toPath()));
        }
    }
    @Test public void finishedWorkoutCanShareImmediately() throws Exception {
        finish();
        try(var batch=files.prepareBatch(List.of(id),false,(d,t,z)->{})) {
            var share=files.share(batch);
            assertEquals(Intent.ACTION_SEND,share.getAction());
            assertEquals(1,share.getClipData().getItemCount());
            assertTrue((share.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION)!=0);
        }
    }
    @Test public void finishedWorkoutClearsActiveTrackId(){finish();assertNull(TrackRecordingService.activeTrackId(context));assertFalse(core.isRecording());}
    @Test public void finishedWorkoutClearsSessionJournal(){finish();assertNull(journal.recover().trackId());assertFalse(context.getSharedPreferences("p0_session",0).contains("track"));}
    @Test public void finishedWorkoutCanExportAfterPauseResume() throws Exception {
        pause();main(()->{core.resumeP0Track(id);P0GpsPreparationTest.fixture(core);});
        P0GpsPreparationTest.ready(core);
        finish();assertTrue(new String(export(),java.nio.charset.StandardCharsets.UTF_8).split("<trkseg",-1).length>=3);
    }
    @Test public void finishedWorkoutCanExportAfterRotation() throws Exception {
        try(var screen=ActivityScenario.launch(P0Activity.class)) {
            screen.recreate(); finish(); screen.recreate(); export();
        }
    }
    @Test public void activeWorkoutRemainsProtected(){assertTrue(repo.isProtected(id));assertThrows(IOException.class,this::export);}
    @Test public void pausedWorkoutRemainsProtected(){pause();assertNull(TrackRecordingService.activeTrackId(context));assertTrue(repo.isProtected(id));assertThrows(IOException.class,this::export);}
    @Test public void staleSessionDoesNotBlockConfirmedFinishedWorkout() throws Exception {
        finish();
        assertTrue(context.getSharedPreferences("p0_session",0).edit().putLong("track",id.id()).commit());
        assertFalse(repo.isProtected(id)); export();
    }
    @Test public void batchExportThreeFinishedWorkouts() throws Exception {
        finish();
        try(var batch=files.prepareBatch(three(),false,(d,t,z)->{})){
            assertEquals(3,batch.gpx().size());assertEquals(3,files.share(batch).getClipData().getItemCount());
        }
    }
    @Test public void batchZipExportContainsAllExpectedGpx() throws Exception {
        finish();var ids=three();
        try(var batch=files.prepareBatch(ids,true,(d,t,z)->{});var zip=new ZipFile(batch.zip())) {
            assertEquals(3,zip.size()); assertEquals("application/zip",files.share(batch).getType());
            for(var key:ids) try(var in=zip.getInputStream(zip.getEntry("Workout-"+key.id()+".gpx"))){
                var doc=DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(in);
                assertEquals(2,doc.getElementsByTagName("trkpt").getLength());
            }
            var target=new File(batch.directory(),"saved.zip");
            files.save(batch.zip(),android.net.Uri.fromFile(target));
            assertArrayEquals(java.nio.file.Files.readAllBytes(batch.zip().toPath()),java.nio.file.Files.readAllBytes(target.toPath()));
        }
    }
    @Test public void batchExportReportsProtectedRecord(){
        var failure=assertThrows(P0GpxFiles.BatchFailure.class,()->files.prepareBatch(three(),true,(d,t,z)->{}));
        assertEquals(Long.valueOf(id.id()),failure.workoutId);
    }
    @Test public void cancelledExportDoesNotLeaveInvalidFiles() throws Exception {
        finish();
        try { assertThrows(InterruptedIOException.class,()->files.prepareBatch(three(),true,(d,t,z)->Thread.currentThread().interrupt())); }
        finally {Thread.interrupted();}
        assertEquals(0,new File(context.getCacheDir(),"p0_exports").listFiles(f->f.getName().startsWith(".pending-")).length);
        export();
    }
    @Test public void automaticRateAndActivityOverrideRespectGlobalChoices() {
        var prefs = androidx.preference.PreferenceManager.getDefaultSharedPreferences(context);
        var global = context.getString(de.dennisguse.opentracks.R.string.stats_rate_key);
        var original = prefs.getString(global,null);
        var previous = prefs.getString("p093_rate_DRIVING",null);
        try {
            prefs.edit().putString(global,"ACTIVITY_TYPE").remove("p093_rate_DRIVING").apply();
            for (ActivityType type : List.of(ActivityType.WALKING,ActivityType.RUNNING,ActivityType.CYCLING,ActivityType.DRIVING))
                assertEquals(type==ActivityType.DRIVING,rate(type));
            prefs.edit().putString("p093_rate_DRIVING","PACE").apply();
            assertFalse(rate(ActivityType.DRIVING));
            prefs.edit().putString(global,"SPEED").apply();
            assertTrue(rate(ActivityType.DRIVING));
            assertTrue(rate(ActivityType.WALKING));
            assertEquals(ActivityType.DRIVING,repo.find(id).track().activityType());
        } finally {
            prefs.edit().putString(global,original).putString("p093_rate_DRIVING",previous).apply();
        }
    }
    private boolean rate(ActivityType type) {
        return de.dennisguse.opentracks.settings.PreferencesUtils.isReportSpeed(context.getString(type.getLocalizedStringId()));
    }
    @Test public void actualSegmentBreakAddsNoGpsDistance() throws Exception {
        double before=repo.find(id).track().statistics().totalDistance().toM();
        assertTrue(before>0);
        SystemClock.sleep(560);
        main(()->{
            var creator=core.getTrackPointCreator();
            creator.requestAutomaticSegmentStart();
            var next=new Location("gps");
            next.setAccuracy(3); next.setSpeed(33.333f);
            next.setLatitude(1.3+4*.00017); next.setLongitude(103.8);
            next.setTime(System.currentTimeMillis());
            next.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
            creator.getSensorManager().getGpsHandler().onDataReceived(next);
        });
        finish();
        assertEquals(before,repo.find(id).track().statistics().totalDistance().toM(),.01);
        assertEquals(3,new String(export(),java.nio.charset.StandardCharsets.UTF_8).split("<trkseg",-1).length);
    }
    @Test public void drivingSurvivesPauseResume(){
        pause();main(()->core.resumeP0Track(id));
        assertEquals(id,core.getRecordingStatus().trackId());
        assertEquals(ActivityType.DRIVING,repo.find(id).track().activityType());
    }
    @Test public void gpxPreservesDrivingSpeed() throws Exception {
        finish();
        var factory=DocumentBuilderFactory.newInstance(); factory.setNamespaceAware(true);
        var xml=factory.newDocumentBuilder().parse(new ByteArrayInputStream(export()));
        assertEquals("DRIVING",xml.getElementsByTagNameNS(P0GpxExporter.GPX,"type").item(0).getTextContent());
        var points=xml.getElementsByTagNameNS(P0GpxExporter.RAW,"point");
        assertEquals(2,points.getLength());
        for(int i=0;i<points.getLength();i++) {
            var a=points.item(i).getAttributes();
            assertEquals(33.333,Double.parseDouble(a.getNamedItem("speedMetersPerSecond").getNodeValue()),.001);
            assertEquals(3,Double.parseDouble(a.getNamedItem("accuracyMeters").getNodeValue()),0);
        }
    }
}
