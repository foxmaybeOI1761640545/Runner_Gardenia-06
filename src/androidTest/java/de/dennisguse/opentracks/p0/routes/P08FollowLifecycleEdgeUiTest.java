package de.dennisguse.opentracks.p0.routes;

import android.content.Intent;
import android.location.Location;
import android.os.SystemClock;
import androidx.lifecycle.Lifecycle;
import androidx.test.core.app.ActivityScenario;
import androidx.test.rule.GrantPermissionRule;
import androidx.test.rule.ServiceTestRule;
import de.dennisguse.opentracks.R;
import de.dennisguse.opentracks.TestUtil;
import de.dennisguse.opentracks.p0.P0GpsPreparationTest;
import de.dennisguse.opentracks.p0.data.*;
import de.dennisguse.opentracks.p0.recording.RecordingSession;
import de.dennisguse.opentracks.p0.routes.follow.RouteMatcher;
import de.dennisguse.opentracks.p0.routes.ui.*;
import de.dennisguse.opentracks.services.TrackRecordingService;
import de.dennisguse.opentracks.settings.PreferencesUtils;
import de.dennisguse.opentracks.util.TestEnvironmentUtils;
import java.nio.file.Files;
import java.io.File;
import java.util.List;
import org.junit.*;
import static de.dennisguse.opentracks.p0.routes.P08FollowFixtures.*;
import static org.junit.Assert.*;

/** Additional actual Activity/service edges; accepted E tests remain byte-identical. Synthetic GPS only. */
public class P08FollowLifecycleEdgeUiTest {
    @Rule public final GrantPermissionRule permissions=TestUtil.createScanPermissionRule();
    @Rule public final ServiceTestRule serviceRule=new ServiceTestRule();
    private TrackRecordingService core; private String gps,heart; private Route first,second;
    @Before public void prepare()throws Exception {
        closeActivities();TestEnvironmentUtils.resetTrackRecordingServiceAndDeleteTracks();
        new SessionStore(context).save(RecordingSession.ready());clean();
        gps=PreferencesUtils.getString(R.string.settings_sensor_gps_key,null);
        heart=PreferencesUtils.getString(R.string.settings_sensor_bluetooth_heart_rate_key,null);
        PreferencesUtils.setString(R.string.settings_sensor_gps_key,"NONE");PreferencesUtils.setString(R.string.settings_sensor_bluetooth_heart_rate_key,"NONE");
        core=((TrackRecordingService.Binder)serviceRule.bindService(new Intent(context,TrackRecordingService.class))).getService();
        first=line(1);second=route(2,List.of(new RouteSegment(List.of(point(1.4,103.9),point(1.402,103.9)))));
        repo().add(List.of(first,second),false);
    }
    @After public void cleanup()throws Exception {
        main(()->{RouteFollowController.get(context).clear();core.cancelGpsAcquisition();core.endCurrentTrack();core.setForegroundGpsPreview(false);core.stopIdleSensors();});
        closeActivities();clean();TestEnvironmentUtils.resetTrackRecordingServiceAndDeleteTracks();new SessionStore(context).save(RecordingSession.ready());
        PreferencesUtils.setString(R.string.settings_sensor_gps_key,gps);PreferencesUtils.setString(R.string.settings_sensor_bluetooth_heart_rate_key,heart);
    }
    private void start() {
        main(()->{RouteFollowController.get(context).start(first.id());core.setForegroundGpsPreview(true);P0GpsPreparationTest.fixture(core);});loaded();
        main(()->{Location fix=new Location("gps");fix.setLatitude(1.3001);fix.setLongitude(103.8);fix.setAccuracy(2);fix.setSpeed(3);fix.setTime(System.currentTimeMillis());fix.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());core.getTrackPointCreator().getSensorManager().getGpsHandler().onDataReceived(fix);});
        waitFor("Reliable progress before lifecycle edge",()->state().progress()!=null&&state().progress().status()==RouteMatcher.Status.TRACKING);
    }
    private String hash(Route route)throws Exception{return RouteCodec.sha256(Files.readAllBytes(new File(context.getFilesDir(),"route-library/routes/"+route.id()+".route").toPath()));}
    @Test public void selectingAnotherRouteClearsOldFixAndProgressWithoutChangingWorkout()throws Exception {
        String a=hash(first),b=hash(second);
        try(var screen=ActivityScenario.launch(RouteDetailActivity.intent(context,first.id()))) {
            await(RouteDetailActivity.class);main(()->{core.beginGpsAcquisition();P0GpsPreparationTest.fixture(core);});P0GpsPreparationTest.ready(core);
            var track=core.getRecordingStatus().trackId();Object creator=core.getTrackPointCreator();start();assertTrue(state().progress().completedMeters()>0);int owners=core.mapGpsOwnerCount();
            try(var next=ActivityScenario.launch(RouteDetailActivity.intent(context,second.id()).setFlags(0))) {
                var detail=await(RouteDetailActivity.class);
                waitFor("Select enabled after actual detail load",()->{boolean[] enabled={false};main(()->enabled[0]=detail.findViewById(R.id.p08_follow_select).isEnabled());return enabled[0];});
                main(()->detail.findViewById(R.id.p08_follow_select).performClick());loaded();
                assertEquals(second.id(),state().id());assertEquals(RouteFollowController.Phase.SELECTED,state().phase());assertNull(state().position());
                assertNull(state().progress().completedMeters());assertNull(state().progress().deviationMeters());assertEquals(second,state().route());
                assertTrue(core.isRecording());assertEquals(track,core.getRecordingStatus().trackId());assertSame(creator,core.getTrackPointCreator());assertEquals(owners,core.mapGpsOwnerCount());
            }
        }
        assertEquals(a,hash(first));assertEquals(b,hash(second));
    }
    @Test public void backgroundAndForegroundNeverPresentExpiredFixAsCurrentOrCreateWorkout()throws Exception {
        try(var screen=ActivityScenario.launch(RouteDetailActivity.intent(context,first.id()))) {
            await(RouteDetailActivity.class);start();double completed=state().progress().completedMeters();
            screen.moveToState(Lifecycle.State.CREATED);SystemClock.sleep(RouteMatcher.MAX_FIX_AGE_MILLIS+1500);
            screen.moveToState(Lifecycle.State.RESUMED);await(RouteDetailActivity.class);
            waitFor("Foreground clears stale fix and deviation",()->state().position()==null&&state().progress().status()==RouteMatcher.Status.WAITING_FIX&&state().progress().deviationMeters()==null);
            assertEquals(RouteFollowController.Phase.FOLLOWING,state().phase());assertEquals(completed,state().progress().completedMeters(),.01);
            assertNull(TrackRecordingService.activeTrackId(context));assertFalse(core.isRecording());assertTrue(new WorkoutRepository(context).list().isEmpty());
            assertNotNull(repo().get(first.id()));assertNotNull(repo().get(second.id()));
        }
    }
}
