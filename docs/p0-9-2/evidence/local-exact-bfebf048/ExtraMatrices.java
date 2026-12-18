import java.io.*;import java.util.*;import de.dennisguse.opentracks.p0.routes.planner.*;import static de.dennisguse.opentracks.p0.routes.planner.RoadGraph.*;
public class ExtraMatrices {public static void main(String[] args)throws Exception{
 var cases=new LinkedHashMap<String,List<Geo>>();cases.put("dongshan-short",List.of(new Geo(23.701,117.429),new Geo(23.705,117.432)));cases.put("p091-public-multistop",List.of(new Geo(23.712683,117.412493),new Geo(23.698637,117.423275),new Geo(23.688368,117.444007)));
 for(var c:cases.entrySet()){var rows=RoutingExperiments.run(new File(args[0]),c.getValue(),args[1],args[2],null,row->{});RoutingExperiments.export(new File(args[3],c.getKey()),rows);System.out.println(c.getKey()+" "+rows.size()+" rows, success="+rows.stream().filter(r->"SUCCESS".equals(r.values().get("routeStatus"))).count());}
}}
