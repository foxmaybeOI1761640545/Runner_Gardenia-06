package de.dennisguse.opentracks.p0.routes.planner;

import android.content.Context;import android.os.SystemClock;import android.view.*;import android.widget.*;
import androidx.appcompat.app.AppCompatDelegate;import androidx.lifecycle.ViewModelProvider;
import androidx.test.core.app.ActivityScenario;import androidx.test.platform.app.InstrumentationRegistry;
import de.dennisguse.opentracks.R;import de.dennisguse.opentracks.p0.P0UiCapture;import de.dennisguse.opentracks.p0.SystemThemeTestUtils;
import de.dennisguse.opentracks.p0.map.*;import de.dennisguse.opentracks.p0.routes.*;import de.dennisguse.opentracks.p0.routes.ui.*;import de.dennisguse.opentracks.p0.routes.follow.*;
import de.dennisguse.opentracks.settings.PreferencesUtils;import de.dennisguse.opentracks.ui.util.ThemeUtils;
import de.dennisguse.opentracks.services.TrackRecordingService;
import java.io.*;import java.nio.file.*;import java.security.*;import java.util.*;import java.util.concurrent.atomic.AtomicReference;
import org.junit.*;import org.mapsforge.core.model.*;
import static org.junit.Assert.*;import static androidx.test.espresso.Espresso.*;import static androidx.test.espresso.action.ViewActions.*;import static androidx.test.espresso.matcher.ViewMatchers.*;import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import de.dennisguse.opentracks.p0.routes.planner.RoadGraph.*;

/** Real 105MB map + real native input and pixels. No physical GNSS or BLE claim. */
public class P09PlannerUiTest {
    private final Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
    private final List<File[]> backups=new ArrayList<>();private File mapFile;private ThemeUtils.Family theme;private int night;private String systemNight;
    private static final Geo CENTER=new Geo(23.701,117.429);
    private static final String SHA="5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e";
    private static Plan fixture;private static PlannerDraft draft;
    private void main(Runnable action){InstrumentationRegistry.getInstrumentation().runOnMainSync(action);}
    private PlannerViewModel model(RoutePlannerActivity a){return new ViewModelProvider(a).get(PlannerViewModel.class);}
    private void delete(File root)throws Exception{if(root.exists())try(var paths=Files.walk(root.toPath())){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.delete(p);}}
    private String sha(File file)throws Exception{try(var input=new FileInputStream(file)){var hash=MessageDigest.getInstance("SHA-256");byte[] block=new byte[65536];int n;while((n=input.read(block))!=-1)hash.update(block,0,n);var out=new StringBuilder();for(byte b:hash.digest())out.append(String.format(Locale.ROOT,"%02x",b&255));return out.toString();}}
    @Before public void before()throws Exception{
        theme=PreferencesUtils.getGardeniaTheme();night=AppCompatDelegate.getDefaultNightMode();systemNight=SystemThemeTestUtils.savedMode();
        for(String name:List.of("offline-maps","route-library")){var live=new File(app.getFilesDir(),name);var backup=new File(app.getFilesDir(),"p09-backup-"+UUID.randomUUID());if(live.exists())Files.move(live.toPath(),backup.toPath(),StandardCopyOption.ATOMIC_MOVE);backups.add(new File[]{live,backup});}
        var repository=new OfflineMapRepository(app);OfflineMapRepository.Entry entry;
        try(var input=InstrumentationRegistry.getInstrumentation().getContext().getAssets().open("p061/real.map")){entry=repository.importMap(input,"P09 original Dongshan map").current();}
        mapFile=new File(app.getFilesDir(),"offline-maps/"+entry.id()+".map");assertEquals(105834033,mapFile.length());assertEquals(SHA,sha(mapFile));
        if(fixture==null){var file=repository.open(entry);try{var g=new MapsforgeRoadReader().read(file,List.of(CENTER),new Budget(Limits.DEFAULT)).graph();Geo start=g.nodes().get(0);Geo end=g.nodes().get(0);double distance=0;
            // Try actual graph nodes in decreasing distance; disconnected components remain real failures.
            var ordered=new ArrayList<>(g.nodes());ordered.sort(Comparator.comparingDouble(start::distance).reversed());
            for(var p:ordered){try{var candidate=g.plan(List.of(start,p),new Budget(Limits.DEFAULT));if(candidate.geometry().size()>20&&candidate.meters()>1000){fixture=candidate;end=p;distance=candidate.meters();break;}}catch(Failure failed){if(failed.reason!=Reason.DISCONNECTED)throw failed;}}
            assertTrue("Original map must yield a connected real road path",distance>1000);var via=fixture.geometry().get(fixture.geometry().size()/2);draft=new PlannerDraft(new PlannerDraft.Stop(start,"Actual road start"),new PlannerDraft.Stop(end,"Actual road end"),List.of(new PlannerDraft.Stop(via,"Actual road waypoint")));
        }finally{file.close();}}
    }
    @After public void after()throws Exception{
        if(mapFile!=null&&mapFile.exists())assertEquals(SHA,sha(mapFile));
        for(var pair:backups){delete(pair[0]);if(pair[1].exists())Files.move(pair[1].toPath(),pair[0].toPath(),StandardCopyOption.ATOMIC_MOVE);}backups.clear();
        PreferencesUtils.setGardeniaTheme(theme);main(()->AppCompatDelegate.setDefaultNightMode(night));SystemThemeTestUtils.restore(systemNight);
    }
    private void mapReady(ActivityScenario<RoutePlannerActivity> screen){
        long end=SystemClock.elapsedRealtime()+30000;boolean[] ready={false};do{screen.onActivity(a->{var map=a.offlineMap();if(map.mapView()!=null){map.mapView().setCenter(new LatLong(CENTER.latitude(),CENTER.longitude()));map.mapView().setZoomLevel((byte)16);ready[0]=true;}});if(ready[0]){tilesReady(screen);return;}SystemClock.sleep(50);}while(SystemClock.elapsedRealtime()<end);fail("No native offline renderer");
    }
    private void tilesReady(ActivityScenario<RoutePlannerActivity> screen){
        long end=SystemClock.elapsedRealtime()+30000;boolean[] ready={false};do{screen.onActivity(a->{var d=a.offlineMap().diagnosticViewport();ready[0]=d!=null&&!d.tiles().isEmpty()&&d.tiles().stream().allMatch(OfflineMapView.TileState::cached);});if(ready[0])return;SystemClock.sleep(100);}while(SystemClock.elapsedRealtime()<end);fail("Visible real map tiles did not complete");
    }
    private PlannerViewModel.State state(ActivityScenario<RoutePlannerActivity> screen){var result=new AtomicReference<PlannerViewModel.State>();screen.onActivity(a->result.set(model(a).state().getValue()));return result.get();}
    private PlannerViewModel.State settled(ActivityScenario<RoutePlannerActivity> screen){long end=SystemClock.elapsedRealtime()+30000;do{var value=state(screen);if(!value.busy())return value;SystemClock.sleep(50);}while(SystemClock.elapsedRealtime()<end);throw new AssertionError("Route worker did not finish");}
    private void planned(ActivityScenario<RoutePlannerActivity> screen){screen.onActivity(a->model(a).update(draft));var value=settled(screen);assertNotNull(value.status(),value.plan());assertTrue(value.plan().meters()>1000);assertTrue(value.plan().geometry().size()>20);assertEquals(2,value.plan().legs().size());assertNull(TrackRecordingService.activeTrackId(app));}
    @Test public void realRoadGraphAndMultiLegRouteRenderWithoutRecording()throws Exception{try(var screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){mapReady(screen);planned(screen);screen.onActivity(RoutePlannerActivity::fit);tilesReady(screen);assertTrue(state(screen).preview().description().contains("W1"));var plan=state(screen).plan();var proof=new org.json.JSONObject().put("source",InstrumentationRegistry.getArguments().getString("buildCommit")).put("mapBytes",mapFile.length()).put("mapSha256Before",SHA).put("mapSha256After",sha(mapFile)).put("roadMeters",plan.meters()).put("pathPoints",plan.geometry().size()).put("legs",plan.legs().size()).put("recordingStarted",TrackRecordingService.activeTrackId(app)!=null);String configured=InstrumentationRegistry.getArguments().getString("additionalTestOutputDir");File root=new File(configured!=null?new File(configured):new File(app.getExternalMediaDirs()[0],"additional_test_output"),"p0-ui");assertTrue(root.isDirectory()||root.mkdirs());Files.writeString(new File(root,"p09-real-road-native.json").toPath(),proof.toString(2));}}
    @Test public void tapAndLongPressSelectStartEndAndVia(){try(var screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){mapReady(screen);onView(withId(R.id.p09_map)).perform(click());SystemClock.sleep(400);assertNotNull(state(screen).draft().start());onView(withId(R.id.p09_map)).perform(longClick());onView(withText(R.string.p09_end)).inRoot(isDialog()).perform(click());assertNotNull(state(screen).draft().end());onView(withId(R.id.p09_map)).perform(longClick());onView(withText(R.string.p09_via)).inRoot(isDialog()).perform(click());assertEquals(1,state(screen).draft().vias().size());}}
    @Test public void dragAndPinchDoNotCreateSelections()throws Exception{
        try(var screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){mapReady(screen);onView(withId(R.id.p09_map)).perform(swipeLeft());assertTrue(state(screen).draft().ordered().isEmpty());int[] center=new int[2];screen.onActivity(a->{var v=a.findViewById(R.id.p09_map);v.getLocationOnScreen(center);center[0]+=v.getWidth()/2;center[1]+=v.getHeight()/2;});pinch(center[0],center[1]);SystemClock.sleep(500);assertTrue(state(screen).draft().ordered().isEmpty());}
    }
    private void pinch(int x,int y){
        var inst=InstrumentationRegistry.getInstrumentation();long time=SystemClock.uptimeMillis();var props=new MotionEvent.PointerProperties[]{new MotionEvent.PointerProperties(),new MotionEvent.PointerProperties()};for(int i=0;i<2;i++){props[i].id=i;props[i].toolType=MotionEvent.TOOL_TYPE_FINGER;}
        var coords=new MotionEvent.PointerCoords[]{new MotionEvent.PointerCoords(),new MotionEvent.PointerCoords()};for(var p:coords){p.pressure=1;p.size=1;p.y=y;}coords[0].x=x-30;coords[1].x=x+30;
        send(inst,time,MotionEvent.ACTION_DOWN,1,props,coords);send(inst,time,MotionEvent.ACTION_POINTER_DOWN|(1<<MotionEvent.ACTION_POINTER_INDEX_SHIFT),2,props,coords);
        for(int i=0;i<8;i++){coords[0].x=x-30-i*8;coords[1].x=x+30+i*8;send(inst,time,MotionEvent.ACTION_MOVE,2,props,coords);SystemClock.sleep(20);}
        send(inst,time,MotionEvent.ACTION_POINTER_UP|(1<<MotionEvent.ACTION_POINTER_INDEX_SHIFT),2,props,coords);send(inst,time,MotionEvent.ACTION_UP,1,props,coords);
    }
    private void send(android.app.Instrumentation inst,long down,int action,int count,MotionEvent.PointerProperties[] p,MotionEvent.PointerCoords[] c){var e=MotionEvent.obtain(down,SystemClock.uptimeMillis(),action,count,p,c,0,0,1,1,0,0,android.view.InputDevice.SOURCE_TOUCHSCREEN,0);try{inst.sendPointerSync(e);}finally{e.recycle();}}
    @Test public void coordinateInputAndActualOfflinePoiSearch()throws Exception{
        try(var screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){mapReady(screen);onView(withId(R.id.p09_input)).perform(replaceText("23.701000,117.429000"),closeSoftKeyboard());onView(withId(R.id.p09_search)).perform(click());assertEquals(CENTER,state(screen).draft().start().point());onView(withId(R.id.p09_input)).perform(replaceText("东山县"),closeSoftKeyboard());onView(withId(R.id.p09_search)).perform(click());long end=SystemClock.elapsedRealtime()+15000;var result=new AtomicReference<PlannerViewModel.Search>();do{screen.onActivity(a->result.set(model(a).search().getValue()));if(!result.get().busy())break;SystemClock.sleep(50);}while(SystemClock.elapsedRealtime()<end);assertFalse(result.get().status(),result.get().places().isEmpty());onView(withText(org.hamcrest.Matchers.startsWith("东山县 ·"))).inRoot(isDialog()).perform(click());assertEquals("东山县",state(screen).draft().end().name());}
    }
    @Test public void noMatchingOfflinePoiDoesNotChangeStops(){try(var screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){mapReady(screen);screen.onActivity(a->model(a).search("P09-NO-SUCH-POI-63a8",a.offlineMap().mapView().getBoundingBox()));long end=SystemClock.elapsedRealtime()+15000;var result=new AtomicReference<PlannerViewModel.Search>();do{screen.onActivity(a->result.set(model(a).search().getValue()));if(!result.get().busy())break;SystemClock.sleep(50);}while(SystemClock.elapsedRealtime()<end);assertTrue(result.get().places().isEmpty());assertTrue(result.get().status().contains("No matching"));assertTrue(state(screen).draft().ordered().isEmpty());}}
    @Test public void twentyViaOrderReplacementDeletionAndUiReorder(){try(var screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){mapReady(screen);var vias=new ArrayList<PlannerDraft.Stop>();for(int i=0;i<20;i++)vias.add(new PlannerDraft.Stop(fixture.geometry().get(1+i),"Road "+i));var d=new PlannerDraft(draft.start(),draft.end(),vias);screen.onActivity(a->model(a).update(d));assertEquals(20,state(screen).draft().vias().size());onView(withId(R.id.p09_manage)).perform(click());onData(org.hamcrest.Matchers.anything()).inRoot(isDialog()).atPosition(2).perform(click());onView(withText("Move up")).inRoot(isDialog()).perform(click());assertEquals(vias.get(1),state(screen).draft().vias().get(0));screen.onActivity(a->model(a).update(model(a).state().getValue().draft().remove(0)));assertEquals(19,state(screen).draft().vias().size());}}
    @Test public void saveReopenLibraryDetailAndExistingFollowGeometry()throws Exception{
        UUID id;try(var screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){mapReady(screen);planned(screen);screen.onActivity(a->model(a).save("P09 native saved road"));var saved=settled(screen);assertNotNull(saved.status(),saved.saved());id=saved.saved();}
        var route=new RouteRepository(new File(app.getFilesDir(),"route-library")).get(id);assertNotNull(route);var matcher=new RouteMatcher(route);assertTrue(matcher.followable());var p=route.segments().get(0).points().get(0);assertEquals(0,matcher.nearest(p.latitude(),p.longitude()).deviationMeters(),.01);
        try(var screen=ActivityScenario.launch(RouteLibraryActivity.intent(app))){SystemClock.sleep(500);onData(org.hamcrest.Matchers.anything()).inAdapterView(withId(R.id.p08_route_list)).atPosition(0).perform(click());SystemClock.sleep(1000);onView(withId(R.id.p08_follow_select)).perform(click());pressBack();}
        assertNull(TrackRecordingService.activeTrackId(app));
    }
    @Test public void missingAndCorruptMapKeepStopsAndNoFakeRoute()throws Exception{
        Files.move(mapFile.toPath(),mapFile.toPath().resolveSibling("p09-map-backup"));try{try(var screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){screen.onActivity(a->model(a).update(draft));var value=settled(screen);assertTrue(value.status(),value.status().contains("NO_MAP"));assertEquals(draft,value.draft());assertNull(value.preview());}}finally{Files.move(mapFile.toPath().resolveSibling("p09-map-backup"),mapFile.toPath());}
        var intact=mapFile.toPath().resolveSibling("p09-intact-copy");Files.move(mapFile.toPath(),intact);try{Files.write(mapFile.toPath(),new byte[]{1,2,3});try(var screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){screen.onActivity(a->model(a).update(draft));var value=settled(screen);assertTrue(value.status(),value.status().contains("CORRUPT_MAP"));assertNull(value.plan());assertEquals(draft,value.draft());}}finally{Files.deleteIfExists(mapFile.toPath());Files.move(intact,mapFile.toPath());}
    }
    @Test public void cancellationRotationAndBoundsFailureDoNotBlockMainThread(){
        try(var screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){mapReady(screen);screen.onActivity(a->{long t=SystemClock.uptimeMillis();model(a).update(draft);assertTrue("Map read must not run on UI",SystemClock.uptimeMillis()-t<500);model(a).cancel();});assertNull(state(screen).plan());assertEquals(draft,state(screen).draft());SystemClock.sleep(500);assertTrue(state(screen).status().contains("Cancelled"));screen.recreate();assertEquals(draft,state(screen).draft());screen.onActivity(a->model(a).calculate());assertNotNull(settled(screen).plan());var outside=draft.replace(-1,new PlannerDraft.Stop(new Geo(1.3,103.8),"outside"));screen.onActivity(a->model(a).update(outside));var failed=settled(screen);assertTrue(failed.status(),failed.status().contains("OUTSIDE_MAP"));assertNull(failed.plan());assertEquals(outside,failed.draft());}
    }
    @Test public void eightThemeRealMapScreenshotsAndSavedDetails()throws Exception{
        for(var family:ThemeUtils.Family.values())for(boolean dark:new boolean[]{false,true}){
            PreferencesUtils.setGardeniaTheme(family);SystemThemeTestUtils.night(dark);main(()->AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM));String key="p09-"+family.name().toLowerCase(Locale.ROOT)+"-"+(dark?"dark":"light");UUID id;
            try(var screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){mapReady(screen);screen.onActivity(a->{model(a).update(new PlannerDraft(draft.start(),null,List.of()));a.fit();});tilesReady(screen);P0UiCapture.save(key+"-selection");planned(screen);onView(withId(R.id.p09_manage)).perform(click());P0UiCapture.save(key+"-waypoints");onView(withId(android.R.id.button2)).inRoot(isDialog()).perform(click());screen.onActivity(RoutePlannerActivity::fit);tilesReady(screen);P0UiCapture.save(key+"-preview");screen.onActivity(a->model(a).save(key));var saved=settled(screen);assertNotNull(saved.status(),saved.saved());id=saved.saved();}
            try(var screen=ActivityScenario.launch(RouteDetailActivity.intent(app,id))){long end=SystemClock.elapsedRealtime()+15000;var data=new AtomicReference<RouteLibraryViewModel.State>();do{screen.onActivity(a->data.set(new ViewModelProvider(a).get(RouteLibraryViewModel.class).state().getValue()));if(data.get().route()!=null&&!data.get().loading())break;SystemClock.sleep(50);}while(SystemClock.elapsedRealtime()<end);assertNotNull(data.get().route());assertTrue(data.get().route().description().contains("W1"));P0UiCapture.save(key+"-saved-detail");}
            new RouteRepository(new File(app.getFilesDir(),"route-library")).delete(id);
        }
    }
}
