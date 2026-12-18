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
import static org.junit.Assert.*;import static androidx.test.espresso.Espresso.onView;import static androidx.test.espresso.Espresso.onData;import static androidx.test.espresso.action.ViewActions.*;import static androidx.test.espresso.matcher.ViewMatchers.*;import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import de.dennisguse.opentracks.p0.routes.planner.RoadGraph.*;

/** Real 105MB map + real native input and pixels. No physical GNSS or BLE claim. */
public class P09PlannerUiTest {
    @Rule public final androidx.test.rule.ServiceTestRule serviceRule=new androidx.test.rule.ServiceTestRule();
    @Rule public final androidx.test.rule.GrantPermissionRule permissions=androidx.test.rule.GrantPermissionRule.grant(android.Manifest.permission.ACCESS_FINE_LOCATION,android.Manifest.permission.ACCESS_COARSE_LOCATION,android.Manifest.permission.BLUETOOTH_CONNECT,android.Manifest.permission.POST_NOTIFICATIONS);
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
        for(String name:List.of("offline-maps","route-library","place-index")){var live=new File(app.getFilesDir(),name);var backup=new File(app.getFilesDir(),"p09-backup-"+UUID.randomUUID());if(live.exists())Files.move(live.toPath(),backup.toPath(),StandardCopyOption.ATOMIC_MOVE);backups.add(new File[]{live,backup});}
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
        main(()->{var controller=RouteFollowController.get(app);var state=controller.snapshot();if(state.route()!=null&&"p09".equals(state.route().metadata().get("planner")))controller.clear();});
        if(mapFile!=null&&mapFile.exists())assertEquals(SHA,sha(mapFile));
        for(var pair:backups){delete(pair[0]);if(pair[1].exists())Files.move(pair[1].toPath(),pair[0].toPath(),StandardCopyOption.ATOMIC_MOVE);}backups.clear();
        PreferencesUtils.setGardeniaTheme(theme);main(()->AppCompatDelegate.setDefaultNightMode(night));SystemThemeTestUtils.restore(systemNight);
    }
    private void mapReady(ActivityScenario<RoutePlannerActivity> screen){
        long end=SystemClock.elapsedRealtime()+30000;boolean[] ready={false};do{screen.onActivity(a->{var map=a.offlineMap();if(map.mapView()!=null){map.setFollowing(false);model(a).mapMoved(true);map.mapView().setCenter(new LatLong(CENTER.latitude(),CENTER.longitude()));map.mapView().setZoomLevel((byte)16);ready[0]=true;}});if(ready[0]){tilesReady(screen);return;}SystemClock.sleep(50);}while(SystemClock.elapsedRealtime()<end);fail("No native offline renderer");
    }
    private void tilesReady(ActivityScenario<RoutePlannerActivity> screen){
        long end=SystemClock.elapsedRealtime()+30000;boolean[] ready={false};do{screen.onActivity(a->{var d=a.offlineMap().diagnosticViewport();ready[0]=d!=null&&!d.tiles().isEmpty()&&d.tiles().stream().allMatch(OfflineMapView.TileState::cached);});if(ready[0])return;SystemClock.sleep(100);}while(SystemClock.elapsedRealtime()<end);fail("Visible real map tiles did not complete");
    }
    private static boolean closeColour(int actual,int expected){return Math.abs((actual>>16&255)-(expected>>16&255))<=8&&Math.abs((actual>>8&255)-(expected>>8&255))<=8&&Math.abs((actual&255)-(expected&255))<=8;}
    /** Cache readiness precedes framebuffer presentation. Inspect the exact native pixels we save. */
    private record FramePixels(int[] counts,int samples,int empty){}
    private FramePixels mapFramePixels(android.graphics.Bitmap frame,int[] rect,float density,int tint,boolean planned){
        int left=rect[0],top=rect[1],w=rect[2],h=rect[3];if(w<=0||h<=0||left<0||top<0||left+w>frame.getWidth()||top+h>frame.getHeight())return null;
        int[] pixels=new int[w*h];frame.getPixels(pixels,0,w,left,top,w,h);int[] count=new int[6],colours={0x176b37,0xad231b,0x194f90};int[][] extents={{w,h,-1,-1},{w,h,-1,-1},{w,h,-1,-1}};
        // Mapsforge's RGB565 framebuffer quantizes colour components; tolerance8 covers that rounding.
        for(int y=0;y<h;y+=3)for(int x=0;x<w;x+=3){int rgb=pixels[y*w+x];for(int i=0;i<3;i++)if(closeColour(rgb,colours[i])){count[i]++;var box=extents[i];box[0]=Math.min(box[0],x);box[1]=Math.min(box[1],y);box[2]=Math.max(box[2],x);box[3]=Math.max(box[3],y);}}
        int margin=Math.round(8*density),bottom=h-Math.round(60*density),padding=Math.round(6*density);
        for(int y=margin;y<bottom;y+=3)for(int x=margin;x<w-margin;x+=3){boolean marker=false;for(int i=0;i<3;i++){var box=extents[i];if(count[i]>0&&x>=box[0]-padding&&x<=box[2]+padding&&y>=box[1]-padding&&y<=box[3]+padding){marker=true;break;}}if(marker)continue;
            int rgb=pixels[y*w+x],r=rgb>>16&255,g=rgb>>8&255,b=rgb&255;if(planned&&closeColour(rgb,tint)){count[5]++;continue;}
            int max=Math.max(r,Math.max(g,b)),min=Math.min(r,Math.min(g,b));if(max<90)count[3]++;if(max-min>=12&&r+g+b>300)count[4]++;
        }
        // The map View's explicit #eeeeee clear colour is not rendered land (#f8f8f8).
        // Inspect the whole viewport, excluding only its border and built-in zoom controls.
        // RGB565 presents #eeeeee as #efefef; tolerance2 includes that quantization.
        int samples=0,empty=0;
        for(int y=margin;y<h-margin;y+=3)for(int x=margin;x<w-margin;x+=3){
            if(y>=bottom&&x>=w-Math.round(170*density))continue;
            int rgb=pixels[y*w+x];samples++;
            if(Math.abs((rgb>>16&255)-238)<=2&&Math.abs((rgb>>8&255)-238)<=2&&Math.abs((rgb&255)-238)<=2)empty++;
        }
        return new FramePixels(count,samples,empty);
    }
    private void captureRenderedMap(ActivityScenario<RoutePlannerActivity> screen,String name)throws Exception{
        var instrumentation=InstrumentationRegistry.getInstrumentation();long until=SystemClock.elapsedRealtime()+30000;int[] last=null;FramePixels measured=null;int stable=0;
        do{instrumentation.waitForIdleSync();int[] rect=new int[4],tint=new int[1];float[] density=new float[1];boolean[] expected=new boolean[3],cached=new boolean[1];
            screen.onActivity(a->{View view=a.findViewById(R.id.p09_map);view.getLocationOnScreen(rect);rect[2]=view.getWidth();rect[3]=view.getHeight();density[0]=a.getResources().getDisplayMetrics().density;tint[0]=ThemeUtils.color(a,R.attr.gardeniaAccent);var value=model(a).state().getValue();expected[0]=value.draft().end()!=null;expected[1]=!value.draft().vias().isEmpty();expected[2]=value.plan()!=null;var d=a.offlineMap().diagnosticViewport();cached[0]=d!=null&&!d.tiles().isEmpty()&&d.tiles().stream().allMatch(OfflineMapView.TileState::cached);});
            if(cached[0]){var image=instrumentation.getUiAutomation().takeScreenshot();if(image!=null)try{
                measured=mapFramePixels(image,rect,density[0],tint[0],expected[2]);last=measured==null?null:measured.counts();double scale=density[0]*density[0]/9;int marker=(int)Math.max(12,Math.ceil(30*scale));
                boolean ready=last!=null&&last[0]>=marker&&(!expected[0]||last[1]>=marker)&&(!expected[1]||last[2]>=marker)&&last[3]>=Math.max(12,Math.ceil(60*scale))&&last[4]>=Math.max(24,Math.ceil(100*scale))&&(!expected[2]||last[5]>=marker)&&measured.samples()>0&&measured.empty()*100<=measured.samples();
                stable=ready?stable+1:0;
                if(stable>=2){String configured=InstrumentationRegistry.getArguments().getString("additionalTestOutputDir");File directory=new File(configured!=null?new File(configured):new File(app.getExternalMediaDirs()[0],"additional_test_output"),"p0-ui");assertTrue(directory.isDirectory()||directory.mkdirs());File output=new File(directory,name+".png");try(var stream=new FileOutputStream(output)){assertTrue(image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,stream));}
                    var counts=new org.json.JSONArray();for(int count:last)counts.put(count);var bounds=new org.json.JSONArray();for(int coordinate:rect)bounds.put(coordinate);
                    var proof=new org.json.JSONObject().put("source",InstrumentationRegistry.getArguments().getString("buildCommit")).put("screenshot",output.getName()).put("screenshotSha256",sha(output)).put("ready",true).put("tileCacheComplete",true).put("mapBounds",bounds).put("density",density[0]).put("sampleStep",3).put("countsStartEndViaRoadRasterPath",counts).put("expectedEnd",expected[0]).put("expectedVia",expected[1]).put("expectedPath",expected[2]).put("pathTint",Integer.toHexString(tint[0])).put("sampledMapBackgroundPixels",measured.samples()).put("emptyMapBackgroundPixels",measured.empty()).put("maxEmptyMapBackgroundRatio",.01).put("consecutiveReadyFrames",stable);
                    Files.write(new File(directory,name+"-rendered.json").toPath(),proof.toString(2).getBytes(java.nio.charset.StandardCharsets.UTF_8));return;
                }
            }finally{image.recycle();}else stable=0;}else stable=0;SystemClock.sleep(100);
        }while(SystemClock.elapsedRealtime()<until);P0UiCapture.save("p09-unrendered-"+name);fail("Actual map framebuffer not ready: "+name+" sampledS/E/W/roads/raster/path="+Arrays.toString(last)+" emptyBackground="+(measured==null?"none":measured.empty()+"/"+measured.samples()));
    }
    private PlannerViewModel.State state(ActivityScenario<RoutePlannerActivity> screen){var result=new AtomicReference<PlannerViewModel.State>();screen.onActivity(a->result.set(model(a).state().getValue()));return result.get();}
    private PlannerViewModel.State settled(ActivityScenario<RoutePlannerActivity> screen){long end=SystemClock.elapsedRealtime()+30000;do{var value=state(screen);if(!value.busy())return value;SystemClock.sleep(50);}while(SystemClock.elapsedRealtime()<end);throw new AssertionError("Route worker did not finish");}
    private void planned(ActivityScenario<RoutePlannerActivity> screen){screen.onActivity(a->model(a).update(draft));var value=settled(screen);assertNotNull(value.status(),value.plan());assertTrue(value.plan().meters()>1000);assertTrue(value.plan().geometry().size()>20);assertEquals(2,value.plan().legs().size());assertNull(TrackRecordingService.activeTrackId(app));}
    @Test public void realRoadGraphAndMultiLegRouteRenderWithoutRecording()throws Exception{try(ActivityScenario<RoutePlannerActivity> screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){mapReady(screen);planned(screen);screen.onActivity(RoutePlannerActivity::fit);tilesReady(screen);assertTrue(state(screen).preview().description().contains("W1"));var plan=state(screen).plan();var proof=new org.json.JSONObject().put("source",InstrumentationRegistry.getArguments().getString("buildCommit")).put("mapBytes",mapFile.length()).put("mapSha256Before",SHA).put("mapSha256After",sha(mapFile)).put("roadMeters",plan.meters()).put("pathPoints",plan.geometry().size()).put("legs",plan.legs().size()).put("recordingStarted",TrackRecordingService.activeTrackId(app)!=null);String configured=InstrumentationRegistry.getArguments().getString("additionalTestOutputDir");File root=new File(configured!=null?new File(configured):new File(app.getExternalMediaDirs()[0],"additional_test_output"),"p0-ui");assertTrue(root.isDirectory()||root.mkdirs());Files.write(new File(root,"p09-real-road-native.json").toPath(),proof.toString(2).getBytes(java.nio.charset.StandardCharsets.UTF_8));}}
    @Test public void tapAndLongPressSelectStartEndAndVia(){try(ActivityScenario<RoutePlannerActivity> screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){
        mapReady(screen);onView(withId(R.id.p09_map)).perform(click());SystemClock.sleep(400);assertNotNull(state(screen).draft().start());var tappedStart=state(screen).draft().start();onView(withId(R.id.p09_map)).perform(click());SystemClock.sleep(400);assertNotNull(state(screen).draft().end());onView(withId(R.id.p09_map)).perform(swipeLeft());SystemClock.sleep(500);onView(withId(R.id.p09_map)).perform(longClick());onView(withText(R.string.p09_start)).inRoot(isDialog()).perform(click());assertTrue(tappedStart.point().distance(state(screen).draft().start().point())>1);onView(withId(R.id.p09_map)).perform(longClick());onView(withText(R.string.p09_end)).inRoot(isDialog()).perform(click());assertNotNull(state(screen).draft().end());onView(withId(R.id.p09_map)).perform(longClick());onView(withText(R.string.p09_via)).inRoot(isDialog()).perform(click());assertEquals(1,state(screen).draft().vias().size());
        var previous=state(screen).draft();onView(withId(R.id.p09_map)).perform(swipeLeft());SystemClock.sleep(500);onView(withId(R.id.p09_map)).perform(longClick());onView(withText(R.string.p09_replace)).inRoot(isDialog()).perform(click());var changed=state(screen).draft();assertEquals(previous.start(),changed.start());assertEquals(previous.vias(),changed.vias());assertTrue(previous.end().point().distance(changed.end().point())>1);
        onView(withId(R.id.p09_target)).perform(scrollTo(),click());onData(org.hamcrest.Matchers.anything()).inAdapterView(isAssignableFrom(ListView.class)).atPosition(2).perform(click());onView(withId(R.id.p09_map)).perform(click());SystemClock.sleep(400);assertEquals(2,state(screen).draft().vias().size());changed=state(screen).draft();onView(withId(R.id.p09_map)).perform(longClick());onView(withText(R.string.p09_replace)).inRoot(isDialog()).perform(click());onView(withText(R.string.p09_choose_existing)).inRoot(isDialog()).check(androidx.test.espresso.assertion.ViewAssertions.matches(isDisplayed()));onView(withId(android.R.id.button1)).inRoot(isDialog()).perform(click());assertEquals(changed,state(screen).draft());
    }}
    @Test public void dragAndPinchDoNotCreateSelections()throws Exception{
        try(ActivityScenario<RoutePlannerActivity> screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){mapReady(screen);onView(withId(R.id.p09_map)).perform(swipeLeft());assertTrue(state(screen).draft().ordered().isEmpty());onView(withId(R.id.p09_map)).perform(doubleClick());SystemClock.sleep(400);assertTrue(state(screen).draft().ordered().isEmpty());int[] center=new int[2];screen.onActivity(a->{var v=a.findViewById(R.id.p09_map);v.getLocationOnScreen(center);center[0]+=v.getWidth()/2;center[1]+=v.getHeight()/2;});pinch(center[0],center[1]);SystemClock.sleep(500);assertTrue(state(screen).draft().ordered().isEmpty());}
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
        try(ActivityScenario<RoutePlannerActivity> screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){mapReady(screen);onView(withId(R.id.p09_input)).perform(scrollTo(),replaceText("23.701000,117.429000"),closeSoftKeyboard());onView(withId(R.id.p09_search)).perform(scrollTo(),click());assertEquals(CENTER,state(screen).draft().start().point());onView(withId(R.id.p09_input)).perform(scrollTo(),replaceText("东山县"),closeSoftKeyboard());onView(withId(R.id.p09_search)).perform(scrollTo(),click());long end=SystemClock.elapsedRealtime()+120000;var result=new AtomicReference<PlannerViewModel.Search>();do{screen.onActivity(a->result.set(model(a).search().getValue()));if(!result.get().busy())break;SystemClock.sleep(50);}while(SystemClock.elapsedRealtime()<end);assertFalse(result.get().status(),result.get().places().isEmpty());onView(withText(org.hamcrest.Matchers.startsWith("东山县 ·"))).inRoot(isDialog()).perform(click());assertEquals("东山县",state(screen).draft().end().name());}
    }
    private PlannerViewModel.Search searched(ActivityScenario<RoutePlannerActivity> screen,long millis){
        long end=SystemClock.elapsedRealtime()+millis;var result=new AtomicReference<PlannerViewModel.Search>();
        do{screen.onActivity(a->result.set(model(a).search().getValue()));if(!result.get().busy())return result.get();SystemClock.sleep(50);}while(SystemClock.elapsedRealtime()<end);throw new AssertionError("Offline POI task did not finish: "+result.get().status());
    }
    private void nativeReceipt(String name,org.json.JSONObject proof)throws Exception{
        String configured=InstrumentationRegistry.getArguments().getString("additionalTestOutputDir");File root=new File(configured!=null?new File(configured):new File(app.getExternalMediaDirs()[0],"additional_test_output"),"p0-ui");assertTrue(root.isDirectory()||root.mkdirs());Files.write(new File(root,name).toPath(),proof.toString(2).getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
    @Test public void noMatchingOfflinePoiDoesNotChangeStops()throws Exception{
        try(ActivityScenario<RoutePlannerActivity> screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){
            mapReady(screen);long started=SystemClock.elapsedRealtime();screen.onActivity(a->model(a).searchAll("P09-NO-SUCH-POI-63a8"));var empty=searched(screen,120000);long cold=SystemClock.elapsedRealtime()-started;
            assertTrue(empty.status(),empty.places().isEmpty());assertTrue(empty.status(),empty.status().contains("No matching"));assertTrue(empty.indexedPlaces()>100000);assertEquals(67808,empty.scannedBlocks());assertFalse(empty.cached());assertTrue(state(screen).draft().ordered().isEmpty());
            started=SystemClock.elapsedRealtime();screen.onActivity(a->model(a).searchAll("东山县"));var found=searched(screen,5000);long cached=SystemClock.elapsedRealtime()-started;
            assertTrue(found.status(),found.cached());assertTrue(found.places().stream().anyMatch(p->p.name().equals("东山县")));assertTrue("Reuse a completed index without rereading the map",cached<5000);
            nativeReceipt("p09-poi-native.json",new org.json.JSONObject().put("source",InstrumentationRegistry.getArguments().getString("buildCommit")).put("mapSha256Before",SHA).put("mapSha256After",sha(mapFile)).put("indexedPlaces",empty.indexedPlaces()).put("scannedBlocks",empty.scannedBlocks()).put("completeNoMatchVerified",true).put("cachedQueryVerified",found.cached()).put("coldIndexMillis",cold).put("cachedQueryMillis",cached));
            var backup=mapFile.toPath().resolveSibling("p09-poi-index-source");Files.move(mapFile.toPath(),backup);try{screen.onActivity(a->model(a).searchAll("东山县"));var absent=searched(screen,5000);assertTrue(absent.places().isEmpty());assertTrue(absent.status(),absent.status().contains("offline map"));assertFalse(absent.cached());}finally{Files.move(backup,mapFile.toPath());}
        }
    }
    @Test public void twentyViaOrderReplacementDeletionAndUiReorder(){try(ActivityScenario<RoutePlannerActivity> screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){mapReady(screen);var vias=new ArrayList<PlannerDraft.Stop>();for(int i=0;i<20;i++)vias.add(new PlannerDraft.Stop(fixture.geometry().get(1+i),"Road "+i));var d=new PlannerDraft(draft.start(),draft.end(),vias);screen.onActivity(a->model(a).update(d));assertEquals(20,state(screen).draft().vias().size());var complete=settled(screen);assertNotNull(complete.status(),complete.plan());assertEquals(21,complete.plan().legs().size());onView(withId(R.id.p09_manage)).perform(scrollTo(),click());onData(org.hamcrest.Matchers.anything()).inRoot(isDialog()).atPosition(2).perform(click());onView(withText(R.string.p09_move_up)).inRoot(isDialog()).perform(click());assertEquals(vias.get(1),state(screen).draft().vias().get(0));onView(withId(R.id.p09_manage)).perform(scrollTo(),click());onData(org.hamcrest.Matchers.anything()).inRoot(isDialog()).atPosition(20).perform(click());onView(withText(R.string.p09_delete_via)).inRoot(isDialog()).perform(click());onView(withId(android.R.id.button1)).inRoot(isDialog()).perform(click());assertEquals(19,state(screen).draft().vias().size());var edited=settled(screen);assertNotNull(edited.status(),edited.plan());assertEquals(20,edited.plan().legs().size());onView(withId(R.id.p09_manage)).perform(scrollTo(),click());onData(org.hamcrest.Matchers.anything()).inRoot(isDialog()).atPosition(1).perform(click());onView(withText(R.string.p09_replace_on_map)).inRoot(isDialog()).perform(click());var replacement=draft.vias().get(0).point();onView(withId(R.id.p09_input)).perform(scrollTo(),replaceText(replacement.latitude()+","+replacement.longitude()),closeSoftKeyboard());onView(withId(R.id.p09_search)).perform(scrollTo(),click());assertEquals(19,state(screen).draft().vias().size());assertEquals(replacement,state(screen).draft().vias().get(0).point());var replaced=settled(screen);assertNotNull(replaced.status(),replaced.plan());assertEquals(20,replaced.plan().legs().size());}}
    @Test public void saveReopenLibraryDetailAndExistingFollowGeometry()throws Exception{
        UUID id;try(ActivityScenario<RoutePlannerActivity> screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){mapReady(screen);planned(screen);screen.onActivity(a->model(a).save("P09 native saved road"));var saved=settled(screen);assertNotNull(saved.status(),saved.saved());id=saved.saved();}
        var route=new RouteRepository(new File(app.getFilesDir(),"route-library")).get(id);assertNotNull(route);var matcher=new RouteMatcher(route);assertTrue(matcher.followable());var p=route.segments().get(0).points().get(0);assertEquals(0,matcher.nearest(p.latitude(),p.longitude()).deviationMeters(),.01);
        try(var screen=ActivityScenario.launch(RouteLibraryActivity.intent(app))){SystemClock.sleep(500);onData(org.hamcrest.Matchers.anything()).inAdapterView(withId(R.id.p08_route_list)).atPosition(0).perform(click());SystemClock.sleep(1000);onView(withId(R.id.p08_follow_select)).perform(click());androidx.test.espresso.Espresso.pressBack();}
        assertNull(TrackRecordingService.activeTrackId(app));
    }
    @Test public void missingAndCorruptMapKeepStopsAndNoFakeRoute()throws Exception{
        Files.move(mapFile.toPath(),mapFile.toPath().resolveSibling("p09-map-backup"));try{try(ActivityScenario<RoutePlannerActivity> screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){screen.onActivity(a->model(a).update(draft));var value=settled(screen);assertTrue(value.status(),value.status().contains("NO_MAP"));assertEquals(draft,value.draft());assertNull(value.preview());}}finally{Files.move(mapFile.toPath().resolveSibling("p09-map-backup"),mapFile.toPath());}
        var intact=mapFile.toPath().resolveSibling("p09-intact-copy");Files.move(mapFile.toPath(),intact);try{Files.write(mapFile.toPath(),new byte[]{1,2,3});try(ActivityScenario<RoutePlannerActivity> screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){screen.onActivity(a->model(a).update(draft));var value=settled(screen);assertTrue(value.status(),value.status().contains("CORRUPT_MAP"));assertNull(value.plan());assertEquals(draft,value.draft());}}finally{Files.deleteIfExists(mapFile.toPath());Files.move(intact,mapFile.toPath());}
    }
    @Test public void cancellationRotationAndBoundsFailureDoNotBlockMainThread(){
        try(ActivityScenario<RoutePlannerActivity> screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){mapReady(screen);screen.onActivity(a->{long t=SystemClock.uptimeMillis();model(a).update(draft);assertTrue("Map read must not run on UI",SystemClock.uptimeMillis()-t<500);assertTrue(a.findViewById(R.id.p09_cancel).performClick());});assertNull(state(screen).plan());assertEquals(draft,state(screen).draft());SystemClock.sleep(500);assertTrue(state(screen).status().contains("Cancelled"));screen.recreate();assertEquals(draft,state(screen).draft());screen.onActivity(a->model(a).calculate());assertNotNull(settled(screen).plan());var outside=draft.replace(-1,new PlannerDraft.Stop(new Geo(1.3,103.8),"outside"));screen.onActivity(a->model(a).update(outside));var failed=settled(screen);assertTrue(failed.status(),failed.status().contains("OUTSIDE_MAP"));assertNull(failed.plan());assertEquals(outside,failed.draft());var offroad=new PlannerDraft(draft.start(),new PlannerDraft.Stop(new Geo(23.72,117.49),"Actual offshore point"),List.of());screen.onActivity(a->model(a).update(offroad));var unsnapped=settled(screen);assertTrue(unsnapped.status(),unsnapped.status().contains("SNAP_TOO_FAR"));assertNull(unsnapped.plan());assertEquals(offroad,unsnapped.draft());var isolated=new PlannerDraft(draft.start(),new PlannerDraft.Stop(new Geo(23.72,117.51),"Actual disconnected map point"),List.of());screen.onActivity(a->model(a).update(isolated));var disconnected=settled(screen);assertTrue(disconnected.status(),disconnected.status().contains("DISCONNECTED"));assertNull(disconnected.preview());assertEquals(isolated,disconnected.draft());screen.onActivity(a->{model(a).searchAll("Cancel a real full-map index");assertTrue(a.findViewById(R.id.p09_cancel).performClick());});assertTrue(state(screen).status().contains("Cancelled"));assertTrue(searched(screen,5000).places().isEmpty());screen.onActivity(a->a.setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE));orientation(screen,android.content.res.Configuration.ORIENTATION_LANDSCAPE);assertEquals(isolated,state(screen).draft());screen.onActivity(a->{assertTrue(a.findViewById(R.id.p09_map).getHeight()>0);assertTrue(a.findViewById(R.id.p09_panel).getHeight()<a.findViewById(android.R.id.content).getHeight());});screen.onActivity(a->a.setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT));orientation(screen,android.content.res.Configuration.ORIENTATION_PORTRAIT);}
    }
    @Test public void activeWorkoutKeepsItsGpsOwnerAndHistoryDuringPlanning()throws Exception{
        var repository=new de.dennisguse.opentracks.p0.data.WorkoutRepository(app);var before=repository.list();String gps=PreferencesUtils.getString(R.string.settings_sensor_gps_key,null),heart=PreferencesUtils.getString(R.string.settings_sensor_bluetooth_heart_rate_key,null);
        PreferencesUtils.setString(R.string.settings_sensor_gps_key,"NONE");PreferencesUtils.setString(R.string.settings_sensor_bluetooth_heart_rate_key,"NONE");
        var service=((TrackRecordingService.Binder)serviceRule.bindService(new android.content.Intent(app,TrackRecordingService.class))).getService();de.dennisguse.opentracks.data.models.Track.Id id=null;
        try{
            main(()->{assertFalse(service.isRecording());service.beginGpsAcquisition();de.dennisguse.opentracks.p0.P0GpsPreparationTest.fixture(service);});de.dennisguse.opentracks.p0.P0GpsPreparationTest.ready(service);assertTrue(service.isRecording());id=service.getRecordingStatus().trackId();var active=id;Object creator=service.getTrackPointCreator(),handler=service.getTrackPointCreator().getSensorManager().getGpsHandler();
            var originalPoints=new ArrayList<de.dennisguse.opentracks.data.models.TrackPoint>();repository.forEachPoint(id,originalPoints::add);assertFalse(originalPoints.isEmpty());
            try(ActivityScenario<RoutePlannerActivity> screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){mapReady(screen);screen.onActivity(a->model(a).update(draft));var route=settled(screen);assertNotNull(route.status(),route.plan());main(()->{assertTrue(service.isRecording());assertEquals(active,service.getRecordingStatus().trackId());assertSame(creator,service.getTrackPointCreator());assertSame(handler,service.getTrackPointCreator().getSensorManager().getGpsHandler());});}
            var retained=new ArrayList<de.dennisguse.opentracks.data.models.TrackPoint>();repository.forEachPoint(id,retained::add);assertTrue(retained.size()>=originalPoints.size());assertEquals(before.size()+1,repository.list().size());
        }finally{main(()->{service.cancelGpsAcquisition();service.endCurrentTrack();service.stopIdleSensors();});if(id!=null)repository.delete(id);PreferencesUtils.setString(R.string.settings_sensor_gps_key,gps);PreferencesUtils.setString(R.string.settings_sensor_bluetooth_heart_rate_key,heart);}
        assertEquals(before,repository.list());
    }
    @Test public void eightThemeRealMapScreenshotsAndSavedDetails()throws Exception{
        String oldSize=SystemThemeTestUtils.shell("wm size"),oldDensity=SystemThemeTestUtils.shell("wm density");
        try{SystemThemeTestUtils.shell("wm size 960x1920");SystemThemeTestUtils.shell("wm density 480");
        for(var family:ThemeUtils.Family.values())for(boolean dark:new boolean[]{false,true}){
            PreferencesUtils.setGardeniaTheme(family);SystemThemeTestUtils.night(dark);main(()->AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM));String key="p09-"+family.name().toLowerCase(Locale.ROOT)+"-"+(dark?"dark":"light");UUID id;
            try(ActivityScenario<RoutePlannerActivity> screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){mapReady(screen);expectedNight(screen,dark);screen.onActivity(a->{model(a).update(new PlannerDraft(draft.start(),null,List.of()));a.fit();});tilesReady(screen);captureRenderedMap(screen,key+"-selection");planned(screen);onView(withId(R.id.p09_manage)).perform(scrollTo(),click());P0UiCapture.save(key+"-waypoints");onView(withId(android.R.id.button2)).inRoot(isDialog()).perform(click());screen.onActivity(RoutePlannerActivity::fit);tilesReady(screen);captureRenderedMap(screen,key+"-preview");screen.onActivity(a->model(a).save(key));var saved=settled(screen);assertNotNull(saved.status(),saved.saved());id=saved.saved();}
            try(ActivityScenario<RouteDetailActivity> screen=ActivityScenario.launch(RouteDetailActivity.intent(app,id))){long end=SystemClock.elapsedRealtime()+15000;var data=new AtomicReference<RouteLibraryViewModel.State>();do{screen.onActivity(a->data.set(new ViewModelProvider(a).get(RouteLibraryViewModel.class).state().getValue()));if(data.get().route()!=null&&!data.get().loading())break;SystemClock.sleep(50);}while(SystemClock.elapsedRealtime()<end);assertNotNull(data.get().route());assertTrue(data.get().route().description().contains("W1"));P0UiCapture.save(key+"-saved-detail");}
            new RouteRepository(new File(app.getFilesDir(),"route-library")).delete(id);
        }
        }finally{SystemThemeTestUtils.shell("wm size "+override(oldSize,"size"));SystemThemeTestUtils.shell("wm density "+override(oldDensity,"density"));}
    }
    private void orientation(ActivityScenario<RoutePlannerActivity> screen,int expected){long end=SystemClock.elapsedRealtime()+15000;int[] actual={0};do{screen.onActivity(a->actual[0]=a.getResources().getConfiguration().orientation);if(actual[0]==expected){SystemClock.sleep(250);return;}SystemClock.sleep(50);}while(SystemClock.elapsedRealtime()<end);assertEquals("Actual native orientation",expected,actual[0]);}
    private String override(String text,String kind){var matcher=java.util.regex.Pattern.compile("Override "+kind+": ([0-9x]+)").matcher(text);return matcher.find()?matcher.group(1):"reset";}
    private void expectedNight(ActivityScenario<RoutePlannerActivity> screen,boolean dark){int expected=dark?android.content.res.Configuration.UI_MODE_NIGHT_YES:android.content.res.Configuration.UI_MODE_NIGHT_NO;int[] mode={0};long until=SystemClock.elapsedRealtime()+10000;do{screen.onActivity(a->mode[0]=a.getResources().getConfiguration().uiMode&android.content.res.Configuration.UI_MODE_NIGHT_MASK);if(mode[0]==expected)return;SystemClock.sleep(50);}while(SystemClock.elapsedRealtime()<until);assertEquals("Actual system-followed night mode",expected,mode[0]);}
    private void awaitLibrary(ActivityScenario<RouteLibraryActivity> screen,int expected){
        long until=SystemClock.elapsedRealtime()+15000;int stable=0;String previous="";var diagnostic=new AtomicReference<String>();boolean[] ready={false};
        do{
            screen.onActivity(a->{
                var value=new ViewModelProvider(a).get(RouteLibraryViewModel.class).state().getValue();
                var root=a.findViewById(android.R.id.content);var panel=a.findViewById(R.id.p08_library_empty_panel);var list=(android.widget.ListView)a.findViewById(R.id.p08_route_list);
                var visible=expected==0?panel:list;
                ready[0]=value!=null&&!value.loading()&&value.entries().size()==expected&&list.getCount()==expected
                        &&root.isLaidOut()&&!root.isLayoutRequested()&&visible.isShown()&&visible.isLaidOut()&&!visible.isLayoutRequested()&&visible.getHeight()>0
                        &&a.findViewById(R.id.p08_library_progress).getVisibility()==View.GONE;
                diagnostic.set("state="+value+", root="+root.getWidth()+"x"+root.getHeight()+", viewport="+visible.getWidth()+"x"+visible.getHeight()+", layoutRequested="+visible.isLayoutRequested()+", config="+a.getResources().getConfiguration());
            });
            // LiveData completion precedes the layout traversal after resizing or hiding progress.
            // Require the same measured native layout on consecutive frames, not a fixed sleep.
            String current=diagnostic.get();stable=ready[0]&&current.equals(previous)?stable+1:0;previous=current;
            if(stable>=2)return;SystemClock.sleep(50);
        }while(SystemClock.elapsedRealtime()<until);
        fail("Library model and native layout did not settle: "+diagnostic.get());
    }
    private <T extends android.app.Activity> T resumed(Class<T> type) {
        var found=new AtomicReference<T>();long until=SystemClock.elapsedRealtime()+30000;
        do{main(()->{for(var activity:androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(androidx.test.runner.lifecycle.Stage.RESUMED))if(type.isInstance(activity))found.set(type.cast(activity));});if(found.get()!=null)return found.get();SystemClock.sleep(50);}while(SystemClock.elapsedRealtime()<until);
        throw new AssertionError("Expected resumed "+type.getSimpleName());
    }
    private void assertActions(RouteLibraryActivity activity) {
        var create=(TextView)activity.findViewById(R.id.p08_library_create);var importer=(TextView)activity.findViewById(R.id.p08_library_import);
        for(var view:List.of(create,importer)){assertTrue(view.isShown());assertTrue(view.isEnabled());var rect=new android.graphics.Rect();assertTrue(view.getGlobalVisibleRect(rect));assertEquals(view.getHeight(),rect.height());assertTrue(view.getHeight()>=48*activity.getResources().getDisplayMetrics().density);assertNotNull(view.getContentDescription());}
        assertEquals(activity.getString(R.string.p09_create),create.getText().toString());assertEquals(activity.getString(R.string.p09_import),importer.getText().toString());
        var a=new android.graphics.Rect();var b=new android.graphics.Rect();create.getGlobalVisibleRect(a);importer.getGlobalVisibleRect(b);assertFalse(android.graphics.Rect.intersects(a,b));
    }
    private Route seedRoute(String name)throws Exception {var route=PlannerRoutes.create(new PlannerDraft(draft.start(),draft.end(),List.of()),fixture,name,System.currentTimeMillis());new RouteRepository(new File(app.getFilesDir(),"route-library")).add(List.of(route),false);return route;}
    @Test public void routeLibraryShowsCreateAndImportActions()throws Exception {
        try(var screen=ActivityScenario.<RouteLibraryActivity>launch(RouteLibraryActivity.intent(app))){onView(withId(R.id.p08_library_create)).check(androidx.test.espresso.assertion.ViewAssertions.matches(isDisplayed()));awaitLibrary(screen,0);screen.onActivity(this::assertActions);}
        seedRoute("P091 existing road");try(var screen=ActivityScenario.<RouteLibraryActivity>launch(RouteLibraryActivity.intent(app))){onView(withId(R.id.p08_library_import)).check(androidx.test.espresso.assertion.ViewAssertions.matches(isDisplayed()));awaitLibrary(screen,1);screen.onActivity(this::assertActions);}
    }
    @Test public void createRouteButtonLaunchesPlanner() {
        var inst=InstrumentationRegistry.getInstrumentation();var importer=inst.addMonitor(RouteImportActivity.class.getName(),null,false);
        try(var screen=ActivityScenario.<RouteLibraryActivity>launch(RouteLibraryActivity.intent(app))){onView(withId(R.id.p08_library_create)).perform(click());var planner=resumed(RoutePlannerActivity.class);main(()->assertTrue(planner.getIntent().getBooleanExtra("p09.fromLibrary",false)));androidx.test.espresso.Espresso.pressBack();resumed(RouteLibraryActivity.class);onView(withId(R.id.p08_library_create)).check(androidx.test.espresso.assertion.ViewAssertions.matches(isDisplayed()));assertEquals(0,importer.getHits());}finally{inst.removeMonitor(importer);}
    }
    @Test public void importGpxButtonStillLaunchesImporter() {
        var inst=InstrumentationRegistry.getInstrumentation();var planner=inst.addMonitor(RoutePlannerActivity.class.getName(),null,false);
        try(var screen=ActivityScenario.<RouteLibraryActivity>launch(RouteLibraryActivity.intent(app))){onView(withId(R.id.p08_library_import)).perform(click());resumed(RouteImportActivity.class);assertEquals(0,planner.getHits());androidx.test.espresso.Espresso.pressBack();resumed(RouteLibraryActivity.class);}finally{inst.removeMonitor(planner);}
    }
    @Test public void createRouteButtonPreventsDuplicateLaunch() {
        var inst=InstrumentationRegistry.getInstrumentation();var monitor=inst.addMonitor(RoutePlannerActivity.class.getName(),null,false);
        try(var screen=ActivityScenario.<RouteLibraryActivity>launch(RouteLibraryActivity.intent(app))){onView(withId(R.id.p08_library_create)).perform(new androidx.test.espresso.ViewAction(){public org.hamcrest.Matcher<View> getConstraints(){return isDisplayed();}public String getDescription(){return "Two rapid clicks on the real create button";}public void perform(androidx.test.espresso.UiController ui,View view){view.performClick();view.performClick();ui.loopMainThreadUntilIdle();}});resumed(RoutePlannerActivity.class);assertEquals(1,monitor.getHits());androidx.test.espresso.Espresso.pressBack();resumed(RouteLibraryActivity.class);}finally{inst.removeMonitor(monitor);}
    }
    // Pick the interiors of two actual connected road segments, away from ambiguous junction nodes.
    private Geo roadSegmentMiddle(int index){var a=fixture.geometry().get(index);var b=fixture.geometry().get(index+1);return new Geo((a.latitude()+b.latitude())/2,(a.longitude()+b.longitude())/2);}
    private void awaitMap(RoutePlannerActivity planner){long until=SystemClock.elapsedRealtime()+30000;boolean[] ready={false};do{main(()->ready[0]=planner.offlineMap().mapView()!=null);if(ready[0])return;SystemClock.sleep(50);}while(SystemClock.elapsedRealtime()<until);fail("No real planner map");}
    private PlannerViewModel.State awaitPlan(RoutePlannerActivity planner){long until=SystemClock.elapsedRealtime()+30000;var value=new AtomicReference<PlannerViewModel.State>();do{main(()->value.set(model(planner).state().getValue()));if(!value.get().busy())return value.get();SystemClock.sleep(50);}while(SystemClock.elapsedRealtime()<until);throw new AssertionError(value.get().status());}
    private void awaitTapViewport(RoutePlannerActivity planner,Geo point){
        long until=SystemClock.elapsedRealtime()+30000;int stable=0;boolean[] ready={false};var observed=new AtomicReference<String>();
        do{main(()->{
            var view=planner.offlineMap().mapView();var d=planner.offlineMap().diagnosticViewport();
            var frame=view==null?null:view.getModel().frameBufferModel.getMapPosition();
            ready[0]=view!=null&&view.isLaidOut()&&!view.isLayoutRequested()&&view.hasWindowFocus()&&d!=null&&d.viewWidth()>0&&d.viewHeight()>0&&d.frameWidth()>0&&d.frameHeight()>0
                    &&d.zoom()==20&&new Geo(d.center().latitude,d.center().longitude).distance(point)<.5
                    &&frame!=null&&frame.zoomLevel==20&&new Geo(frame.latLong.latitude,frame.latLong.longitude).distance(point)<.5
                    &&!d.tiles().isEmpty()&&d.tiles().stream().allMatch(OfflineMapView.TileState::cached);
            observed.set("viewport="+d+", frame="+frame);
        });stable=ready[0]?stable+1:0;if(stable>=2)return;SystemClock.sleep(100);}while(SystemClock.elapsedRealtime()<until);
        fail("Actual native tap viewport did not settle: "+observed.get());
    }
    private androidx.test.espresso.ViewAction nativeMapTap(){return new androidx.test.espresso.ViewAction(){
        public org.hamcrest.Matcher<View> getConstraints(){return isDisplayingAtLeast(90);}
        public String getDescription(){return "One native touchscreen DOWN/UP sequence on the actual map";}
        public void perform(androidx.test.espresso.UiController ui,View view){
            var coordinates=androidx.test.espresso.action.GeneralLocation.CENTER.calculateCoordinates(view);long now=SystemClock.uptimeMillis();
            var down=android.view.MotionEvent.obtain(now,now,android.view.MotionEvent.ACTION_DOWN,coordinates[0],coordinates[1],0);
            var up=android.view.MotionEvent.obtain(now,now+30,android.view.MotionEvent.ACTION_UP,coordinates[0],coordinates[1],0);
            down.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);up.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
            try{
                // Espresso SINGLE waits for UI idle after DOWN; a GC/render pause can turn it into LONG.
                // The existing native sequence API queues the pair without that inter-event idle wait.
                assertTrue("Actual touchscreen event pair must be injected",ui.injectMotionEventSequence(List.of(down,up)));
                System.out.println("P091 native map pointer sequence x="+coordinates[0]+", y="+coordinates[1]+", durationMillis=30");
            }catch(androidx.test.espresso.InjectEventSecurityException failure){throw new AssertionError("Native map input injection failed",failure);}
            finally{down.recycle();up.recycle();}
            ui.loopMainThreadUntilIdle();
        }
    };}
    private void mapPoint(RoutePlannerActivity planner,Geo point){
        int[] target={0};main(()->{target[0]=model(planner).target();planner.offlineMap().mapView().setCenter(new LatLong(point.latitude(),point.longitude()));planner.offlineMap().mapView().setZoomLevel((byte)20);});awaitTapViewport(planner,point);onView(withId(R.id.p09_map)).perform(nativeMapTap());
        // Mapsforge confirms a single tap after its double-tap window; Espresso idle is earlier.
        long until=SystemClock.elapsedRealtime()+5000;var selected=new AtomicReference<PlannerDraft.Stop>();
        do{main(()->{var value=model(planner).state().getValue().draft();selected.set(target[0]==0?value.start():value.end());});if(selected.get()!=null){assertTrue("Native map tap must select the displayed road point",selected.get().point().distance(point)<5);return;}SystemClock.sleep(50);}while(SystemClock.elapsedRealtime()<until);
        try{P0UiCapture.save("p091-native-selection-failure-target-"+target[0]);}catch(Exception capture){throw new AssertionError("Could not retain actual native selection failure",capture);}
        fail("Native map selection callback was not delivered for target "+target[0]);
    }
    @Test public void createPlanSaveReturnAndReopenFromLibrary()throws Exception {
        try(var library=ActivityScenario.<RouteLibraryActivity>launch(RouteLibraryActivity.intent(app))){
            onView(withId(R.id.p08_library_create)).perform(click());var planner=resumed(RoutePlannerActivity.class);awaitMap(planner);
            mapPoint(planner,roadSegmentMiddle(0));mapPoint(planner,roadSegmentMiddle(fixture.geometry().size()-2));var planned=awaitPlan(planner);nativeReceipt("p091-entry-selection.json",new org.json.JSONObject().put("source",InstrumentationRegistry.getArguments().getString("buildCommit")).put("start",planned.draft().start().coordinates()).put("end",planned.draft().end().coordinates()).put("status",planned.status()));assertNotNull(planned.status(),planned.plan());assertTrue(planned.plan().geometry().size()>20);assertTrue(planned.plan().meters()>1000);
            // Retain the real map-click path above, then exercise exact coordinate replacement
            // and a waypoint through the same native editor used by the signed acceptance test.
            var selected=planned.draft();var geometry=planned.plan().geometry();int middle=geometry.size()/2;
            var via=new Geo((geometry.get(middle).latitude()+geometry.get(middle+1).latitude())/2,(geometry.get(middle).longitude()+geometry.get(middle+1).longitude())/2);
            Geo[] inputPoints={selected.start().point(),selected.end().point(),via};
            String[] inputKeys={"start","end","via"};var coordinateFixture=new org.json.JSONObject();
            for(int index=0;index<inputPoints.length;index++){
                var point=inputPoints[index];String value=Double.toString(point.latitude())+","+Double.toString(point.longitude());coordinateFixture.put(inputKeys[index],value);
                onView(withId(R.id.p09_target)).perform(scrollTo(),click());onData(org.hamcrest.Matchers.anything()).inAdapterView(isAssignableFrom(ListView.class)).atPosition(index).perform(click());
                onView(withId(R.id.p09_input)).perform(scrollTo(),replaceText(value),closeSoftKeyboard());onView(withId(R.id.p09_input)).check(androidx.test.espresso.assertion.ViewAssertions.matches(withText(value)));onView(withId(R.id.p09_search)).perform(scrollTo(),click());planned=awaitPlan(planner);
                assertNotNull(planned.status(),planned.plan());assertTrue(planned.plan().meters()>1000);assertTrue(planned.plan().geometry().size()>20);
                var actual=index==0?planned.draft().start():index==1?planned.draft().end():planned.draft().vias().get(0);assertEquals(point,actual.point());
            }
            assertEquals(1,planned.draft().vias().size());assertEquals(2,planned.plan().legs().size());
            onView(withId(R.id.p09_save)).perform(scrollTo(),click());onView(withId(R.id.p09_name_input)).perform(replaceText("P091 complete native road"),closeSoftKeyboard());onView(withId(android.R.id.button1)).inRoot(isDialog()).perform(click());resumed(RouteLibraryActivity.class);
            long until=SystemClock.elapsedRealtime()+15000;var repository=new RouteRepository(new File(app.getFilesDir(),"route-library"));List<RouteEntry> entries;do{entries=repository.list().entries();if(!entries.isEmpty())break;SystemClock.sleep(50);}while(SystemClock.elapsedRealtime()<until);assertEquals(1,entries.size());var route=repository.get(entries.get(0).id());assertEquals("P091 complete native road",route.displayName());assertTrue(new RouteMatcher(route).followable());awaitLibrary(library,1);
            onData(org.hamcrest.Matchers.anything()).inAdapterView(withId(R.id.p08_route_list)).atPosition(0).onChildView(withId(R.id.p08_route_name)).perform(click());resumed(RouteDetailActivity.class);SystemClock.sleep(600);onView(withId(R.id.p08_detail_name)).check(androidx.test.espresso.assertion.ViewAssertions.matches(withText(route.displayName())));onView(withId(R.id.p08_detail_map)).perform(click());resumed(RouteMapActivity.class);androidx.test.espresso.Espresso.pressBack();resumed(RouteDetailActivity.class);onView(withId(R.id.p08_follow_select)).perform(click());assertNull(TrackRecordingService.activeTrackId(app));androidx.test.espresso.Espresso.pressBack();resumed(RouteLibraryActivity.class);
            nativeReceipt("p091-entry-e2e.json",new org.json.JSONObject().put("source",InstrumentationRegistry.getArguments().getString("buildCommit")).put("mapSha256",sha(mapFile)).put("fromLibrary",true).put("roadMeters",planned.plan().meters()).put("roadPoints",planned.plan().geometry().size()).put("coordinateFixture",coordinateFixture).put("coordinateEntryVerified",true).put("coordinateRoadLegs",planned.plan().legs().size()).put("savedAndReopened",true).put("staticMapOpened",true).put("selectedForExistingFollow",true));
        }
    }
    private void locale(String tag){main(()->app.getSystemService(android.app.LocaleManager.class).setApplicationLocales(android.os.LocaleList.forLanguageTags(tag)));SystemClock.sleep(600);}
    @Test public void chineseAndEnglishPlannerResourcesAndDialogs()throws Exception {
        var original=app.getSystemService(android.app.LocaleManager.class).getApplicationLocales();
        try{for(String tag:List.of("zh-CN","en")){locale(tag);boolean zh=tag.startsWith("zh");try(var library=ActivityScenario.<RouteLibraryActivity>launch(RouteLibraryActivity.intent(app))){
            onView(withId(R.id.p08_library_create)).check(androidx.test.espresso.assertion.ViewAssertions.matches(withText(zh?"新建路线":"Create route")));onView(withId(R.id.p08_library_import)).check(androidx.test.espresso.assertion.ViewAssertions.matches(withText(zh?"导入 GPX 路线":"Import GPX route")));onView(withId(R.id.p08_library_create)).perform(click());var planner=resumed(RoutePlannerActivity.class);awaitMap(planner);
            onView(withText(zh?"离线路线规划":"Offline route planner")).check(androidx.test.espresso.assertion.ViewAssertions.matches(isDisplayed()));
            main(()->{assertEquals(zh?"设为起点 · S":"Set start · S",planner.getString(R.string.p09_start));assertEquals(zh?"设为终点 · E":"Set destination · E",planner.getString(R.string.p09_end));for(var reason:Reason.values()){String message=PlannerMessages.failure(planner,new Failure(reason,2,"diagnostic must never leak"));assertTrue(message,message.contains(reason.name()));assertFalse(message.contains("diagnostic"));if(zh)assertTrue(message,message.matches("(?s).*[\\p{IsHan}].*"));}});
            for(int id:new int[]{R.id.p09_manage,R.id.p09_search,R.id.p09_calculate,R.id.p09_save})onView(withId(id)).perform(scrollTo()).check(androidx.test.espresso.assertion.ViewAssertions.matches(isDisplayed()));
            onView(withId(R.id.p09_map)).perform(longClick());onView(withText(zh?"设为起点 · S":"Set start · S")).inRoot(isDialog()).check(androidx.test.espresso.assertion.ViewAssertions.matches(isDisplayed()));onView(withText(zh?"设为终点 · E":"Set destination · E")).inRoot(isDialog()).check(androidx.test.espresso.assertion.ViewAssertions.matches(isDisplayed()));androidx.test.espresso.Espresso.pressBack();
            main(()->{assertEquals(zh?"途经点":"Stops",((TextView)planner.findViewById(R.id.p09_manage)).getText().toString());assertEquals(zh?"搜索":"Search",((TextView)planner.findViewById(R.id.p09_search)).getText().toString());assertEquals(zh?"规划路线":"Plan route",((TextView)planner.findViewById(R.id.p09_calculate)).getText().toString());assertEquals(zh?"保存路线":"Save route",((TextView)planner.findViewById(R.id.p09_save)).getText().toString());model(planner).update(draft.replace(-1,new PlannerDraft.Stop(new Geo(1.3,103.8),"outside")));});var failed=awaitPlan(planner);assertTrue(failed.status(),failed.status().contains("OUTSIDE_MAP"));if(zh)assertTrue(failed.status(),failed.status().contains("超出地图范围"));assertNull(failed.plan());
            main(()->model(planner).update(draft));assertNotNull(awaitPlan(planner).plan());onView(withId(R.id.p09_save)).perform(scrollTo(),click());onView(withId(R.id.p09_name_input)).check(androidx.test.espresso.assertion.ViewAssertions.matches(withHint(zh?"路线名称":"Route name")));onView(withId(R.id.p09_name_input)).perform(replaceText(""),closeSoftKeyboard());onView(withId(android.R.id.button1)).inRoot(isDialog()).perform(click());onView(withId(R.id.p09_name_input)).check(androidx.test.espresso.assertion.ViewAssertions.matches(hasErrorText(zh?"请输入路线名称":"Route name required")));P0UiCapture.save("p091-"+tag+"-save-dialog");onView(withId(android.R.id.button2)).inRoot(isDialog()).perform(click());androidx.test.espresso.Espresso.pressBack();resumed(RouteLibraryActivity.class);
        }
        var route=seedRoute("用户 POI name 东山");try(var detail=ActivityScenario.launch(RouteDetailActivity.intent(app,route.id()))){SystemClock.sleep(600);detail.onActivity(a->{String text=((TextView)a.findViewById(R.id.p08_detail_metadata)).getText().toString();assertTrue(text,text.contains(zh?"离线道路路线":"Offline road route"));assertTrue(text,text.contains(route.displayName())||((TextView)a.findViewById(R.id.p08_detail_name)).getText().toString().equals(route.displayName()));});}new RouteRepository(new File(app.getFilesDir(),"route-library")).delete(route.id());
        }}finally{locale(original.toLanguageTags());}
    }
    private void awaitRaster(RoutePlannerActivity planner){long until=SystemClock.elapsedRealtime()+30000;int stable=0;boolean[] ready={false};do{main(()->{var value=planner.offlineMap().diagnosticViewport();ready[0]=value!=null&&!value.tiles().isEmpty()&&value.tiles().stream().allMatch(OfflineMapView.TileState::cached);});stable=ready[0]?stable+1:0;if(stable>=2){SystemClock.sleep(500);return;}SystemClock.sleep(100);}while(SystemClock.elapsedRealtime()<until);fail("Small-screen real road raster did not complete");}
    private void awaitDetail(RouteDetailActivity detail){long until=SystemClock.elapsedRealtime()+15000;boolean[] ready={false};do{main(()->{var value=new ViewModelProvider(detail).get(RouteLibraryViewModel.class).state().getValue();ready[0]=!value.loading()&&value.route()!=null;});if(ready[0])return;SystemClock.sleep(50);}while(SystemClock.elapsedRealtime()<until);fail("Saved route detail did not load");}
    @Test public void eightThemeLibraryActionsAndLargeChineseSmallScreens()throws Exception {
        var original=app.getSystemService(android.app.LocaleManager.class).getApplicationLocales();String oldSize=SystemThemeTestUtils.shell("wm size"),oldDensity=SystemThemeTestUtils.shell("wm density"),oldFont=SystemThemeTestUtils.shell("settings get system font_scale");
        try{locale("zh-CN");SystemThemeTestUtils.shell("wm size 960x1920");SystemThemeTestUtils.shell("wm density 480");SystemThemeTestUtils.shell("settings put system font_scale 1.3");
        for(var family:ThemeUtils.Family.values())for(boolean dark:new boolean[]{false,true}){PreferencesUtils.setGardeniaTheme(family);SystemThemeTestUtils.night(dark);main(()->AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM));String key="p091-"+family.name().toLowerCase(Locale.ROOT)+"-"+(dark?"dark":"light");
            try(var library=ActivityScenario.<RouteLibraryActivity>launch(RouteLibraryActivity.intent(app))){awaitLibrary(library,0);library.onActivity(this::assertActions);P0UiCapture.save(key+"-library-empty");}
            var route=seedRoute(key);try(var library=ActivityScenario.<RouteLibraryActivity>launch(RouteLibraryActivity.intent(app))){awaitLibrary(library,1);library.onActivity(this::assertActions);P0UiCapture.save(key+"-library-saved");}new RouteRepository(new File(app.getFilesDir(),"route-library")).delete(route.id());
        }
        for(String size:List.of("960x1920","1080x1920","1920x960")){
            SystemThemeTestUtils.shell("wm size "+size);String key="p091-zh-large-"+size;UUID savedId;
            try(var library=ActivityScenario.<RouteLibraryActivity>launch(RouteLibraryActivity.intent(app))){
                awaitLibrary(library,0);P0UiCapture.save(key+"-library");library.onActivity(a->{assertActions(a);var panel=a.findViewById(R.id.p08_library_empty_panel);assertTrue("Empty guidance needs a readable scrolling viewport: shown="+panel.isShown()+", height="+panel.getHeight()+", density="+a.getResources().getDisplayMetrics().density+", config="+a.getResources().getConfiguration(),panel.isShown()&&panel.getHeight()>24*a.getResources().getDisplayMetrics().density);});
                onView(withId(R.id.p08_library_create)).perform(click());var planner=resumed(RoutePlannerActivity.class);awaitMap(planner);onView(withId(R.id.p09_manage)).perform(scrollTo(),click());P0UiCapture.save(key+"-stops");onView(withId(android.R.id.button2)).inRoot(isDialog()).perform(click());
                main(()->{model(planner).update(draft);planner.fit();});assertNotNull(awaitPlan(planner).plan());main(planner::fit);awaitRaster(planner);if(size.equals("1920x960"))main(()->assertTrue("Landscape map must retain room for real road geometry and controls",planner.findViewById(R.id.p09_map).getHeight()>160*planner.getResources().getDisplayMetrics().density));P0UiCapture.save(key+"-preview");
                onView(withId(R.id.p09_save)).perform(scrollTo(),click());onView(withId(R.id.p09_name_input)).perform(replaceText(key),closeSoftKeyboard());onView(withId(android.R.id.button1)).inRoot(isDialog()).perform(click());resumed(RouteLibraryActivity.class);awaitLibrary(library,1);library.onActivity(this::assertActions);SystemClock.sleep(4000);P0UiCapture.save(key+"-library-saved");
                savedId=new RouteRepository(new File(app.getFilesDir(),"route-library")).list().entries().get(0).id();onData(org.hamcrest.Matchers.anything()).inAdapterView(withId(R.id.p08_route_list)).atPosition(0).onChildView(withId(R.id.p08_route_name)).perform(click());var detail=resumed(RouteDetailActivity.class);awaitDetail(detail);P0UiCapture.save(key+"-saved-detail");
                for(int identity:new int[]{R.id.p08_detail_map,R.id.p08_follow_select,R.id.p08_follow_start_pause,R.id.p08_follow_end,R.id.p08_detail_rename,R.id.p08_detail_delete}){if(size.equals("1920x960"))onView(withId(identity)).perform(scrollTo());onView(withId(identity)).check(androidx.test.espresso.assertion.ViewAssertions.matches(isDisplayed()));}
                P0UiCapture.save(key+"-detail-actions");androidx.test.espresso.Espresso.pressBack();resumed(RouteLibraryActivity.class);
            }
            new RouteRepository(new File(app.getFilesDir(),"route-library")).delete(savedId);
        }
        }finally{SystemThemeTestUtils.shell("settings put system font_scale "+(oldFont.equals("null")?"1.0":oldFont));SystemThemeTestUtils.shell("wm size "+override(oldSize,"size"));SystemThemeTestUtils.shell("wm density "+override(oldDensity,"density"));locale(original.toLanguageTags());}
    }
}
