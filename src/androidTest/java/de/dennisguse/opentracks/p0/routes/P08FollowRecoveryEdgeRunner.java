package de.dennisguse.opentracks.p0.routes;

import android.app.Activity;
import android.content.Intent;
import android.os.*;
import android.os.Process;
import androidx.test.platform.app.InstrumentationRegistry;
import de.dennisguse.opentracks.TestRunner;
import de.dennisguse.opentracks.p0.data.WorkoutRepository;
import de.dennisguse.opentracks.p0.routes.ui.*;
import de.dennisguse.opentracks.services.TrackRecordingService;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Set;
import org.json.JSONObject;
import static de.dennisguse.opentracks.p0.routes.P08FollowFixtures.*;

/** Dedicated cold-process fixture runner, never part of JUnit passed counts. No production reset hooks. */
public final class P08FollowRecoveryEdgeRunner extends TestRunner {
    private static final Set<String> CASES=Set.of("corrupt","unsupportedSchema","deletedRoute","selected","paused","ended","none","backupRecovery");
    private File proof(String name){return new File(getTargetContext().getFilesDir(),"p08-edge-"+name+".json");}
    private JSONObject read(File file)throws Exception{return new JSONObject(new String(Files.readAllBytes(file.toPath()),StandardCharsets.UTF_8));}
    private void write(File file,String text)throws Exception {try(var out=new FileOutputStream(file)){out.write(text.getBytes(StandardCharsets.UTF_8));out.getFD().sync();}}
    private void require(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    private String hash(File file)throws Exception{return RouteCodec.sha256(Files.readAllBytes(file.toPath()));}
    @Override public void onStart(){
        try {
            var args=InstrumentationRegistry.getArguments();String name=args.getString("case"),source=args.getString("buildCommit"),mode=args.getString("mode");
            require(CASES.contains(name)&&source!=null&&source.matches("[0-9a-f]{40}"),"Exact edge case and source required");
            Route route=line(91);File routeFile=new File(getTargetContext().getFilesDir(),"route-library/routes/"+route.id()+".route");
            File stateFile=new File(getTargetContext().getFilesDir(),"route-follow/state.json"),backup=new File(stateFile.getPath()+".bak");
            String expected=switch(name){case "selected"->"SELECTED";case "paused","backupRecovery"->"PAUSED";case "ended"->"ENDED";default->"NONE";};
            boolean invalid=Set.of("corrupt","unsupportedSchema","deletedRoute").contains(name);
            if("producer".equals(mode)) {
                Files.deleteIfExists(proof("ready").toPath());Files.deleteIfExists(proof("result").toPath());
                for(var old:repo().list().entries()){require(old.id().equals(route.id()),"Refuse to remove non-edge fixture");repo().delete(old.id());}
                repo().add(List.of(route),false);String geometry=hash(routeFile);
                require(stateFile.getParentFile().isDirectory()||stateFile.getParentFile().mkdirs(),"Follow directory unavailable");
                Files.deleteIfExists(backup.toPath());Files.deleteIfExists(new File(stateFile.getPath()+".new").toPath());
                var saved=new JSONObject().put("schema",name.equals("unsupportedSchema")?999:1).put("phase",name.equals("backupRecovery")||name.equals("deletedRoute")?"FOLLOWING":expected);
                if(!expected.equals("NONE")||name.equals("deletedRoute")||name.equals("unsupportedSchema"))saved.put("route",route.id().toString());
                write(stateFile,name.equals("corrupt")||name.equals("backupRecovery")?"{truncated-invalid-follow-state":saved.toString());
                if(name.equals("backupRecovery"))write(backup,saved.toString());
                if(name.equals("deletedRoute"))repo().delete(route.id());
                require(new WorkoutRepository(getTargetContext()).list().isEmpty(),"Fixture unexpectedly created workout");
                write(proof("ready"),new JSONObject().put("source",source).put("case",name).put("producerPid",Process.myPid()).put("route",route.id().toString()).put("routeSha256",geometry).put("savedStateSha256",hash(stateFile)).put("expectedPhase",expected).toString(2));
                long deadline=SystemClock.elapsedRealtime()+60_000;while(SystemClock.elapsedRealtime()<deadline)SystemClock.sleep(100);
                throw new AssertionError("Host did not terminate producer");
            } else if("verify".equals(mode)) {
                var ready=read(proof("ready"));require(source.equals(ready.getString("source"))&&name.equals(ready.getString("case")),"Stale rendezvous");require(Process.myPid()!=ready.getInt("producerPid"),"Verifier must be a different actual process");
                require(hash(stateFile).equals(ready.getString("savedStateSha256")),"Fixture state changed before cold restore");
                var emissions=new java.util.concurrent.atomic.AtomicInteger();
                androidx.lifecycle.Observer<RouteFollowController.State> observer=value->emissions.incrementAndGet();
                main(()->RouteFollowController.get(getTargetContext()).state().observeForever(observer));
                waitFor("Cold restore emitted beyond initial NONE",()->emissions.get()>=2&&!state().loading()&&(invalid?state().error()!=null:expected.equals(state().phase().name())&&(expected.equals("NONE")||state().route()!=null)));
                Activity activity=startActivitySync(RouteDetailActivity.intent(getTargetContext(),route.id()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                waitFor("Actual asynchronous cold restore",()->!state().loading()&&(invalid?state().error()!=null:expected.equals(state().phase().name())&&(expected.equals("NONE")||state().route()!=null)));
                var restored=state();require(restored.phase().name().equals(expected),"Unsafe restored phase");
                require(restored.position()==null,"Old GPS fix restored");require(restored.progress()==null||(restored.progress().completedMeters()==null&&restored.progress().deviationMeters()==null),"Old progress restored");
                require(restored.restored()==name.equals("backupRecovery"),"Explicit-resume restoration marker differs");
                if(expected.equals("NONE"))require(restored.id()==null&&restored.route()==null&&restored.geometry()==null,"Invalid state retained route");
                else require(route.id().equals(restored.id())&&route.equals(restored.route())&&restored.geometry()!=null,"Restored geometry differs");
                if(name.equals("deletedRoute"))require(repo().get(route.id())==null&&!routeFile.exists(),"Deleted route resurrected");
                else require(route.equals(repo().get(route.id()))&&hash(routeFile).equals(ready.getString("routeSha256")),"Existing route bytes changed");
                require(new WorkoutRepository(getTargetContext()).list().isEmpty()&&TrackRecordingService.activeTrackId(getTargetContext())==null,"Cold recovery created workout");
                var result=new JSONObject().put("passed",true).put("source",source).put("case",name).put("api",Build.VERSION.SDK_INT).put("producerPid",ready.getInt("producerPid")).put("recoveryPid",Process.myPid()).put("route",route.id().toString()).put("routeSha256",ready.getString("routeSha256")).put("savedStateSha256",ready.getString("savedStateSha256")).put("afterPhase",restored.phase().name()).put("restored",restored.restored()).put("errorReported",restored.error()!=null).put("staleFixRestored",false).put("staleProgressRestored",false).put("routeRetained",!name.equals("deletedRoute")).put("workouts",0);
                write(proof("result"),result.toString(2));main(()->{RouteFollowController.get(getTargetContext()).state().removeObserver(observer);RouteFollowController.get(getTargetContext()).clear();});if(repo().get(route.id())!=null)repo().delete(route.id());main(activity::finish);
                Bundle output=new Bundle();output.putString("p08EdgeVerified","true");finish(Activity.RESULT_OK,output);
            } else throw new AssertionError("Unknown edge mode");
        } catch(Throwable error){Bundle output=new Bundle();output.putString("p08EdgeVerified","false");output.putString("error",android.util.Log.getStackTraceString(error));finish(Activity.RESULT_CANCELED,output);}
    }
}
