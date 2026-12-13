package de.dennisguse.opentracks.p0.app;

import android.content.Context;
import android.os.SystemClock;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.lifecycle.ViewModelProvider;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.platform.app.InstrumentationRegistry;
import de.dennisguse.opentracks.R;
import de.dennisguse.opentracks.data.*;
import de.dennisguse.opentracks.data.models.*;
import de.dennisguse.opentracks.p0.P0UiCapture;
import de.dennisguse.opentracks.p0.P05HistoryFixtures;
import de.dennisguse.opentracks.p0.data.*;
import de.dennisguse.opentracks.p0.map.*;
import de.dennisguse.opentracks.p0.recording.RecordingSession;
import de.dennisguse.opentracks.services.TrackRecordingService;
import de.dennisguse.opentracks.settings.*;
import de.dennisguse.opentracks.ui.util.ThemeUtils;
import de.dennisguse.opentracks.util.TestEnvironmentUtils;
import java.io.*;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.*;
import static org.junit.Assert.*;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.matcher.ViewMatchers.withId;

/** Synthetic saved workouts only. All native screenshots require subsequent pixel review. */
public class P081HistoryVisualizationTest {
    private final Context context=ApplicationProvider.getApplicationContext();
    private File maps,backup;private ThemeUtils.Family theme;private int night;private UnitSystem units;private String gps,heart;
    @Before public void before()throws Exception{
        TestEnvironmentUtils.resetTrackRecordingServiceAndDeleteTracks();new SessionStore(context).save(RecordingSession.ready());
        theme=PreferencesUtils.getGardeniaTheme();night=AppCompatDelegate.getDefaultNightMode();units=PreferencesUtils.getUnitSystem();
        gps=PreferencesUtils.getString(R.string.settings_sensor_gps_key,null);heart=PreferencesUtils.getString(R.string.settings_sensor_bluetooth_heart_rate_key,null);
        PreferencesUtils.setString(R.string.settings_sensor_gps_key,"NONE");PreferencesUtils.setString(R.string.settings_sensor_bluetooth_heart_rate_key,"NONE");
        maps=new File(context.getFilesDir(),"offline-maps");backup=new File(context.getFilesDir(),"p081-preserved-"+UUID.randomUUID());
        if(maps.exists())Files.move(maps.toPath(),backup.toPath(),StandardCopyOption.ATOMIC_MOVE);
    }
    @After public void after()throws Exception{
        if(maps.exists())try(var paths=Files.walk(maps.toPath())){for(var path:paths.sorted(Comparator.reverseOrder()).toList())Files.delete(path);}
        if(backup.exists())Files.move(backup.toPath(),maps.toPath(),StandardCopyOption.ATOMIC_MOVE);
        PreferencesUtils.setGardeniaTheme(theme);PreferencesUtils.setUnit(units);PreferencesUtils.setString(R.string.settings_sensor_gps_key,gps);PreferencesUtils.setString(R.string.settings_sensor_bluetooth_heart_rate_key,heart);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->AppCompatDelegate.setDefaultNightMode(night));
    }
    private Track.Id workout(String name){
        var id=P05HistoryFixtures.create(context,name,false);var store=new ContentProviderUtils(context);var time=Instant.parse("2026-11-09T02:00:00Z");
        store.insertTrackPoint(TrackPoint.createSegmentStartManualWithTime(time),id);
        for(int i=0;i<2;i++){
            store.insertTrackPoint(new TrackPoint(TrackPoint.Type.TRACKPOINT,new Position(time.plusSeconds(i),1.3+i*.00001,103.8,Distance.of(2),null,null,null,Speed.of(3+i))),id);
            new HeartRateRepository(context).insert(id,new HeartRate(70+i*20,new HeartRateSample(time.plusSeconds(i),"synthetic","P081 synthetic strap",true,null,List.of())));
        }
        saveStats(id);return id;
    }
    private Track.Id visualWorkout(){
        var id=P05HistoryFixtures.create(context,"P081 eight-theme synthetic",false);var store=new ContentProviderUtils(context);var time=Instant.parse("2026-11-09T02:00:00Z");
        store.insertTrackPoint(TrackPoint.createSegmentStartManualWithTime(time),id);
        for(int i=0;i<80;i++){
            double angle=i*Math.PI*1.7/79;
            store.insertTrackPoint(new TrackPoint(TrackPoint.Type.TRACKPOINT,new Position(time.plusSeconds(i),1.3+.0004*Math.sin(angle),103.8+.0004*Math.cos(angle),Distance.of(2),null,null,null,Speed.of(3+2*Math.sin(i*.2)))),id);
            new HeartRateRepository(context).insert(id,new HeartRate(90+i%60,new HeartRateSample(time.plusSeconds(i),"synthetic","P081 synthetic strap",true,null,List.of())));
        }
        store.insertTrackPoint(new TrackPoint(TrackPoint.Type.SEGMENT_END_MANUAL,time.plusSeconds(80)),id);saveStats(id);return id;
    }
    private void saveStats(Track.Id id){
        var store=new ContentProviderUtils(context);var points=new ArrayList<TrackPoint>();new WorkoutRepository(context).forEachPoint(id,points::add);
        var saved=store.getTrack(id);var stats=new de.dennisguse.opentracks.data.statistics.TrackStatisticsUpdater(points).getTrackStatistics();
        store.updateTrack(new Track(saved.id(),saved.uuid(),saved.name(),saved.description(),saved.activityTypeLocalized(),saved.activityType(),saved.zoneOffset(),stats));
    }
    private P0HistoryViewModel.Visualization loaded(ActivityScenario<P0HistoryActivity> screen){
        AtomicReference<P0HistoryViewModel.Visualization> value=new AtomicReference<>();
        long end=SystemClock.uptimeMillis()+20000;
        do{screen.onActivity(a->{var m=new ViewModelProvider(a).get(P0HistoryViewModel.class);if(!m.state().getValue().loading())value.set(m.visualization().getValue());});if(value.get()!=null&&!value.get().loading())return value.get();SystemClock.sleep(50);}while(SystemClock.uptimeMillis()<end);
        throw new AssertionError("History visualization did not load");
    }
    private OfflineMapView mapView(P0HistoryActivity a){var parent=(FrameLayout)a.findViewById(R.id.p081_route_container);return parent.getChildCount()>1?(OfflineMapView)parent.getChildAt(1):null;}
    private void rendered(ActivityScenario<P0HistoryActivity> screen){long end=SystemClock.uptimeMillis()+20000;boolean[] ok={false};do{screen.onActivity(a->{var map=mapView(a);ok[0]=map!=null&&map.renderedTileCount()>0;});if(ok[0])return;SystemClock.sleep(100);}while(SystemClock.uptimeMillis()<end);fail("Real offline tiles did not render");}
    private OfflineMapRepository.Entry installMap()throws Exception{var repository=new OfflineMapRepository(context);try(var input=InstrumentationRegistry.getInstrumentation().getContext().getAssets().open("p06/gardenia-synthetic.map")){return repository.importMap(input,"P081 synthetic offline map").current();}}
    @Test public void standaloneRouteSpeedAndOriginalHeartSurviveRotationWithoutGps(){
        var id=workout("P081 standalone synthetic");var before=new WorkoutRepository(context).find(id);
        try(ActivityScenario<P0HistoryActivity> screen=ActivityScenario.launch(P0HistoryActivity.intent(context,id.id()))){var data=loaded(screen);assertEquals(2,data.route().size());assertFalse(data.speed().isEmpty());assertNull(data.mapName());
            screen.onActivity(a->{assertNull(mapView(a));assertEquals(View.VISIBLE,a.findViewById(R.id.p081_route).getVisibility());assertFalse(new ViewModelProvider(a).get(P0HistoryViewModel.class).chartPoints().getValue().isEmpty());});
            screen.recreate();assertEquals(data.route(),loaded(screen).route());assertEquals(before,new WorkoutRepository(context).find(id));assertNull(TrackRecordingService.activeTrackId(context));
        }
    }
    @Test public void fullMapAndOtherInstalledCandidateDoNotChangeGlobalSelection()throws Exception{
        var good=installMap();var bad=installMap();Files.write(new File(maps,bad.id()+".map").toPath(),new byte[]{0,1,2});
        var id=workout("P081 map synthetic");try(ActivityScenario<P0HistoryActivity> screen=ActivityScenario.launch(P0HistoryActivity.intent(context,id.id()))){assertNotNull(loaded(screen).mapName());rendered(screen);assertEquals(bad.id(),new OfflineMapRepository(context).read().selected());screen.onActivity(a->assertEquals(1,mapView(a).segmentCount()));assertNull(TrackRecordingService.activeTrackId(context));}
        assertTrue(new File(maps,good.id()+".map").isFile());
    }
    @Test public void partialMapUsesCompleteStandaloneRoute()throws Exception{
        installMap();var id=workout("P081 partial map synthetic");var store=new ContentProviderUtils(context);
        store.insertTrackPoint(new TrackPoint(TrackPoint.Type.SEGMENT_START_AUTOMATIC,new Position(Instant.parse("2026-11-09T02:01:00Z"),40d,20d,Distance.of(2),null,null,null,null)),id);
        try(ActivityScenario<P0HistoryActivity> screen=ActivityScenario.launch(P0HistoryActivity.intent(context,id.id()))){var data=loaded(screen);assertNull(data.mapName());assertEquals(3,data.route().size());assertTrue(data.route().get(2).breakBefore());screen.onActivity(a->assertNull(mapView(a)));}
    }
    @Test public void emptyGpsWithBleSpeedAndUnitChangeStillShowsSpeed(){
        var id=P05HistoryFixtures.create(context,"P081 indoor BLE synthetic",false);var store=new ContentProviderUtils(context);
        for(int i=0;i<3;i++)store.insertTrackPoint(new TrackPoint(TrackPoint.Type.TRACKPOINT,Position.of(Instant.EPOCH.plusSeconds(i)).with(Speed.of(5))),id);
        PreferencesUtils.setUnit(UnitSystem.METRIC);
        try(ActivityScenario<P0HistoryActivity> screen=ActivityScenario.launch(P0HistoryActivity.intent(context,id.id()))){var metric=loaded(screen);assertTrue(metric.route().isEmpty());assertEquals(18,metric.speed().get(1).speed(),0);
            screen.onActivity(a->assertEquals(context.getString(R.string.p081_route_empty),((TextView)a.findViewById(R.id.p081_route_status)).getText().toString()));
            PreferencesUtils.setUnit(UnitSystem.IMPERIAL_FEET);screen.recreate();var imperial=loaded(screen);assertEquals(Speed.of(5).to(UnitSystem.IMPERIAL_FEET),imperial.speed().get(1).speed(),0);
        }
    }
    @Test public void accumulatedClockExcludesPauseAndEstimatesStayDisconnected(){
        var id=P05HistoryFixtures.create(context,"P081 paused synthetic",false);var store=new ContentProviderUtils(context);
        store.insertTrackPoint(new TrackPoint(TrackPoint.Type.SEGMENT_START_MANUAL,Instant.EPOCH),id);
        store.insertTrackPoint(new TrackPoint(TrackPoint.Type.TRACKPOINT,new Position(Instant.EPOCH.plusSeconds(1),0d,0d,null,null,null,null,null)),id);
        store.insertTrackPoint(new TrackPoint(TrackPoint.Type.TRACKPOINT,new Position(Instant.EPOCH.plusSeconds(2),.00001,0d,null,null,null,null,null)),id);
        store.insertTrackPoint(new TrackPoint(TrackPoint.Type.SEGMENT_END_MANUAL,Instant.EPOCH.plusSeconds(3)),id);
        store.insertTrackPoint(new TrackPoint(TrackPoint.Type.SEGMENT_START_MANUAL,Instant.EPOCH.plusSeconds(100)),id);
        store.insertTrackPoint(new TrackPoint(TrackPoint.Type.TRACKPOINT,new Position(Instant.EPOCH.plusSeconds(101),.00002,0d,null,null,null,null,null)),id);
        store.insertTrackPoint(new TrackPoint(TrackPoint.Type.TRACKPOINT,new Position(Instant.EPOCH.plusSeconds(102),.00003,0d,null,null,null,null,null)),id);
        try(ActivityScenario<P0HistoryActivity> screen=ActivityScenario.launch(P0HistoryActivity.intent(context,id.id()))){var data=loaded(screen);assertTrue(data.estimated());assertEquals(5000,data.speed().get(data.speed().size()-1).timeOrDistance(),0);assertTrue(data.route().get(2).breakBefore());assertEquals(4,data.speed().size());assertNull(data.speed().get(2).speed());}
    }
    @Test public void rapidSelectionCannotPublishOldGeometryOrHeartData(){
        var first=workout("P081 first synthetic");var second=P05HistoryFixtures.create(context,"P081 second empty synthetic",false);
        try(ActivityScenario<P0HistoryActivity> screen=ActivityScenario.launch(P0HistoryActivity.intent(context,first.id()))){screen.onActivity(a->{var m=new ViewModelProvider(a).get(P0HistoryViewModel.class);for(int i=0;i<10;i++){m.open(first.id());m.open(second.id());}});var result=loaded(screen);assertTrue(result.route().isEmpty());assertTrue(result.speed().isEmpty());screen.onActivity(a->{var m=new ViewModelProvider(a).get(P0HistoryViewModel.class);assertEquals(second,m.state().getValue().selected().track().id());assertTrue(m.chartPoints().getValue().isEmpty());});}
    }
    @Test public void allEightThemesCaptureActualMapFallbackSpeedAndHeart()throws Exception{
        var id=visualWorkout();var entry=installMap();
        for(var family:ThemeUtils.Family.values())for(int mode:new int[]{1,2}){
            PreferencesUtils.setGardeniaTheme(family);InstrumentationRegistry.getInstrumentation().runOnMainSync(()->AppCompatDelegate.setDefaultNightMode(mode));
            String prefix="p081-"+family.id+(mode==2?"-dark":"-light");
            final int expectedMode=mode;
            try(ActivityScenario<P0HistoryActivity> screen=ActivityScenario.launch(P0HistoryActivity.intent(context,id.id()))){loaded(screen);rendered(screen);screen.onActivity(a->{assertEquals(family,PreferencesUtils.getGardeniaTheme());assertEquals(expectedMode==2?android.content.res.Configuration.UI_MODE_NIGHT_YES:android.content.res.Configuration.UI_MODE_NIGHT_NO,a.getResources().getConfiguration().uiMode&android.content.res.Configuration.UI_MODE_NIGHT_MASK);});onView(withId(R.id.p081_route_container)).perform(scrollTo());P0UiCapture.save(prefix+"-map");onView(withId(R.id.p081_speed_chart)).perform(scrollTo());P0UiCapture.save(prefix+"-speed");onView(withId(R.id.p03_history_chart)).perform(scrollTo());P0UiCapture.save(prefix+"-heart");}
            File file=new File(maps,entry.id()+".map"),hidden=new File(maps,entry.id()+".hidden");Files.move(file.toPath(),hidden.toPath());
            try(ActivityScenario<P0HistoryActivity> screen=ActivityScenario.launch(P0HistoryActivity.intent(context,id.id()))){assertNull(loaded(screen).mapName());onView(withId(R.id.p081_route_container)).perform(scrollTo());P0UiCapture.save(prefix+"-standalone");}finally{Files.move(hidden.toPath(),file.toPath());}
        }
    }
}
