package de.dennisguse.opentracks.p0.routes.planner;

import de.dennisguse.opentracks.p0.routes.*;
import de.dennisguse.opentracks.p0.routes.planner.RoadGraph.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;

/** Existing route-store schema and follow geometry; no new store, database migration, or workout. */
public final class PlannerRoutes {
    private PlannerRoutes(){}
    public static Route create(PlannerDraft draft,Plan plan,String name,long now)throws Failure{
        if(!draft.complete()||plan.snaps().size()!=draft.ordered().size())throw new IllegalArgumentException("Draft and plan differ");
        var points=new ArrayList<RoutePoint>();var digest=new StringBuilder("P09 pedestrian\n");
        for(var stop:draft.ordered())digest.append("STOP:").append(stop.point().latitude()).append(',').append(stop.point().longitude()).append(':').append(stop.name().length()).append(':').append(stop.name()).append('\n');
        int ordinal=0;
        for(int leg=0;leg<plan.legs().size();leg++){
            var line=plan.legs().get(leg).points();
            for(int i=0;i<line.size();i++){
                var p=line.get(i);String label="";
                if(i==0)label=leg==0?"S":"W"+leg;
                if(i==line.size()-1)label=leg==plan.legs().size()-1?"E":"W"+(leg+1);
                if(i==0&&leg>0&&!points.isEmpty())continue;
                points.add(new RoutePoint(p.latitude(),p.longitude(),null,label.isEmpty()?Map.of():Map.of("name",label)));
                digest.append(p.latitude()).append(',').append(p.longitude()).append('\n');
                if(points.size()>RouteLimits.DEFAULT.points())throw new Failure(Reason.RESOURCE_LIMIT,-1,"Route exceeds the existing 20000-point library limit");
            }
        }
        var meta=new LinkedHashMap<String,String>();meta.put("type","Offline pedestrian plan P0.9");meta.put("planner","p09");
        var desc=new StringBuilder("Offline road route. Rendering-map restrictions may be incomplete. Verify local access.\n");
        for(var stop:draft.ordered()){
            String key=ordinal==0?"S":ordinal==draft.ordered().size()-1?"E":"W"+ordinal;
            String label=stop.name();if(label.length()>32)label=label.substring(0,Character.isHighSurrogate(label.charAt(31))?31:32)+"…";
            meta.put("planner."+key,stop.label());desc.append(key).append(": ");if(!label.isEmpty())desc.append(label).append(" · ");desc.append(stop.coordinates()).append('\n');ordinal++;
        }
        meta.put("desc",desc.toString());
        try{
            byte[] bytes=MessageDigest.getInstance("SHA-256").digest(digest.toString().getBytes(StandardCharsets.UTF_8));StringBuilder hash=new StringBuilder();for(byte b:bytes)hash.append(String.format(Locale.ROOT,"%02x",b&255));
            return new Route(UUID.randomUUID(),name.strip(),null,hash.toString(),1,Route.SourceType.RTE,now,meta,List.of(new RouteSegment(points)));
        }catch(NoSuchAlgorithmException impossible){throw new AssertionError(impossible);}
    }
}
