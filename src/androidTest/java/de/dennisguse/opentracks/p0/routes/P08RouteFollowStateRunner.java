package de.dennisguse.opentracks.p0.routes;

import android.app.Activity;
import android.content.Intent;
import android.os.*;
import android.os.Process;
import androidx.test.platform.app.InstrumentationRegistry;
import de.dennisguse.opentracks.p0.routes.ui.*;
import de.dennisguse.opentracks.p0.data.WorkoutRepository;
import de.dennisguse.opentracks.services.TrackRecordingService;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.List;
import static de.dennisguse.opentracks.p0.routes.P08FollowFixtures.*;

/** Test APK only. Old transaction runner is untouched; actual follow producer must be killed by adb. */
public final class P08RouteFollowStateRunner extends P08RouteTransactionRunner {
    private File proof(String name){return new File(getTargetContext().getFilesDir(),"p08-follow-"+name+".json");}
    private JSONObject read(File file)throws Exception{return new JSONObject(new String(Files.readAllBytes(file.toPath()),StandardCharsets.UTF_8));}
    private void write(File file,JSONObject value)throws Exception{try(var output=new FileOutputStream(file)){output.write(value.toString(2).getBytes(StandardCharsets.UTF_8));output.getFD().sync();}}
    private void require(boolean value,String message){if(!value)throw new AssertionError(message);}
    @Override public void onStart(){
        var arguments=InstrumentationRegistry.getArguments();if(!"followState".equals(arguments.getString("case"))){super.onStart();return;}
        try{
            String source=arguments.getString("buildCommit");require(source!=null&&source.matches("[0-9a-f]{40}"),"Source required");var route=line(1);File stateFile=new File(getTargetContext().getFilesDir(),"route-follow/state.json");
            if("producer".equals(arguments.getString("mode"))){
                for(var old:repo().list().entries()){require(old.id().getMostSignificantBits()==8,"Only prior dedicated transaction fixtures may be removed");repo().delete(old.id());}repo().add(List.of(route),false);byte[] bytes=Files.readAllBytes(new File(getTargetContext().getFilesDir(),"route-library/routes/"+route.id()+".route").toPath());
                Activity activity=startActivitySync(RouteDetailActivity.intent(getTargetContext(),route.id()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                main(()->RouteFollowController.get(getTargetContext()).start(route.id()));loaded();waitFor("Following before termination",()->state().phase()==RouteFollowController.Phase.FOLLOWING);
                long until=SystemClock.elapsedRealtime()+15_000;boolean saved=false;while(SystemClock.elapsedRealtime()<until){try{saved=read(stateFile).getString("phase").equals("FOLLOWING");if(saved)break;}catch(Exception pending){}SystemClock.sleep(50);}require(saved,"Atomic follow state never committed");require(new WorkoutRepository(getTargetContext()).list().isEmpty(),"Following created workout");
                write(proof("ready"),new JSONObject().put("source",source).put("producerPid",Process.myPid()).put("route",route.id().toString()).put("routeSha256",RouteCodec.sha256(bytes)).put("phase","FOLLOWING"));
                while(true)SystemClock.sleep(1000);
            }else if("verify".equals(arguments.getString("mode"))){
                JSONObject ready=read(proof("ready"));require(source.equals(ready.getString("source")),"Stale producer");require(Process.myPid()!=ready.getInt("producerPid"),"Same process reused");
                Activity activity=startActivitySync(RouteDetailActivity.intent(getTargetContext(),route.id()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));loaded();var restored=state();require(restored.phase()==RouteFollowController.Phase.PAUSED&&restored.restored(),"Process restoration must require explicit resume");require(restored.id().equals(route.id())&&repo().get(route.id()).equals(route),"Route changed");require(restored.progress().completedMeters()==null&&restored.progress().deviationMeters()==null,"Stale progress restored");require(new WorkoutRepository(getTargetContext()).list().isEmpty()&&TrackRecordingService.activeTrackId(getTargetContext())==null,"Restoration created workout");
                String hash=RouteCodec.sha256(Files.readAllBytes(new File(getTargetContext().getFilesDir(),"route-library/routes/"+route.id()+".route").toPath()));require(hash.equals(ready.getString("routeSha256")),"Geometry bytes changed");
                JSONObject result=new JSONObject().put("passed",true).put("source",source).put("api",Build.VERSION.SDK_INT).put("producerPid",ready.getInt("producerPid")).put("recoveryPid",Process.myPid()).put("route",route.id().toString()).put("routeSha256",hash).put("beforePhase","FOLLOWING").put("afterPhase",restored.phase().name()).put("requiresExplicitResume",true).put("staleProgressRestored",false).put("workouts",0);write(proof("result"),result);
                main(()->RouteFollowController.get(getTargetContext()).clear());repo().delete(route.id());main(activity::finish);Bundle output=new Bundle();output.putString("p08FollowVerified","true");finish(Activity.RESULT_OK,output);
            }else throw new AssertionError("Unknown follow probe mode");
        }catch(Throwable error){Bundle output=new Bundle();output.putString("p08FollowVerified","false");output.putString("error",android.util.Log.getStackTraceString(error));finish(Activity.RESULT_CANCELED,output);}
    }
}
