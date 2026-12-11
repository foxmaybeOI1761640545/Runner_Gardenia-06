package de.dennisguse.opentracks.p0.routes;

import android.app.Activity;
import android.content.Intent;
import android.location.Location;
import android.os.SystemClock;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.test.core.app.ActivityScenario;
import androidx.test.rule.ServiceTestRule;
import androidx.test.rule.GrantPermissionRule;
import de.dennisguse.opentracks.R;
import de.dennisguse.opentracks.TestUtil;
import de.dennisguse.opentracks.p0.P0GpsPreparationTest;
import de.dennisguse.opentracks.p0.app.*;
import de.dennisguse.opentracks.p0.data.*;
import de.dennisguse.opentracks.p0.recording.RecordingSession;
import de.dennisguse.opentracks.p0.routes.follow.RouteMatcher;
import de.dennisguse.opentracks.p0.routes.ui.*;
import de.dennisguse.opentracks.sensors.driver.*;
import de.dennisguse.opentracks.services.TrackRecordingService;
import de.dennisguse.opentracks.settings.PreferencesUtils;
import de.dennisguse.opentracks.ui.util.ThemeUtils;
import de.dennisguse.opentracks.util.TestEnvironmentUtils;
import org.junit.*;
import java.util.*;
import static de.dennisguse.opentracks.p0.routes.P08FollowFixtures.*;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static org.junit.Assert.*;

/** Actual Activities and ONE original service; all GPS/BLE inputs here are synthetic, not hardware evidence. */
public class P08RouteFollowUiTest {
    @Rule public final GrantPermissionRule permissions=TestUtil.createScanPermissionRule();
    @Rule public final ServiceTestRule serviceRule=new ServiceTestRule();
    private TrackRecordingService core;private Route data;private ThemeUtils.Family theme;private int night;private String gps,heart;
    @Before public void before()throws Exception{
        closeActivities();TestEnvironmentUtils.resetTrackRecordingServiceAndDeleteTracks();new SessionStore(context).save(RecordingSession.ready());clean();theme=PreferencesUtils.getGardeniaTheme();night=AppCompatDelegate.getDefaultNightMode();gps=PreferencesUtils.getString(R.string.settings_sensor_gps_key,null);heart=PreferencesUtils.getString(R.string.settings_sensor_bluetooth_heart_rate_key,null);PreferencesUtils.setString(R.string.settings_sensor_gps_key,"NONE");PreferencesUtils.setString(R.string.settings_sensor_bluetooth_heart_rate_key,"NONE");core=((TrackRecordingService.Binder)serviceRule.bindService(new Intent(context,TrackRecordingService.class))).getService();data=line(1);repo().add(List.of(data),false);
    }
    @After public void after()throws Exception{
        main(()->{RouteFollowController.get(context).clear();core.cancelGpsAcquisition();core.endCurrentTrack();core.setForegroundGpsPreview(false);core.stopIdleSensors();});closeActivities();clean();TestEnvironmentUtils.resetTrackRecordingServiceAndDeleteTracks();new SessionStore(context).save(RecordingSession.ready());PreferencesUtils.setGardeniaTheme(theme);PreferencesUtils.setString(R.string.settings_sensor_gps_key,gps);PreferencesUtils.setString(R.string.settings_sensor_bluetooth_heart_rate_key,heart);main(()->AppCompatDelegate.setDefaultNightMode(night));
    }
    private void preview(){main(()->{core.setForegroundGpsPreview(true);P0GpsPreparationTest.fixture(core);});}
    private void fix(double latitude,float accuracy){main(()->{Location location=new Location("gps");location.setLatitude(latitude);location.setLongitude(103.8);location.setAccuracy(accuracy);location.setSpeed(3);location.setTime(System.currentTimeMillis());location.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());core.getTrackPointCreator().getSensorManager().getGpsHandler().onDataReceived(location);});}
    private void start(){main(()->RouteFollowController.get(context).start(data.id()));loaded();waitFor("Follow phase",()->state().phase()==RouteFollowController.Phase.FOLLOWING);preview();fix(1.3001,2);waitFor("Interior projection from existing GPS",()->state().progress()!=null&&state().progress().status()==RouteMatcher.Status.TRACKING);}
    private void assertIdle(){assertFalse(core.isRecording());assertNull(TrackRecordingService.activeTrackId(context));assertTrue(new WorkoutRepository(context).list().isEmpty());}
    @Test public void selectAndStartReusePreviewWithoutCreatingTrackOrGpsOwner()throws Exception{
        try(var screen=ActivityScenario.launch(RouteDetailActivity.intent(context,data.id()))){await(RouteDetailActivity.class);main(()->RouteFollowController.get(context).select(data.id()));loaded();assertEquals(RouteFollowController.Phase.SELECTED,state().phase());assertIdle();int owners=core.mapGpsOwnerCount();start();assertEquals(owners,core.mapGpsOwnerCount());assertTrue(state().progress().completedMeters()>5);assertTrue(state().progress().completedMeters()<20);assertTrue(state().progress().deviationMeters()<.1);assertIdle();}
    }
    @Test public void pauseFreezesProgressResumeUsesFreshGpsAndEndRetainsRoute()throws Exception{
        try(var screen=ActivityScenario.launch(RouteDetailActivity.intent(context,data.id()))){await(RouteDetailActivity.class);start();double before=state().progress().completedMeters();main(()->RouteFollowController.get(context).pause());fix(1.3002,2);SystemClock.sleep(1300);assertEquals(RouteFollowController.Phase.PAUSED,state().phase());assertEquals(before,state().progress().completedMeters(),.01);main(()->RouteFollowController.get(context).start(data.id()));fix(1.30022,2);waitFor("Resumed progress",()->state().progress().completedMeters()>before+5);main(()->RouteFollowController.get(context).end());assertEquals(RouteFollowController.Phase.ENDED,state().phase());assertNotNull(repo().get(data.id()));assertIdle();}
    }
    @Test public void gpsLossHoldsReliableProgressAndRemovesStaleDeviation()throws Exception{
        try(var screen=ActivityScenario.launch(RouteDetailActivity.intent(context,data.id()))){await(RouteDetailActivity.class);start();double distance=state().progress().completedMeters();waitFor("Preview expires honestly",()->state().progress().status()==RouteMatcher.Status.WAITING_FIX&&state().progress().deviationMeters()==null);assertEquals(distance,state().progress().completedMeters(),.01);fix(1.3002,2);waitFor("GPS recovery",()->state().progress().status()==RouteMatcher.Status.TRACKING&&state().progress().completedMeters()>distance);assertIdle();}
    }
    @Test public void activityRecreationRetainsFollowingAndGeometryWithoutWorkout()throws Exception{
        try(var screen=ActivityScenario.launch(RouteDetailActivity.intent(context,data.id()))){await(RouteDetailActivity.class);start();double distance=state().progress().completedMeters();var shape=state().geometry();screen.recreate();await(RouteDetailActivity.class);assertEquals(RouteFollowController.Phase.FOLLOWING,state().phase());assertSame(shape,state().geometry());assertEquals(distance,state().progress().completedMeters(),.01);assertIdle();}
    }
    @Test public void followPauseAndEndNeverPauseOrEndFormalWorkout()throws Exception{
        try(var screen=ActivityScenario.launch(RouteDetailActivity.intent(context,data.id()))){await(RouteDetailActivity.class);main(()->{core.beginGpsAcquisition();P0GpsPreparationTest.fixture(core);});P0GpsPreparationTest.ready(core);assertTrue(core.isRecording());var track=core.getRecordingStatus().trackId();Object creator=core.getTrackPointCreator();start();main(()->RouteFollowController.get(context).pause());assertTrue(core.isRecording());assertEquals(track,core.getRecordingStatus().trackId());main(()->RouteFollowController.get(context).end());assertTrue(core.isRecording());assertSame(creator,core.getTrackPointCreator());assertNotNull(repo().get(data.id()));}
    }
    @Test public void fourRootSwitchesPreserveFollowGpsAndSyntheticBleRecording()throws Exception{
        try(var screen=ActivityScenario.launch(P0Activity.class)){await(P0Activity.class);main(()->{core.beginGpsAcquisition();P0GpsPreparationTest.fixture(core);});P0GpsPreparationTest.ready(core);assertTrue(core.isRecording());var track=core.getRecordingStatus().trackId();Object creator=core.getTrackPointCreator();start();main(()->{var h=core.getTrackPointCreator().getSensorManager().getHeartRateHandler();h.onConnected("AA:BB:CC:DD:EE:FF","Synthetic P08 strap");h.onConnectionStateChanged(BleConnectionSession.State.CONNECTED);});int index=0;for(int tab:new int[]{R.id.p0_all_history,R.id.p03_settings,R.id.p04_nav_heart,R.id.p04_nav_run}){onView(withId(tab)).perform(click());fix(1.30015+.00003*index,2);final int bpm=142+index++;main(()->{var h=core.getTrackPointCreator().getSensorManager().getHeartRateHandler();h.onDataReceived(new de.dennisguse.opentracks.data.models.HeartRate(bpm,new de.dennisguse.opentracks.data.models.HeartRateSample(null,null,null,true,12,List.of(1024))));});assertEquals(RouteFollowController.Phase.FOLLOWING,state().phase());assertTrue(core.isRecording());assertEquals(track,core.getRecordingStatus().trackId());assertSame(creator,core.getTrackPointCreator());assertEquals(bpm,core.getHeartRatePreview().value().getBPM(),0);}assertTrue(state().progress().completedMeters()>0);}
    }
    @Test public void deletingSelectedRouteClearsFollowingAndRetainsActiveWorkout()throws Exception{
        try(var screen=ActivityScenario.launch(RouteDetailActivity.intent(context,data.id()))){var detail=await(RouteDetailActivity.class);main(()->{core.beginGpsAcquisition();P0GpsPreparationTest.fixture(core);});P0GpsPreparationTest.ready(core);var track=core.getRecordingStatus().trackId();start();waitFor("Delete enabled",()->{boolean[] value={false};main(()->value[0]=detail.findViewById(R.id.p08_detail_delete).isEnabled());return value[0];});onView(withId(R.id.p08_detail_delete)).perform(click());onView(withId(android.R.id.button1)).inRoot(isDialog()).perform(click());waitFor("Selected route cleared",()->state().phase()==RouteFollowController.Phase.NONE);waitFor("Delete completed",()->detail.isFinishing()||detail.isDestroyed());assertNull(repo().get(data.id()));assertTrue(core.isRecording());assertEquals(track,core.getRecordingStatus().trackId());}
    }
    @Test public void staticPageWhileFollowingAddsNoMapGpsOwnerAndSharesExistingFreshPosition()throws Exception{
        try(var detail=ActivityScenario.launch(RouteDetailActivity.intent(context,data.id()))){await(RouteDetailActivity.class);start();int owners=core.mapGpsOwnerCount();try(var screen=ActivityScenario.launch(RouteMapActivity.intent(context,data.id()))){var a=await(RouteMapActivity.class);waitFor("Existing fresh preview on static map",()->{boolean[] ready={false};main(()->ready[0]=a.findViewById(R.id.p08_map_locate).isEnabled());return ready[0];});main(()->{assertEquals(0,a.offlineMap().segmentCount());assertEquals("Planned layer + real GPS accuracy + real GPS marker; no basemap",3,a.offlineMap().mapView().getLayerManager().getLayers().size());});assertEquals(owners,core.mapGpsOwnerCount());assertEquals(RouteFollowController.Phase.FOLLOWING,state().phase());assertIdle();}}
    }
    @Test public void nativeFollowingHomeAndDetailsEightPalettes()throws Exception{
        var captures=new org.json.JSONArray();for(var family:ThemeUtils.Family.values())for(int mode:new int[]{1,2}){PreferencesUtils.setGardeniaTheme(family);main(()->{RouteFollowController.get(context).clear();AppCompatDelegate.setDefaultNightMode(mode);});String suffix=family.id+(mode==2?"-dark":"-light");try(var home=ActivityScenario.launch(P0Activity.class)){await(P0Activity.class);start();capture("p08-follow-home-"+suffix,captures,family.id,mode);try(var detail=ActivityScenario.launch(RouteDetailActivity.intent(context,data.id()))){await(RouteDetailActivity.class);capture("p08-follow-detail-"+suffix,captures,family.id,mode);}}}proof("p08-follow",captures);
    }
}
