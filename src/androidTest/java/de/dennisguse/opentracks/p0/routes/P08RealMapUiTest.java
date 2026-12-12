package de.dennisguse.opentracks.p0.routes;

import android.content.Intent;
import android.location.Location;
import android.os.SystemClock;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.rule.GrantPermissionRule;
import androidx.test.rule.ServiceTestRule;
import de.dennisguse.opentracks.R;
import de.dennisguse.opentracks.TestUtil;
import de.dennisguse.opentracks.p0.P0GpsPreparationTest;
import de.dennisguse.opentracks.p0.app.P0Activity;
import de.dennisguse.opentracks.p0.app.RouteMapView;
import de.dennisguse.opentracks.p0.data.SessionStore;
import de.dennisguse.opentracks.p0.data.WorkoutRepository;
import de.dennisguse.opentracks.p0.map.*;
import de.dennisguse.opentracks.p0.recording.RecordingSession;
import de.dennisguse.opentracks.p0.routes.follow.RouteMatcher;
import de.dennisguse.opentracks.p0.routes.ui.*;
import de.dennisguse.opentracks.services.TrackRecordingService;
import de.dennisguse.opentracks.settings.PreferencesUtils;
import de.dennisguse.opentracks.ui.util.ThemeUtils;
import de.dennisguse.opentracks.util.TestEnvironmentUtils;
import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import org.json.*;
import org.junit.*;
import org.mapsforge.core.model.LatLong;
import org.mapsforge.map.reader.MapFile;
import static de.dennisguse.opentracks.p0.routes.P08FollowFixtures.*;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.junit.Assert.*;

/** Original 100 MB Mapsforge file + synthetic GPX/GPS. No assertion of physical GNSS/BLE. */
public class P08RealMapUiTest {
    private static final String SHA="5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e";
    private static final long BYTES=105834033;
    @Rule public final GrantPermissionRule permissions=TestUtil.createScanPermissionRule();
    @Rule public final ServiceTestRule serviceRule=new ServiceTestRule();
    private File original,mapDirectory,backup;
    private TrackRecordingService core;
    private ThemeUtils.Family theme;
    private int night;
    private String gps,heart,flight;
    private org.mapsforge.core.model.BoundingBox bounds;
    @Before public void before()throws Exception{
        closeActivities();TestEnvironmentUtils.resetTrackRecordingServiceAndDeleteTracks();new SessionStore(context).save(RecordingSession.ready());clean();
        theme=PreferencesUtils.getGardeniaTheme();night=AppCompatDelegate.getDefaultNightMode();gps=PreferencesUtils.getString(R.string.settings_sensor_gps_key,null);heart=PreferencesUtils.getString(R.string.settings_sensor_bluetooth_heart_rate_key,null);
        PreferencesUtils.setGardeniaTheme(ThemeUtils.Family.PRECISION);main(()->AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO));
        PreferencesUtils.setString(R.string.settings_sensor_gps_key,"NONE");PreferencesUtils.setString(R.string.settings_sensor_bluetooth_heart_rate_key,"NONE");
        core=((TrackRecordingService.Binder)serviceRule.bindService(new Intent(context,TrackRecordingService.class))).getService();
        mapDirectory=new File(context.getFilesDir(),"offline-maps");backup=new File(context.getFilesDir(),"p08-real-preserved-"+UUID.randomUUID());
        if(mapDirectory.exists())Files.move(mapDirectory.toPath(),backup.toPath(),StandardCopyOption.ATOMIC_MOVE);
        original=File.createTempFile("p08-original-",".map",context.getCacheDir());
        try(var input=InstrumentationRegistry.getInstrumentation().getContext().getAssets().open("p061/real.map");var output=new FileOutputStream(original)){input.transferTo(output);}
        assertEquals(BYTES,original.length());assertEquals(SHA,hash(original));
        var reader=new MapFile(original);try{bounds=reader.boundingBox();}finally{reader.close();}
        flight=shell("settings get global airplane_mode_on").strip();shell("cmd connectivity airplane-mode enable");assertEquals("1",shell("settings get global airplane_mode_on").strip());
    }
    @After public void after()throws Exception{
        closeActivities();
        if(core!=null)main(()->{RouteFollowController.get(context).clear();core.cancelGpsAcquisition();core.endCurrentTrack();core.setForegroundGpsPreview(false);core.stopIdleSensors();});
        clean();
        if(original!=null&&original.isFile()){assertEquals(BYTES,original.length());assertEquals("Original test source unchanged",SHA,hash(original));assertTrue(original.delete());}
        if(mapDirectory!=null&&mapDirectory.exists())try(var paths=Files.walk(mapDirectory.toPath())){for(Path p:paths.sorted(Comparator.reverseOrder()).toList())Files.delete(p);}
        if(backup!=null&&backup.exists())Files.move(backup.toPath(),mapDirectory.toPath(),StandardCopyOption.ATOMIC_MOVE);
        if(flight!=null)shell("cmd connectivity airplane-mode "+(flight.equals("1")?"enable":"disable"));
        TestEnvironmentUtils.resetTrackRecordingServiceAndDeleteTracks();new SessionStore(context).save(RecordingSession.ready());
        PreferencesUtils.setString(R.string.settings_sensor_gps_key,gps);PreferencesUtils.setString(R.string.settings_sensor_bluetooth_heart_rate_key,heart);PreferencesUtils.setGardeniaTheme(theme);main(()->AppCompatDelegate.setDefaultNightMode(night));
    }
    private String shell(String command)throws Exception{try(var fd=InstrumentationRegistry.getInstrumentation().getUiAutomation().executeShellCommand(command);var input=new FileInputStream(fd.getFileDescriptor());var bytes=new ByteArrayOutputStream()){input.transferTo(bytes);return bytes.toString(java.nio.charset.StandardCharsets.UTF_8);}}
    private String hash(File file)throws Exception{var digest=MessageDigest.getInstance("SHA-256");try(var input=new FileInputStream(file)){byte[] buffer=new byte[65536];int n;while((n=input.read(buffer))!=-1)digest.update(buffer,0,n);}return HexFormat.of().formatHex(digest.digest());}
    private void importMap()throws Exception{try(var input=new FileInputStream(original)){new OfflineMapRepository(context).importMap(input,"Original recovered OSM map");}}
    private Route coast(int ordinal){return route(ordinal,List.of(new RouteSegment(List.of(new RoutePoint(23.1291,113.2644,12.0,Map.of("name","Test start")),point(23.1297,113.2644))),new RouteSegment(List.of()),new RouteSegment(List.of(new RoutePoint(23.1310,113.2660,12.0,Map.of("name","Test checkpoint")),point(23.1316,113.2660)))));}
    private RouteMapActivity ready(){var a=await(RouteMapActivity.class);waitFor("Original static route loaded",()->{boolean[] ok={false};main(()->ok[0]=a.findViewById(R.id.p08_map_fit).isEnabled());return ok[0];});main(()->{var credit=(TextView)a.findViewById(R.id.p08_map_credit);assertEquals(context.getString(R.string.p06_map_credit),credit.getText().toString());assertTrue("Map attribution must remain visible",credit.getGlobalVisibleRect(new android.graphics.Rect()));});return a;}
    private void settled(OfflineMapView map){
        long until=SystemClock.elapsedRealtime()+45000;
        while(SystemClock.elapsedRealtime()<until){boolean[] done={false};main(()->{var v=map.diagnosticViewport();if(v!=null){var tiles=v.tiles().stream().filter(t->bounds.intersects(t.tile().getBoundingBox())).toList();done[0]=!tiles.isEmpty()&&tiles.stream().allMatch(OfflineMapView.TileState::cached);}});if(done[0]){SystemClock.sleep(300);return;}SystemClock.sleep(100);}
        fail("Every visible original-map-supported tile must be cached before capture");
    }
    private String text(RouteMapActivity a,int id){String[] value={null};main(()->value[0]=((TextView)a.findViewById(id)).getText().toString());return value[0];}
    private boolean locateEnabled(RouteMapActivity a){boolean[] value={false};main(()->value[0]=a.findViewById(R.id.p08_map_locate).isEnabled());return value[0];}
    private LatLong center(OfflineMapView map){LatLong[] value={null};main(()->value[0]=map.mapView().getModel().mapViewPosition.getCenter());return value[0];}
    private void preview(){main(()->{core.setForegroundGpsPreview(true);P0GpsPreparationTest.fixture(core);});}
    private void fix(double lat,double lon){main(()->{Location f=new Location("gps");f.setLatitude(lat);f.setLongitude(lon);f.setAccuracy(2);f.setSpeed(3);f.setTime(System.currentTimeMillis());f.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());core.getTrackPointCreator().getSensorManager().getGpsHandler().onDataReceived(f);});}
    private void idle(){assertFalse(core.isRecording());assertNull(TrackRecordingService.activeTrackId(context));assertTrue(new WorkoutRepository(context).list().isEmpty());}
    private void image(String name,JSONArray rows,String family,int mode,boolean basemap)throws Exception{main(()->{assertEquals("Actual family must match native evidence",family,PreferencesUtils.getGardeniaTheme().id);var activity=current(android.app.Activity.class);assertNotNull(activity);int actual=activity.getResources().getConfiguration().uiMode&android.content.res.Configuration.UI_MODE_NIGHT_MASK;assertEquals("Actual light/dark must match native evidence",mode==2?android.content.res.Configuration.UI_MODE_NIGHT_YES:android.content.res.Configuration.UI_MODE_NIGHT_NO,actual);});capture("p08-real-"+name,rows,family,mode);rows.getJSONObject(rows.length()-1).put("scenario",name).put("originalMapSha256",SHA).put("originalBasemapVisible",basemap).put("gpsInput","SYNTHETIC_NOT_DEVICE_VALIDATION").put("workoutRecording",core.isRecording()).put("followPhase",state().phase().name());}
    private void receipt(String name,JSONArray rows)throws Exception{var value=new JSONObject().put("source",InstrumentationRegistry.getArguments().getString("buildCommit")).put("api",android.os.Build.VERSION.SDK_INT).put("device",android.os.Build.MODEL).put("mapBytes",BYTES).put("mapSha256",SHA).put("airplaneMode",shell("settings get global airplane_mode_on").strip().equals("1")).put("sourceUnchanged",hash(original).equals(SHA)).put("captures",rows).put("visualReview","PENDING_ACTUAL_REVIEW");Files.write(new File(output("p08-real-map"),name+".json").toPath(),value.toString(2).getBytes(java.nio.charset.StandardCharsets.UTF_8));}
    @Test public void originalReaderMetadataBoundsFeaturesReleaseAndReopen()throws Exception{
        for(int i=0;i<2;i++){var file=new MapFile(original);try{assertEquals(BYTES,file.getMapFileInfo().fileSize);assertEquals(21.025508,file.boundingBox().minLatitude,.000001);assertEquals(111.349484,file.boundingBox().minLongitude,.000001);assertEquals(25.222025,file.boundingBox().maxLatitude,.000001);assertEquals(118.488622,file.boundingBox().maxLongitude,.000001);var tile=new org.mapsforge.core.model.Tile(org.mapsforge.core.util.MercatorProjection.longitudeToTileX(113.2644,(byte)16),org.mapsforge.core.util.MercatorProjection.latitudeToTileY(23.1291,(byte)16),(byte)16,256);assertTrue(file.supportsTile(tile));var data=file.readMapData(tile);assertNotNull(data);assertFalse(data.ways.isEmpty()&&data.pois.isEmpty());}finally{file.close();}}
        receipt("reader",new JSONArray());
    }
    @Test public void originalRenderingDisconnectedSegmentsZoomPanFitAndReopen()throws Exception{
        importMap();var route=coast(1);repo().add(List.of(route),false);var rows=new JSONArray();OfflineMapView[] old={null};
        try(var screen=ActivityScenario.launch(RouteMapActivity.intent(context,route.id()))){var a=ready();old[0]=a.offlineMap();settled(a.offlineMap());main(()->{assertEquals(4,a.offlineMap().plannedPointCount());assertEquals(2,a.offlineMap().plannedSegmentCount());assertEquals(0,a.offlineMap().segmentCount());});assertEquals(context.getString(R.string.p08_map_inside),text(a,R.id.p08_map_status));image("static",rows,"precision",1,true);onView(withId(R.id.p06_zoom_in)).perform(click());settled(a.offlineMap());image("zoom",rows,"precision",1,true);var before=center(a.offlineMap());onView(withId(R.id.p08_map_container)).perform(swipeLeft());assertNotEquals(before,center(a.offlineMap()));settled(a.offlineMap());image("pan",rows,"precision",1,true);onView(withId(R.id.p08_map_fit)).perform(click());settled(a.offlineMap());}
        main(()->assertNull(old[0].mapView()));try(var screen=ActivityScenario.launch(RouteMapActivity.intent(context,route.id()))){settled(ready().offlineMap());}idle();receipt("static",rows);
    }
    @Test public void passiveFreshPositionExplicitRecenterPreservesManualCameraAndExpires()throws Exception{
        importMap();var route=coast(1);repo().add(List.of(route),false);var rows=new JSONArray();int owners=core.mapGpsOwnerCount();
        try(var screen=ActivityScenario.launch(RouteMapActivity.intent(context,route.id()))){var a=ready();assertFalse(locateEnabled(a));preview();fix(23.1292,113.2644);waitFor("Fresh original-service preview",()->locateEnabled(a));settled(a.offlineMap());image("position",rows,"precision",1,true);onView(withId(R.id.p08_map_container)).perform(swipeLeft());var panned=center(a.offlineMap());fix(23.12922,113.2644);SystemClock.sleep(1200);assertEquals(panned,center(a.offlineMap()));settled(a.offlineMap());image("before-recenter",rows,"precision",1,true);fix(23.12924,113.2644);waitFor("Newest existing preview consumed",()->{boolean[] ready={false};main(()->{var current=RouteFollowController.get(context).preview().getValue();ready[0]=current!=null&&Math.abs(current.latitude()-23.12924)<.00000001;});return ready[0];});onView(withId(R.id.p08_map_locate)).perform(click());assertEquals(23.12924,center(a.offlineMap()).latitude,.000001);assertEquals(113.2644,center(a.offlineMap()).longitude,.000001);settled(a.offlineMap());image("recenter",rows,"precision",1,true);waitFor("Stale position cannot be recentered",()->!locateEnabled(a));assertEquals(context.getString(R.string.p08_map_position_unavailable),text(a,R.id.p08_map_position_status));image("expired",rows,"precision",1,true);assertEquals(owners,core.mapGpsOwnerCount());assertTrue(core.hasForegroundGpsRequest());idle();}receipt("position",rows);
    }
    @Test public void currentPositionOutsideRealMapIsExplicit()throws Exception{
        importMap();var route=coast(1);repo().add(List.of(route),false);var rows=new JSONArray();try(var screen=ActivityScenario.launch(RouteMapActivity.intent(context,route.id()))){var a=ready();preview();fix(40,20);waitFor("Outside-map fix",()->locateEnabled(a));assertEquals(context.getString(R.string.p08_map_position_outside),text(a,R.id.p08_map_position_status));onView(withId(R.id.p08_map_locate)).perform(click());assertEquals(40,center(a.offlineMap()).latitude,.000001);image("position-outside",rows,"precision",1,false);idle();}receipt("outside-position",rows);
    }
    @Test public void realPartialAndOutsideRouteCoverageRemainHonest()throws Exception{
        importMap();var partial=route(1,List.of(new RouteSegment(List.of(point(23.1291,113.2644),point(26,113.2644)))));var outside=route(2,List.of(new RouteSegment(List.of(point(40,20),point(40.01,20.01)))));repo().add(List.of(partial,outside),false);var rows=new JSONArray();
        try(var screen=ActivityScenario.launch(RouteMapActivity.intent(context,partial.id()))){var a=ready();assertEquals(context.getString(R.string.p08_map_partial),text(a,R.id.p08_map_status));settled(a.offlineMap());image("partial",rows,"precision",1,true);}
        try(var screen=ActivityScenario.launch(RouteMapActivity.intent(context,outside.id()))){var a=ready();assertEquals(context.getString(R.string.p08_map_outside),text(a,R.id.p08_map_status));image("route-outside",rows,"precision",1,false);}receipt("route-coverage",rows);
    }
    @Test public void missingAndUnreadableMapDoNotFabricateBasemapOrPosition()throws Exception{
        var route=coast(1);repo().add(List.of(route),false);var rows=new JSONArray();try(var screen=ActivityScenario.launch(RouteMapActivity.intent(context,route.id()))){var a=ready();assertEquals(context.getString(R.string.p08_map_no_basemap),text(a,R.id.p08_map_status));assertFalse(locateEnabled(a));image("no-map",rows,"precision",1,false);}
        importMap();var state=new OfflineMapRepository(context).read();try(var file=new RandomAccessFile(new File(mapDirectory,state.selected()+".map"),"rw")){file.setLength(10);}
        try(var screen=ActivityScenario.launch(RouteMapActivity.intent(context,route.id()))){var a=ready();assertEquals(context.getString(R.string.p08_map_unreadable),text(a,R.id.p08_map_status));main(()->assertEquals(1,a.offlineMap().mapView().getLayerManager().getLayers().size()));image("unreadable",rows,"precision",1,false);}assertEquals(SHA,hash(original));idle();receipt("missing",rows);
    }
    @Test public void originalMapStaticEightPalettes()throws Exception{
        importMap();var route=coast(1);repo().add(List.of(route),false);var rows=new JSONArray();for(var family:ThemeUtils.Family.values())for(int mode:new int[]{1,2}){PreferencesUtils.setGardeniaTheme(family);main(()->AppCompatDelegate.setDefaultNightMode(mode));try(var screen=ActivityScenario.launch(RouteMapActivity.intent(context,route.id()))){var a=ready();settled(a.offlineMap());image("static-"+family.id+(mode==2?"-dark":"-light"),rows,family.id,mode,true);}}receipt("static-palettes",rows);
    }
    @Test public void originalMapFollowingHomeEightPalettes()throws Exception{
        importMap();var route=coast(1);repo().add(List.of(route),false);var rows=new JSONArray();for(var family:ThemeUtils.Family.values())for(int mode:new int[]{1,2}){PreferencesUtils.setGardeniaTheme(family);main(()->{RouteFollowController.get(context).clear();AppCompatDelegate.setDefaultNightMode(mode);});try(var screen=ActivityScenario.launch(P0Activity.class)){var a=await(P0Activity.class);begin(route);var map=((RouteMapView)a.findViewById(R.id.p04_route)).offlineMap();waitFor("Selected route on native home",()->map.plannedPointCount()==4);settled(map);image("home-"+family.id+(mode==2?"-dark":"-light"),rows,family.id,mode,true);idle();}}receipt("home-palettes",rows);
    }
    private void begin(Route route){main(()->RouteFollowController.get(context).start(route.id()));loaded();preview();fix(23.1292,113.2644);waitFor("Real-map route projection",()->state().progress()!=null&&state().progress().status()==RouteMatcher.Status.TRACKING);}
    @Test public void originalMapFollowingOffRoutePauseResumeAndEndScreenshots()throws Exception{
        importMap();var route=coast(1);repo().add(List.of(route),false);var rows=new JSONArray();try(var screen=ActivityScenario.launch(P0Activity.class)){var a=await(P0Activity.class);begin(route);var map=((RouteMapView)a.findViewById(R.id.p04_route)).offlineMap();settled(map);image("following",rows,"precision",1,true);for(int i=1;i<=20;i++){fix(23.1292,113.2644+i*.00004);SystemClock.sleep(1100);}waitFor("True segment deviation",()->state().progress().status()==RouteMatcher.Status.OFF_ROUTE);assertTrue(state().progress().deviationMeters()>35);image("off-route",rows,"precision",1,true);main(()->RouteFollowController.get(context).pause());assertEquals(RouteFollowController.Phase.PAUSED,state().phase());image("paused",rows,"precision",1,true);main(()->RouteFollowController.get(context).start(route.id()));assertEquals(RouteFollowController.Phase.FOLLOWING,state().phase());image("resumed",rows,"precision",1,true);main(()->RouteFollowController.get(context).end());assertEquals(RouteFollowController.Phase.ENDED,state().phase());assertNotNull(repo().get(route.id()));image("ended",rows,"precision",1,true);idle();}receipt("follow-states",rows);
    }
    @Test public void realMapRecreationRetainsCameraAndReleasesOldRenderer()throws Exception{
        importMap();var route=coast(1);repo().add(List.of(route),false);var rows=new JSONArray();try(var screen=ActivityScenario.launch(RouteMapActivity.intent(context,route.id()))){var old=ready();settled(old.offlineMap());onView(withId(R.id.p08_map_container)).perform(swipeLeft());var before=center(old.offlineMap());screen.recreate();var now=ready();main(()->assertNull(old.offlineMap().mapView()));assertEquals(before.latitude,center(now.offlineMap()).latitude,.000001);assertEquals(before.longitude,center(now.offlineMap()).longitude,.000001);settled(now.offlineMap());image("recreated",rows,"precision",1,true);}receipt("recreation",rows);
    }
    @Test public void originalSingleSegmentDateLineAndProjectionLimitsUseHonestViewport()throws Exception{
        importMap();var single=route(1,List.of(new RouteSegment(List.of(point(23.1291,113.2644),point(23.1311,113.2644)))));var dateLine=route(2,List.of(new RouteSegment(List.of(point(23.13,179.99),point(23.13,-179.99)))));var polar=route(3,List.of(new RouteSegment(List.of(point(89,10),point(89.01,10.01)))));repo().add(List.of(single,dateLine,polar),false);var rows=new JSONArray();
        try(var screen=ActivityScenario.launch(RouteMapActivity.intent(context,single.id()))){var a=ready();settled(a.offlineMap());main(()->{assertEquals(1,a.offlineMap().plannedSegmentCount());assertEquals(2,a.offlineMap().plannedPointCount());});assertTrue(single.distanceMeters().getAsDouble()>220&&single.distanceMeters().getAsDouble()<225);image("single-segment",rows,"precision",1,true);}
        try(var screen=ActivityScenario.launch(RouteMapActivity.intent(context,dateLine.id()))){var a=ready();assertEquals(context.getString(R.string.p08_map_outside),text(a,R.id.p08_map_status));assertTrue("Date line fit must not span the world",Math.abs(center(a.offlineMap()).longitude)>179.9);main(()->assertTrue(a.offlineMap().mapView().getModel().mapViewPosition.getZoomLevel()>10));assertTrue(dateLine.distanceMeters().getAsDouble()>1900&&dateLine.distanceMeters().getAsDouble()<2200);image("date-line",rows,"precision",1,false);}
        try(var screen=ActivityScenario.launch(RouteMapActivity.intent(context,polar.id()))){var a=ready();assertTrue(text(a,R.id.p08_map_status).contains(context.getString(R.string.p08_map_projection_limit)));assertTrue(Math.abs(center(a.offlineMap()).latitude)<=85.051129);assertEquals(89,repo().get(polar.id()).segments().get(0).points().get(0).latitude(),0);image("projection-limit",rows,"precision",1,false);}receipt("geometry-views",rows);
    }
    @Test public void actualControllerCrossingAndSharedLoopEndpointRemainExplicitlyAmbiguous()throws Exception{
        importMap();var crossing=route(1,List.of(new RouteSegment(List.of(point(23.1281,113.2634),point(23.1301,113.2654),point(23.1281,113.2654),point(23.1301,113.2634)))));var loop=route(2,List.of(new RouteSegment(List.of(point(23.1291,113.2644),point(23.1291,113.2654),point(23.1301,113.2654),point(23.1301,113.2644),point(23.1291,113.2644)))));repo().add(List.of(crossing,loop),false);var rows=new JSONArray();
        try(var screen=ActivityScenario.launch(P0Activity.class)){var a=await(P0Activity.class);var view=(RouteMapView)a.findViewById(R.id.p04_route);for(var route:List.of(crossing,loop)){main(()->RouteFollowController.get(context).start(route.id()));loaded();preview();fix(23.1291,113.2644);waitFor("Native crossing/loop ambiguity",()->state().progress()!=null&&state().progress().status()==RouteMatcher.Status.AMBIGUOUS);assertNull(state().progress().completedMeters());assertTrue(state().progress().deviationMeters()<3);main(()->assertTrue(view.mapStatus().toString().contains(context.getString(R.string.p08_short_ambiguous))));settled(view.offlineMap());image(route.id().equals(crossing.id())?"crossing-ambiguous":"loop-ambiguous",rows,"precision",1,true);idle();}}receipt("ambiguity",rows);
    }
    @Test public void actualControllerAfterLongGpsLossRequiresThreeDistinctFreshFixes()throws Exception{
        importMap();var route=route(1,List.of(new RouteSegment(List.of(point(23.1291,113.2644),point(23.1311,113.2644)))));repo().add(List.of(route),false);var rows=new JSONArray();
        try(var screen=ActivityScenario.launch(P0Activity.class)){var a=await(P0Activity.class);begin(route);double previous=state().progress().completedMeters();SystemClock.sleep(16000);assertEquals(RouteMatcher.Status.WAITING_FIX,state().progress().status());assertEquals(previous,state().progress().completedMeters(),.01);fix(23.1296,113.2644);waitFor("First recovery fix",()->state().position()!=null&&Math.abs(state().position().latitude()-23.1296)<.00000001&&state().progress().status()==RouteMatcher.Status.REACQUIRING);assertEquals(previous,state().progress().completedMeters(),.01);image("reacquiring",rows,"precision",1,true);SystemClock.sleep(1100);fix(23.12968,113.2644);waitFor("Second distinct recovery fix",()->state().position()!=null&&Math.abs(state().position().latitude()-23.12968)<.00000001);assertEquals(RouteMatcher.Status.REACQUIRING,state().progress().status());assertEquals(previous,state().progress().completedMeters(),.01);SystemClock.sleep(1100);fix(23.12976,113.2644);waitFor("Third recovery fix confirms position",()->state().progress().status()==RouteMatcher.Status.TRACKING&&state().progress().completedMeters()>previous+20);var map=((RouteMapView)a.findViewById(R.id.p04_route)).offlineMap();settled(map);image("reacquired",rows,"precision",1,true);idle();}receipt("gps-recovery",rows);
    }
    @Test public void originalMapFormalWorkoutFinishesWithoutDeletingOrEndingPlannedFollowing()throws Exception{
        importMap();var route=coast(1);repo().add(List.of(route),false);var rows=new JSONArray();String retained=RouteCodec.sha256(RouteCodec.route(repo().get(route.id())));
        try(var screen=ActivityScenario.launch(P0Activity.class)){
            var home=await(P0Activity.class);onView(withId(R.id.p0_start)).perform(click());main(()->P0GpsPreparationTest.fixture(core));
            for(int i=0;i<3;i++){fix(23.1291+i*.00001,113.2644);if(i<2)SystemClock.sleep(550);}
            waitFor("Original service records the formal workout",core::isRecording);var track=core.getRecordingStatus().trackId();assertNotNull(track);begin(route);
            main(()->{var h=core.getTrackPointCreator().getSensorManager().getHeartRateHandler();h.onConnected("AA:BB:CC:DD:EE:FF","Synthetic real-map strap");h.onConnectionStateChanged(de.dennisguse.opentracks.sensors.driver.BleConnectionSession.State.CONNECTED);h.onDataReceived(new de.dennisguse.opentracks.data.models.HeartRate(142,new de.dennisguse.opentracks.data.models.HeartRateSample(null,null,null,true,12,List.of(1024))));});
            waitFor("Native recording status",()->{boolean[] ready={false};main(()->ready[0]=((TextView)home.findViewById(R.id.p0_recording_state)).getText().toString().equals(context.getString(R.string.p0_recording)));return ready[0];});
            assertEquals(track,core.getRecordingStatus().trackId());assertEquals(142,core.getHeartRatePreview().value().getBPM(),0);var map=((RouteMapView)home.findViewById(R.id.p04_route)).offlineMap();settled(map);image("workout-following",rows,"precision",1,true);rows.getJSONObject(rows.length()-1).put("retainedRouteSha256",retained);
            onView(withId(R.id.p0_finish)).perform(scrollTo(),click());waitFor("Original UI finishes only the workout",()->{boolean[] ready={false};main(()->ready[0]=((TextView)home.findViewById(R.id.p0_recording_state)).getText().toString().equals(context.getString(R.string.p0_finished)));return ready[0];});
            assertFalse(core.isRecording());assertNull(TrackRecordingService.activeTrackId(context));assertEquals(RouteFollowController.Phase.FOLLOWING,state().phase());assertEquals(retained,RouteCodec.sha256(RouteCodec.route(repo().get(route.id()))));assertTrue(core.hasForegroundGpsRequest());
            fix(23.12924,113.2644);waitFor("Existing foreground GPS keeps following after workout end",()->state().position()!=null&&Math.abs(state().position().latitude()-23.12924)<.00000001&&state().progress().status()==RouteMatcher.Status.TRACKING);settled(map);image("workout-ended-route-retained",rows,"precision",1,true);rows.getJSONObject(rows.length()-1).put("retainedRouteSha256",RouteCodec.sha256(RouteCodec.route(repo().get(route.id()))));
        }receipt("workout-isolation",rows);
    }

}
