package de.dennisguse.opentracks.p0.routes.planner;
import android.Manifest;
import android.app.Application;
import android.content.*;
import android.content.pm.PackageManager;
import android.location.*;
import android.os.*;
import androidx.lifecycle.*;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import de.dennisguse.opentracks.R;
import de.dennisguse.opentracks.p0.map.OfflineMapRepository;
import org.junit.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;
import static de.dennisguse.opentracks.p0.routes.planner.RoadGraph.*;
/** Emulator/test-provider assertions only. Never evidence of physical GNSS. */
public class P092LocationTest {
 @Rule public final androidx.test.rule.GrantPermissionRule permission=androidx.test.rule.GrantPermissionRule.grant(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION);
 private final Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
 private boolean locationEnabled;private LocationManager manager;private File live,backup;
 private void main(Runnable r){InstrumentationRegistry.getInstrumentation().runOnMainSync(r);}
 private void shell(String command)throws Exception{try(var in=new android.os.ParcelFileDescriptor.AutoCloseInputStream(InstrumentationRegistry.getInstrumentation().getUiAutomation().executeShellCommand(command))){in.readAllBytes();}}
 @Before public void setup()throws Exception{
  shell("appops set "+app.getPackageName()+" android:mock_location allow");manager=app.getSystemService(LocationManager.class);locationEnabled=manager.isLocationEnabled();shell("cmd location set-location-enabled true");
  main(()->{manager.addTestProvider(LocationManager.GPS_PROVIDER,false,false,false,false,true,true,true,Criteria.POWER_LOW,Criteria.ACCURACY_FINE);manager.setTestProviderEnabled(LocationManager.GPS_PROVIDER,true);});
  fix(10,0);live=new File(app.getFilesDir(),"offline-maps");backup=new File(app.getFilesDir(),"p092-map-backup-"+UUID.randomUUID());if(live.exists())Files.move(live.toPath(),backup.toPath());
  try(var in=InstrumentationRegistry.getInstrumentation().getContext().getAssets().open("p061/real.map")){new OfflineMapRepository(app).importMap(in,"P092 original real map");}
 }
 private void fix(float accuracy,long ageMillis){main(()->{var l=new Location(LocationManager.GPS_PROVIDER);l.setLatitude(23.701);l.setLongitude(117.429);l.setAccuracy(accuracy);l.setTime(System.currentTimeMillis()-ageMillis);l.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos()-ageMillis*1000000);manager.setTestProviderLocation(LocationManager.GPS_PROVIDER,l);});InstrumentationRegistry.getInstrumentation().waitForIdleSync();}
 @After public void cleanup()throws Exception{de.dennisguse.opentracks.TestApplication.plannerPermissionMode=0;main(()->manager.removeTestProvider(LocationManager.GPS_PROVIDER));shell("appops set "+app.getPackageName()+" android:mock_location default");shell("cmd location set-location-enabled "+locationEnabled);if(live.exists())try(var files=Files.walk(live.toPath())){for(var p:files.sorted(Comparator.reverseOrder()).toList())Files.delete(p);}if(backup.exists())Files.move(backup.toPath(),live.toPath());}
 private PlannerViewModel model(RoutePlannerActivity a){return new ViewModelProvider(a).get(PlannerViewModel.class);}
 private void waitMap(ActivityScenario<RoutePlannerActivity> screen){long until=SystemClock.elapsedRealtime()+30000;boolean[] ready={false};do{screen.onActivity(a->ready[0]=a.offlineMap().mapView()!=null);if(ready[0])return;SystemClock.sleep(50);}while(SystemClock.elapsedRealtime()<until);fail("Map not ready");}
 @Test public void plannerCentersOnLastKnownLocation(){try(ActivityScenario<RoutePlannerActivity> screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){waitMap(screen);screen.onActivity(a->{var v=a.offlineMap().mapView().getModel().mapViewPosition;assertEquals(23.701,v.getCenter().latitude,.0001);assertEquals(117.429,v.getCenter().longitude,.0001);assertEquals(16,v.getZoomLevel());assertNotNull(model(a).location().getValue().fix());});}}
 @Test public void useMyLocationSetsStartPoint(){try(ActivityScenario<RoutePlannerActivity> screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){waitMap(screen);screen.onActivity(a->{var m=model(a);var end=new PlannerDraft.Stop(new Geo(23.702,117.43),"end");var via=new PlannerDraft.Stop(new Geo(23.7015,117.4295),"via");m.update(new PlannerDraft(null,end,List.of(via)));a.findViewById(R.id.p092_use_location).performClick();assertEquals(new Geo(23.701,117.429),m.state().getValue().draft().start().point());assertEquals(1,m.target());assertEquals(end,m.state().getValue().draft().end());assertEquals(List.of(via),m.state().getValue().draft().vias());});}}
 @Test public void locationPermissionRequestedOnlyOnUserAction(){de.dennisguse.opentracks.TestApplication.plannerPermissionMode=1;try(ActivityScenario<RoutePlannerActivity> screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){waitMap(screen);screen.onActivity(a->{assertTrue(a.findViewById(R.id.p092_locate).isShown());assertEquals(PlannerLocation.Status.LOCATION_UNAVAILABLE,model(a).location().getValue().status());assertFalse(model(a).location().getValue().busy());a.findViewById(R.id.p092_locate).performClick();});InstrumentationRegistry.getInstrumentation().waitForIdleSync();screen.onActivity(a->assertEquals(PlannerLocation.Status.LOCATION_PERMISSION_DENIED,model(a).location().getValue().status()));}}
 @Test public void locationPermissionDeniedKeepsManualPlanning(){de.dennisguse.opentracks.TestApplication.plannerPermissionMode=1;try(ActivityScenario<RoutePlannerActivity> screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){waitMap(screen);screen.onActivity(a->a.findViewById(R.id.p092_use_location).performClick());InstrumentationRegistry.getInstrumentation().waitForIdleSync();screen.onActivity(a->{var m=model(a);assertEquals(PlannerLocation.Status.LOCATION_PERMISSION_DENIED,m.location().getValue().status());((android.widget.EditText)a.findViewById(R.id.p09_input)).setText("23.701,117.429");a.findViewById(R.id.p09_search).performClick();assertEquals(new Geo(23.701,117.429),m.state().getValue().draft().start().point());assertTrue(a.findViewById(R.id.p09_input).isEnabled());assertTrue(a.findViewById(R.id.p09_search).isEnabled());});}}
 @Test public void approximateLocationShowsAccuracyWarning(){de.dennisguse.opentracks.TestApplication.plannerPermissionMode=2;try(ActivityScenario<RoutePlannerActivity> screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){waitMap(screen);screen.onActivity(a->{var fix=model(a).location().getValue().fix();assertNotNull(fix);assertTrue(fix.approximate());String text=((android.widget.TextView)a.findViewById(R.id.p092_location_status)).getText().toString();assertTrue(text.contains(a.getString(R.string.p092_warning)));assertTrue(text.contains(a.getString(R.string.p092_cached)));assertTrue(text.contains(a.getString(R.string.p092_approximate)));});}}
 @Test public void staleLocationIsNotPresentedAsFresh(){var f=new PlannerLocation.Fix(new Geo(23.701,117.429),10,"gps",System.currentTimeMillis()-300000,SystemClock.elapsedRealtimeNanos()-300000000000L,true,false);assertEquals(PlannerLocation.Status.LOCATION_UNAVAILABLE,PlannerLocation.classify(f,SystemClock.elapsedRealtimeNanos()));}
 @Test public void locationTimeoutCanBeCancelled(){var statuses=new java.util.concurrent.CopyOnWriteArrayList<PlannerLocation.Status>();main(()->{var locator=new PlannerLocator(app,100);locator.request((f,s)->statuses.add(s));locator.cancel();locator.cancel();});SystemClock.sleep(250);assertFalse(statuses.contains(PlannerLocation.Status.LOCATION_TIMEOUT));}
 @Test public void locationDoesNotStartWorkout(){try(ActivityScenario<RoutePlannerActivity> screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){waitMap(screen);screen.onActivity(a->{assertNull(de.dennisguse.opentracks.services.TrackRecordingService.activeTrackId(app));a.findViewById(R.id.p092_locate).performClick();a.findViewById(R.id.p092_use_location).performClick();assertNull(de.dennisguse.opentracks.services.TrackRecordingService.activeTrackId(app));});}}
 @Test public void locationStartSurvivesConfigurationChange(){try(ActivityScenario<RoutePlannerActivity> screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){waitMap(screen);screen.onActivity(a->a.findViewById(R.id.p092_use_location).performClick());screen.recreate();waitMap(screen);screen.onActivity(a->assertEquals(new Geo(23.701,117.429),model(a).state().getValue().draft().start().point()));}}
 @Test public void newLocationDoesNotOverwriteManualStart(){try(ActivityScenario<RoutePlannerActivity> screen=ActivityScenario.launch(RoutePlannerActivity.intent(app))){waitMap(screen);screen.onActivity(a->{var m=model(a);m.requestLocation(true);m.update(m.state().getValue().draft().replace(0,new PlannerDraft.Stop(new Geo(23.703,117.431),"manual")));});fix(5,0);screen.onActivity(a->assertEquals("manual",model(a).state().getValue().draft().start().name()));}}
}
