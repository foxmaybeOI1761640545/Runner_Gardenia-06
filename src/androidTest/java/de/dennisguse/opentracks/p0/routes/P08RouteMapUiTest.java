package de.dennisguse.opentracks.p0.routes;

import android.app.Activity;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.test.core.app.ActivityScenario;
import de.dennisguse.opentracks.R;
import de.dennisguse.opentracks.p0.SystemThemeTestUtils;
import de.dennisguse.opentracks.p0.data.WorkoutRepository;
import de.dennisguse.opentracks.p0.map.OfflineMapRepository;
import de.dennisguse.opentracks.p0.routes.ui.*;
import de.dennisguse.opentracks.settings.PreferencesUtils;
import de.dennisguse.opentracks.ui.util.ThemeUtils;
import de.dennisguse.opentracks.util.TestEnvironmentUtils;
import org.junit.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import static de.dennisguse.opentracks.p0.routes.P08FollowFixtures.*;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.junit.Assert.*;

/** Static planned map is a secondary Activity; GPS/workout commands are forbidden. */
public class P08RouteMapUiTest {
    private File mapDirectory,backup;private ThemeUtils.Family theme;private int night;private String gps,heart;
    @Before public void before()throws Exception{
        closeActivities();TestEnvironmentUtils.resetTrackRecordingServiceAndDeleteTracks();clean();theme=PreferencesUtils.getGardeniaTheme();night=AppCompatDelegate.getDefaultNightMode();gps=PreferencesUtils.getString(R.string.settings_sensor_gps_key,null);heart=PreferencesUtils.getString(R.string.settings_sensor_bluetooth_heart_rate_key,null);PreferencesUtils.setString(R.string.settings_sensor_gps_key,"NONE");PreferencesUtils.setString(R.string.settings_sensor_bluetooth_heart_rate_key,"NONE");
        mapDirectory=new File(context.getFilesDir(),"offline-maps");backup=new File(context.getFilesDir(),"p08-preserved-maps-"+UUID.randomUUID());if(mapDirectory.exists())Files.move(mapDirectory.toPath(),backup.toPath(),StandardCopyOption.ATOMIC_MOVE);
    }
    @After public void after()throws Exception{
        closeActivities();clean();if(mapDirectory.exists())try(var paths=Files.walk(mapDirectory.toPath())){for(Path path:paths.sorted(Comparator.reverseOrder()).toList())Files.delete(path);}if(backup.exists())Files.move(backup.toPath(),mapDirectory.toPath(),StandardCopyOption.ATOMIC_MOVE);
        PreferencesUtils.setGardeniaTheme(theme);PreferencesUtils.setString(R.string.settings_sensor_gps_key,gps);PreferencesUtils.setString(R.string.settings_sensor_bluetooth_heart_rate_key,heart);main(()->AppCompatDelegate.setDefaultNightMode(night));
    }
    private org.mapsforge.core.model.BoundingBox map()throws Exception{var repository=new OfflineMapRepository(context);try(var stream=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().getContext().getAssets().open("p06/gardenia-synthetic.map")){repository.importMap(stream,"Synthetic native map");}var opened=repository.open(repository.read().current());try{return opened.boundingBox();}finally{opened.close();}}
    private Route inside(int ordinal,org.mapsforge.core.model.BoundingBox box){double lat=(box.minLatitude+box.maxLatitude)/2,lon=(box.minLongitude+box.maxLongitude)/2;return route(ordinal,List.of(new RouteSegment(List.of(point(lat,lon),point(lat+(box.maxLatitude-lat)/2,lon+(box.maxLongitude-lon)/2)))));}
    private RouteMapActivity loaded(){RouteMapActivity a=await(RouteMapActivity.class);waitFor("Static map loading",()->{boolean[] done={false};main(()->done[0]=a.findViewById(R.id.p08_map_fit).isEnabled()||a.findViewById(R.id.p08_map_progress).getVisibility()==android.view.View.GONE);return done[0];});return a;}
    private String status(RouteMapActivity a){String[] value={null};main(()->value[0]=((TextView)a.findViewById(R.id.p08_map_status)).getText().toString());return value[0];}
    @Test public void noMapStillShowsHonestPlannedGeometryWithoutWorkoutOrPosition()throws Exception{
        var data=line(1);repo().add(List.of(data),false);try(var screen=ActivityScenario.launch(RouteMapActivity.intent(context,data.id()))){var a=loaded();assertEquals(context.getString(R.string.p08_map_no_basemap),status(a));main(()->{assertEquals(2,a.offlineMap().plannedPointCount());assertEquals(1,a.offlineMap().plannedSegmentCount());assertEquals(0,a.offlineMap().segmentCount());assertEquals(1,a.offlineMap().mapView().getLayerManager().getLayers().size());});assertTrue(new WorkoutRepository(context).list().isEmpty());assertNull(de.dennisguse.opentracks.services.TrackRecordingService.activeTrackId(context));}
    }
    @Test public void insideMapRendersActualOfflineTilesAndSeparatePlannedOverlay()throws Exception{
        var data=inside(1,map());repo().add(List.of(data),false);try(var screen=ActivityScenario.launch(RouteMapActivity.intent(context,data.id()))){var a=loaded();assertEquals(context.getString(R.string.p08_map_inside),status(a));waitFor("Actual Mapsforge rendering",()->a.offlineMap().renderedTileCount()>0);main(()->assertEquals(2,a.offlineMap().mapView().getLayerManager().getLayers().size()));}
    }
    @Test public void partialMapCoverageIsExplicit()throws Exception{
        var b=map();var center=b.getCenterPoint();var data=route(1,List.of(new RouteSegment(List.of(point(center.latitude,center.longitude),point(b.maxLatitude+.01,center.longitude)))));repo().add(List.of(data),false);try(var screen=ActivityScenario.launch(RouteMapActivity.intent(context,data.id()))){assertEquals(context.getString(R.string.p08_map_partial),status(loaded()));}
    }
    @Test public void completelyOutsideMapIsExplicit()throws Exception{
        map();var data=route(1,List.of(new RouteSegment(List.of(point(40,20),point(40.01,20.01)))));repo().add(List.of(data),false);try(var screen=ActivityScenario.launch(RouteMapActivity.intent(context,data.id()))){assertEquals(context.getString(R.string.p08_map_outside),status(loaded()));}
    }
    @Test public void multipleSegmentsAndSinglePointStayDisconnected()throws Exception{
        var data=route(1,List.of(new RouteSegment(List.of(point(1.3,103.8),point(1.301,103.8))),new RouteSegment(List.of()),new RouteSegment(List.of(point(1.31,103.81)))));repo().add(List.of(data),false);try(var screen=ActivityScenario.launch(RouteMapActivity.intent(context,data.id()))){var a=loaded();main(()->{assertEquals(3,a.offlineMap().plannedPointCount());assertEquals(2,a.offlineMap().plannedSegmentCount());assertEquals(0,a.offlineMap().segmentCount());});}
    }
    @Test public void dragZoomRecreateFitAndDestroyReleaseMapResources()throws Exception{
        var data=inside(1,map());repo().add(List.of(data),false);try(var screen=ActivityScenario.launch(RouteMapActivity.intent(context,data.id()))){var old=loaded();onView(withId(R.id.p06_zoom_in)).perform(click());onView(withId(R.id.p08_map_container)).perform(swipeLeft());byte[] zoom={0};double[] lat={0},lon={0};main(()->{var p=old.offlineMap().mapView().getModel().mapViewPosition;zoom[0]=p.getZoomLevel();lat[0]=p.getCenter().latitude;lon[0]=p.getCenter().longitude;});screen.recreate();var now=loaded();main(()->{assertNull(old.offlineMap().mapView());var p=now.offlineMap().mapView().getModel().mapViewPosition;assertEquals(zoom[0],p.getZoomLevel());assertEquals(lat[0],p.getCenter().latitude,.000001);assertEquals(lon[0],p.getCenter().longitude,.000001);});onView(withId(R.id.p08_map_fit)).perform(click());screen.close();main(()->assertNull(now.offlineMap().mapView()));}
    }
    @Test public void detailMapSystemBackReturnsToExactDetail()throws Exception{
        var data=line(1);repo().add(List.of(data),false);try(var screen=ActivityScenario.launch(RouteDetailActivity.intent(context,data.id()))){var detail=await(RouteDetailActivity.class);waitFor("Detail map enabled",()->{boolean[] enabled={false};main(()->enabled[0]=detail.findViewById(R.id.p08_detail_map).isEnabled());return enabled[0];});onView(withId(R.id.p08_detail_map)).perform(click());loaded();SystemThemeTestUtils.shell("input keyevent 4");assertSame(detail,await(RouteDetailActivity.class));assertTrue(new WorkoutRepository(context).list().isEmpty());}
    }
    @Test public void nativeStaticMapEightPalettes()throws Exception{
        var data=inside(1,map());repo().add(List.of(data),false);var captures=new org.json.JSONArray();for(var family:ThemeUtils.Family.values())for(int mode:new int[]{1,2}){PreferencesUtils.setGardeniaTheme(family);main(()->AppCompatDelegate.setDefaultNightMode(mode));try(var screen=ActivityScenario.launch(RouteMapActivity.intent(context,data.id()))){var a=loaded();waitFor("Rendered fixture",()->a.offlineMap().renderedTileCount()>0);capture("p08-map-"+family.id+(mode==2?"-dark":"-light"),captures,family.id,mode);}}proof("p08-map",captures);
    }
}
