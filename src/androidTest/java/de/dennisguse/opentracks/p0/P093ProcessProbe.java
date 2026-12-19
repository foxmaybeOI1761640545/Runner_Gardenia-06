package de.dennisguse.opentracks.p0;

import android.Manifest;
import android.content.*;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.rule.*;
import de.dennisguse.opentracks.data.models.ActivityType;
import de.dennisguse.opentracks.data.models.Track;
import de.dennisguse.opentracks.p0.data.*;
import de.dennisguse.opentracks.p0.export.P0GpxExporter;
import de.dennisguse.opentracks.p0.routes.planner.P092ProcessOnly;
import de.dennisguse.opentracks.services.TrackRecordingService;
import org.junit.*;
import static org.junit.Assert.*;

/** Three distinct Orchestrator target processes. The database and preferences must survive. */
@P092ProcessOnly @FixMethodOrder(org.junit.runners.MethodSorters.NAME_ASCENDING)
public class P093ProcessProbe {
    @Rule public final ServiceTestRule rule = new ServiceTestRule();
    @Rule public final GrantPermissionRule permissions=GrantPermissionRule.grant(Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.BLUETOOTH_CONNECT,Manifest.permission.POST_NOTIFICATIONS);
    private final Context app = ApplicationProvider.getApplicationContext();
    private final SharedPreferences receipt = app.getSharedPreferences("p093-probe",0);
    private void main(Runnable r){InstrumentationRegistry.getInstrumentation().runOnMainSync(r);}
    private TrackRecordingService bind() throws Exception {
        return ((TrackRecordingService.Binder)rule.bindService(new Intent(app,TrackRecordingService.class))).getService();
    }
    @Test public void aCreateAndPause() throws Exception {
        var service = bind();
        main(()->{service.beginGpsAcquisition(ActivityType.DRIVING);P0GpsPreparationTest.fixture(service);});
        P0GpsPreparationTest.ready(service);
        long id=service.getRecordingStatus().trackId().id();
        main(()->service.closeWorkout(id,true));
        assertTrue(receipt.edit().putLong("id",id).putInt("paused",android.os.Process.myPid()).commit());
    }
    @Test public void drivingSurvivesProcessRecreation() throws Exception {
        assertNotEquals(receipt.getInt("paused",0),android.os.Process.myPid());
        long id=receipt.getLong("id",-1);
        assertTrue(id>0);
        assertEquals(Long.valueOf(id),new SessionStore(app).recover().trackId());
        var service=bind();
        main(()->service.resumeP0Track(new Track.Id(id)));
        assertEquals(id,service.getRecordingStatus().trackId().id());
        assertEquals(ActivityType.DRIVING,new WorkoutRepository(app).find(new Track.Id(id)).track().activityType());
        main(()->service.closeWorkout(id,false));
        assertTrue(receipt.edit().putInt("finished",android.os.Process.myPid()).commit());
    }
    @Test public void finishedWorkoutCanExportAfterRestart() throws Exception {
        assertTrue(receipt.contains("finished"));
        assertNotEquals(receipt.getInt("finished",0),android.os.Process.myPid());
        assertNull(TrackRecordingService.activeTrackId(app));
        assertNull(new SessionStore(app).recover().trackId());
        var out=new java.io.ByteArrayOutputStream();
        var counts=new P0GpxExporter(app).write(new Track.Id(receipt.getLong("id",-1)),out);
        assertEquals("DRIVING",counts.activity()); assertTrue(counts.points()>0);
    }
}
