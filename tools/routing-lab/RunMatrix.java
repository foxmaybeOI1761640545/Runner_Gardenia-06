import java.io.*;
import java.nio.file.*;
import java.util.*;
import de.dennisguse.opentracks.p0.routes.planner.*;
import static de.dennisguse.opentracks.p0.routes.planner.RoadGraph.*;
public class RunMatrix {
 public static void main(String[] args)throws Exception{
  File map=new File(args[0]);String sha=args[1],source=args[2];File output=new File(args[3]);
  var stops=List.of(new Geo(23.701,117.429),new Geo(23.705,117.432));
  var rows=RoutingExperiments.run(map,stops,sha,source,null,row->System.out.println(row.values().get("filterConfiguration")+" r="+row.values().get("queryRadius")+" k="+row.values().get("snapCandidateK")+" "+row.values().get("routeStatus")));
  RoutingExperiments.export(output,rows);if(rows.size()!=72)throw new AssertionError("Expected 72 actual combinations");
 }
}
