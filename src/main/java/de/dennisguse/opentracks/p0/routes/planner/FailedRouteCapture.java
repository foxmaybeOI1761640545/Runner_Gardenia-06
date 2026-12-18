package de.dennisguse.opentracks.p0.routes.planner;
import android.content.Context;
import android.util.AtomicFile;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import de.dennisguse.opentracks.BuildConfig;
/** Private, bounded local evidence. No network or automatic public export. */
public final class FailedRouteCapture {
    public static File save(Context context,PlannerDraft draft,String sha,Throwable failure,PlannerLocation.Fix fix,List<List<RoadGraph.Candidate>> candidates)throws Exception{
        File folder=new File(context.getFilesDir(),"routing-lab/captures");if(!folder.isDirectory()&&!folder.mkdirs())throw new IOException("Capture storage unavailable");
        var stops=new JSONArray();for(var stop:draft.ordered())stops.put(new JSONObject().put("lat",stop.point().latitude()).put("lon",stop.point().longitude()));
        var value=new JSONObject().put("schema",1).put("containsPreciseLocation",true).put("stops",stops).put("mapSha256",sha).put("filterConfiguration","DEFAULT_ON_20").put("queryRadius",1500).put("snapCandidateK",3).put("errorCode",RoutingExperiments.error(failure)).put("time",System.currentTimeMillis()).put("softwareVersion",BuildConfig.VERSION_NAME).put("sourceCommit",BuildConfig.SOURCE_COMMIT);
        var groups=new JSONArray();for(var group:candidates){var choices=new JSONArray();for(var c:group)choices.put(new JSONObject().put("wayId",c.wayId()).put("segment",c.segment()).put("lat",c.road().latitude()).put("lon",c.road().longitude()).put("snapDistance",c.meters()).put("layer",c.layer()).put("bridge",c.bridge()).put("tunnel",c.tunnel()).put("component",c.component()).put("walkable",c.walkable()).put("reason",c.decision()));groups.put(choices);}value.put("snapCandidates",groups);
        if(fix!=null)value.put("gps",new JSONObject().put("lat",fix.point().latitude()).put("lon",fix.point().longitude()).put("accuracy",fix.accuracy()).put("provider",fix.provider()).put("time",fix.timeMillis()).put("cached",fix.cached()).put("approximate",fix.approximate()));
        File target=new File(folder,UUID.randomUUID()+".json");AtomicFile atomic=new AtomicFile(target);FileOutputStream output=null;try{output=atomic.startWrite();output.write(value.toString(2).getBytes(StandardCharsets.UTF_8));atomic.finishWrite(output);}catch(Exception failureWriting){if(output!=null)atomic.failWrite(output);throw failureWriting;}
        File[] rows=folder.listFiles((dir,name)->name.endsWith(".json"));if(rows!=null){Arrays.sort(rows,Comparator.comparingLong(File::lastModified).reversed());for(int i=20;i<rows.length;i++)rows[i].delete();}return target;
    }
    private FailedRouteCapture(){}
}
