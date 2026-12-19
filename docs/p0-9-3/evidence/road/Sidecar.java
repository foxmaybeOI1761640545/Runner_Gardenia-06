import java.util.*;
import java.io.*;
import static de.dennisguse.opentracks.p0.routes.planner.RoadGraph.*;
public class Sidecar {
    public static void main(String[] args) throws Exception {
        var budget = new Budget(Limits.DEFAULT);
        var builder = new Builder(budget);
        try(var reader = new BufferedReader(new InputStreamReader(System.in))) {
            String row;
            while ((row = reader.readLine()) != null) {
                String[] columns=row.split("\t");
                Map<String,String> tags=new HashMap<>();
                var nodes = new ArrayList<Geo>();
                var ids = new ArrayList<Long>();
                for(String tag:columns[1].split(";")) {
                    var kv=tag.split("=",2); tags.put(kv[0],kv[1]);
                }
                for (String node:columns[2].split(";")) {
                    var values=node.split(",");
                    ids.add(Long.valueOf(values[0]));
                    nodes.add(new Geo(Double.parseDouble(values[1]),Double.parseDouble(values[2])));
                }
                builder.add(new Road(nodes,tags,Integer.parseInt(tags.getOrDefault("layer","0")),ids,Long.parseLong(columns[0])));
            }
        }
        var graph=builder.build();
        System.out.println(graph.statistics());
        var samples=List.of(List.of(new Geo(23.701,117.429),new Geo(23.705,117.432)),
            List.of(new Geo(23.712683,117.412493),new Geo(23.698637,117.423275),new Geo(23.688368,117.444007)));
        for(var stops:samples) {
            for (int k:List.of(1,3,5,10)) {
                try {
                    var route=graph.plan(stops,budget,k);
                    System.out.printf(Locale.ROOT,"stops=%d K=%d SUCCESS %.2f m maxSnap=%.3f m%n",stops.size(),k,route.meters(),
                        route.snaps().stream().mapToDouble(Snap::meters).max().orElseThrow());
                } catch (Failure f) {System.out.println("stops="+stops.size()+" K="+k+" "+f.reason);}
            }
        }
    }
}
