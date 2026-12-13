package de.dennisguse.opentracks.p0.routes;

import android.app.Activity;
import android.content.Context;
import android.os.SystemClock;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;
import de.dennisguse.opentracks.p0.P0UiCapture;
import de.dennisguse.opentracks.p0.routes.ui.RouteFollowController;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import static org.junit.Assert.*;

/** Synthetic, test-only planned geometry; no production preview data. */
final class P08FollowFixtures {
    static final Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
    static void main(Runnable action){if(android.os.Looper.myLooper()==android.os.Looper.getMainLooper())action.run();else InstrumentationRegistry.getInstrumentation().runOnMainSync(action);}
    static RouteRepository repo(){return new RouteRepository(new File(context.getFilesDir(),"route-library"));}
    static Route route(int ordinal,List<RouteSegment> segments){return new Route(new UUID(80,ordinal),"Synthetic planned coast "+ordinal,"p08-follow-fixture.gpx",RouteCodec.sha256(("P08-follow-"+ordinal).getBytes(StandardCharsets.UTF_8)),1,Route.SourceType.TRK,1_790_000_000_000L,Map.of("name","Synthetic coast","desc","Native test fixture; not a real recorded workout."),segments);}
    static RoutePoint point(double lat,double lon){return new RoutePoint(lat,lon,12.0,Map.of());}
    static Route line(int ordinal){return route(ordinal,List.of(new RouteSegment(List.of(point(1.3,103.8),point(1.302,103.8)))));}
    static void clean()throws Exception{main(()->RouteFollowController.get(context).clear());for(var entry:repo().list().entries()){assertEquals("Remove only this test's routes",80,entry.id().getMostSignificantBits());repo().delete(entry.id());}}
    static void closeActivities(){main(()->{for(Stage stage:Stage.values())if(stage!=Stage.DESTROYED)for(Activity activity:new ArrayList<>(ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(stage)))activity.finish();});InstrumentationRegistry.getInstrumentation().waitForIdleSync();}
    static <T extends Activity>T current(Class<T> type){AtomicReference<T> ref=new AtomicReference<>();main(()->{for(Activity activity:ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED))if(type.isInstance(activity)&&activity.hasWindowFocus())ref.set(type.cast(activity));});return ref.get();}
    static void waitFor(String description,BooleanSupplier condition){long until=SystemClock.elapsedRealtime()+15_000;while(SystemClock.elapsedRealtime()<until){if(condition.getAsBoolean())return;SystemClock.sleep(50);}fail(description);}
    static <T extends Activity>T await(Class<T> type){AtomicReference<T> ref=new AtomicReference<>();waitFor("Focused "+type.getSimpleName(),()->{ref.set(current(type));return ref.get()!=null;});return ref.get();}
    static RouteFollowController.State state(){AtomicReference<RouteFollowController.State> ref=new AtomicReference<>();main(()->ref.set(RouteFollowController.get(context).snapshot()));return ref.get();}
    static void loaded(){waitFor("Route selection worker",()->!state().loading()&&state().route()!=null);}
    static File output(String folder){String extra=InstrumentationRegistry.getArguments().getString("additionalTestOutputDir");File base=extra==null?new File(context.getExternalMediaDirs()[0],"additional_test_output"):new File(extra);File out=new File(base,folder);assertTrue(out.isDirectory()||out.mkdirs());return out;}
    static void capture(String name,org.json.JSONArray rows,String theme,int mode)throws Exception{P0UiCapture.save(name);File image=new File(output("p0-ui"),name+".png");rows.put(new org.json.JSONObject().put("file",image.getName()).put("sha256",RouteCodec.sha256(Files.readAllBytes(image.toPath()))).put("theme",theme).put("mode",mode).put("native",true));}
    static void proof(String folder,org.json.JSONArray rows)throws Exception{var json=new org.json.JSONObject().put("source",InstrumentationRegistry.getArguments().getString("buildCommit")).put("api",android.os.Build.VERSION.SDK_INT).put("captures",rows).put("visualReview","PENDING_ACTUAL_REVIEW");Files.write(new File(output(folder),"screenshots.json").toPath(),json.toString(2).getBytes(StandardCharsets.UTF_8));}
}
