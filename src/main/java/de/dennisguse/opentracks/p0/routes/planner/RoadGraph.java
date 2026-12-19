package de.dennisguse.opentracks.p0.routes.planner;

import java.io.IOException;
import java.util.*;

/** Pure Java pedestrian graph. Only shared geometry vertices join; screen crossings never do. */
public final class RoadGraph {
    public record Geo(double latitude, double longitude) {
        public Geo {
            if (!Double.isFinite(latitude) || Math.abs(latitude)>85.05112878 || !Double.isFinite(longitude) || Math.abs(longitude)>180)
                throw new IllegalArgumentException("Invalid or unsupported map coordinate");
        }
        public double distance(Geo p) {
            double a=Math.toRadians(latitude), b=Math.toRadians(p.latitude);
            double s=Math.pow(Math.sin((b-a)/2),2)+Math.cos(a)*Math.cos(b)*Math.pow(Math.sin(Math.toRadians(p.longitude-longitude)/2),2);
            return 6371008.8*2*Math.asin(Math.sqrt(Math.min(1,s)));
        }
    }
    public enum Reason { NO_MAP, CORRUPT_MAP, OUTSIDE_MAP, NO_ROADS, SNAP_FAILED, DISCONNECTED, RESOURCE_LIMIT, CANCELLED, MAP_FILE_INVALID, MAP_COVERAGE_LIMIT, NO_ROAD_DATA, NO_WALKABLE_ROAD,
        SNAP_TOO_FAR, SNAP_CANDIDATES_DISCONNECTED, GRAPH_DISCONNECTED, NO_LEGAL_PATH,
        LOCATION_PERMISSION_DENIED, LOCATION_UNAVAILABLE, LOCATION_LOW_ACCURACY, LOCATION_TIMEOUT,
        MEMORY_LIMIT, TIMEOUT, INTERNAL_ERROR }
    public static final class Failure extends IOException {
        public final Reason reason;
        /** 0=start, 1..N=via, final=end; -1=whole request. */
        public final int pointIndex;
        public Failure(Reason reason,int pointIndex,String detail) { super(detail); this.reason=reason;this.pointIndex=pointIndex; }
    }
    public record Limits(int nodes,int segments,int tiles,int waypoints,long millis,double snapMeters) {
        public static final Limits DEFAULT=new Limits(120000,240000,256,20,20000,150);
        public Limits { if(nodes<2||segments<1||tiles<1||waypoints<0||millis<1||!Double.isFinite(snapMeters)||snapMeters<=0)throw new IllegalArgumentException("Invalid limits"); }
    }
    public static final class Budget {
        final Limits limits; private final long started=System.nanoTime();
        public Budget(Limits limits){this.limits=limits;}
        public void check() throws Failure {
            if(Thread.currentThread().isInterrupted())throw new Failure(Reason.CANCELLED,-1,"Route calculation cancelled");
            if((System.nanoTime()-started)/1000000>=limits.millis())throw new Failure(Reason.RESOURCE_LIMIT,-1,"Offline calculation time limit reached; reduce the selected area");
        }
    }
    public record Road(List<Geo> points,Map<String,String> tags,int layer,List<Long> nodeIds,long wayId) {
        public Road(List<Geo> points,Map<String,String> tags,int layer){this(points,tags,layer,List.of(),0);}
        public Road { points=List.copyOf(points);tags=Map.copyOf(tags);nodeIds=List.copyOf(nodeIds);
            if(!nodeIds.isEmpty()&&(nodeIds.size()!=points.size()||nodeIds.stream().anyMatch(id->id<=0)))throw new IllegalArgumentException("Invalid OSM node IDs");
        }
    }
    public record Segment(int a,int b,double meters,double factor,boolean forward,boolean backward,long wayId,int layer,String bridge,String tunnel,String highway) {
        public Segment(int a,int b,double meters,double factor,boolean forward,boolean backward){this(a,b,meters,factor,forward,backward,0,0,"","","");}
    }
    public record Arc(int to,double meters,double cost) {}
    public record Snap(Geo requested,Geo road,double meters,int node) {}
    public record Leg(List<Geo> points,double meters) { public Leg {points=List.copyOf(points);} }
    public record Plan(List<Leg> legs,List<Snap> snaps,double meters) {
        public Plan {legs=List.copyOf(legs);snaps=List.copyOf(snaps);}
        public List<Geo> geometry(){var p=new ArrayList<Geo>();for(var leg:legs)for(var g:leg.points())if(p.isEmpty()||p.get(p.size()-1).distance(g)>.001)p.add(g);return List.copyOf(p);}
    }
    private final List<Geo> nodes;
    private final List<Segment> segments;
    private final List<List<Arc>> adjacency;
    private RoadGraph(List<Geo> nodes,List<Segment> segments,List<List<Arc>> arcs){this.nodes=List.copyOf(nodes);this.segments=List.copyOf(segments);this.adjacency=arcs.stream().map(List::copyOf).toList();}
    public List<Geo> nodes(){return nodes;}
    public List<Segment> segments(){return segments;}
    public static boolean walkable(Map<String,String> t){
        String h=t.getOrDefault("highway","");
        if(!Set.of("footway","path","pedestrian","residential","service","unclassified","tertiary","tertiary_link","living_street","secondary","secondary_link","primary","primary_link","track","steps","bridleway","cycleway").contains(h)||"yes".equals(t.get("area")))return false;
        String foot=t.getOrDefault("foot","");
        if(Set.of("no","private","use_sidepath").contains(foot))return false;
        boolean explicit=Set.of("yes","designated","permissive","destination").contains(foot);
        if(!explicit&&Set.of("no","private").contains(t.getOrDefault("access","")))return false;
        // Conditional restrictions cannot be evaluated from this static rendering map.
        if(t.containsKey("foot:conditional")||t.containsKey("access:conditional")||t.containsKey("foot:forward:conditional")||t.containsKey("foot:backward:conditional"))return false;
        return !h.equals("cycleway")||explicit;
    }
    private static double factor(String highway){return switch(highway){case "footway","pedestrian","living_street"->1;case "path","residential"->1.05;case "steps"->1.8;case "primary","primary_link"->1.6;case "secondary","secondary_link"->1.35;default->1.15;};}
    public static final class Builder {
        private record Key(long lat,long lon,int layer,String structure) {}
        private final Map<Object,Integer> ids=new HashMap<>();
        private final List<Geo> points=new ArrayList<>();
        private final List<Segment> edges=new ArrayList<>();
        private final Set<String> seen=new HashSet<>();
        private final Budget budget;
        public Builder(Budget budget){this.budget=budget;}
        private int node(Geo p,int layer,String structure,Long osmId)throws Failure{
            // Mapsforge stores microdegrees relative to each block's origin. Normalize at that resolution.
            Object key=osmId==null?new Key(Math.round(p.latitude*1e6),Math.round(p.longitude*1e6),layer,structure):osmId;
            Integer old=ids.get(key);if(old!=null){if(osmId!=null&&points.get(old).distance(p)>.3)throw new Failure(Reason.MAP_FILE_INVALID,-1,"Conflicting coordinates for shared OSM node");return old;}
            if(points.size()>=budget.limits.nodes())throw new Failure(Reason.RESOURCE_LIMIT,-1,"Road node limit reached");
            int id=points.size();points.add(p);ids.put(key,id);return id;
        }
        public void add(Road road)throws Failure{
            budget.check();if(!walkable(road.tags()))return;
            boolean bridge=structure(road.tags.get("bridge")),tunnel=structure(road.tags.get("tunnel"));
            String structure=bridge?"bridge":tunnel?"tunnel":"surface";
            String direction=road.tags.getOrDefault("oneway:foot","no");
            boolean forward=!"-1".equals(direction)&&!Set.of("no","private").contains(road.tags.getOrDefault("foot:forward","")), backward=!Set.of("yes","1","true").contains(direction)&&!Set.of("no","private").contains(road.tags.getOrDefault("foot:backward",""));
            if(!forward&&!backward)return;
            double f=factor(road.tags.get("highway"));
            for(int i=1;i<road.points.size();i++){
                if((i&255)==0)budget.check();Geo a=road.points.get(i-1),b=road.points.get(i);
                // A bridge/tunnel terminal can meet a surface Way only at a shared endpoint on the same encoded layer.
                int u=node(a,road.layer,(i==1)?"surface":structure,road.nodeIds.isEmpty()?null:road.nodeIds.get(i-1)),v=node(b,road.layer,(i==road.points.size()-1)?"surface":structure,road.nodeIds.isEmpty()?null:road.nodeIds.get(i));
                // Surface vertices and terminals share their identity; structure interiors stay separate.
                if(u==v)continue;double length=points.get(u).distance(points.get(v));if(length<.01)continue;
                String key=u+":"+v+":"+f+":"+forward+":"+backward;
                String reverse=v+":"+u+":"+f+":"+backward+":"+forward;
                if(seen.contains(key)||seen.contains(reverse))continue;
                if(edges.size()>=budget.limits.segments())throw new Failure(Reason.RESOURCE_LIMIT,-1,"Road segment limit reached");
                seen.add(key);edges.add(new Segment(u,v,length,f,forward,backward,road.wayId,road.layer,road.tags.getOrDefault("bridge",""),road.tags.getOrDefault("tunnel",""),road.tags.getOrDefault("highway","")));
            }
        }
        public RoadGraph build()throws Failure{
            budget.check();if(edges.isEmpty())throw new Failure(Reason.NO_ROADS,-1,"No pedestrian road geometry in the selected area");
            var arcs=new ArrayList<List<Arc>>();for(var ignored:points)arcs.add(new ArrayList<>());
            for(var edge:edges)link(arcs,edge.a,edge.b,edge.meters,edge.factor,edge.forward,edge.backward);
            return new RoadGraph(points,edges,arcs);
        }
        private boolean structure(String value){return value!=null&&!value.isBlank()&&!Set.of("no","false","0").contains(value);}
    }
    private static void link(List<List<Arc>> arcs,int a,int b,double meters,double factor,boolean forward,boolean backward){
        if(forward)arcs.get(a).add(new Arc(b,meters,meters*factor));if(backward)arcs.get(b).add(new Arc(a,meters,meters*factor));
    }
    private record Projection(int segment,double fraction,Geo point,double distance){}
    private Projection snap(Geo p,int index,Budget budget)throws Failure{
        Projection best=null;
        for(int i=0;i<segments.size();i++){
            if((i&255)==0)budget.check();var e=segments.get(i);var a=nodes.get(e.a);var b=nodes.get(e.b);
            double cos=Math.cos(Math.toRadians(p.latitude));double dx=(b.longitude-a.longitude)*cos,dy=b.latitude-a.latitude;
            double x=(p.longitude-a.longitude)*cos,y=p.latitude-a.latitude;
            double f=Math.max(0,Math.min(1,(x*dx+y*dy)/(dx*dx+dy*dy)));
            var q=new Geo(a.latitude+(b.latitude-a.latitude)*f,a.longitude+(b.longitude-a.longitude)*f);double d=p.distance(q);
            if(best==null||d<best.distance)best=new Projection(i,f,q,d);
        }
        if(best==null||best.distance>budget.limits.snapMeters())throw new Failure(Reason.SNAP_FAILED,index,"Point "+(index+1)+" is "+(best==null?"not near a road":Math.round(best.distance)+" m from the nearest walkable road")+"; maximum "+Math.round(budget.limits.snapMeters())+" m");
        return best;
    }
    public Plan plan(List<Geo> stops,Budget budget)throws Failure{
        if(stops.size()<2)throw new IllegalArgumentException("Select start and destination");
        if(stops.size()>budget.limits.waypoints()+2)throw new Failure(Reason.RESOURCE_LIMIT,-1,"At most "+budget.limits.waypoints()+" waypoints");
        budget.check();var coords=new ArrayList<>(nodes);var arcs=new ArrayList<List<Arc>>();for(var row:adjacency)arcs.add(new ArrayList<>(row));
        record Split(double fraction,int id){}
        var splits=new HashMap<Integer,List<Split>>();var snapped=new ArrayList<Snap>();
        for(int i=0;i<stops.size();i++){
            var p=snap(stops.get(i),i,budget);var e=segments.get(p.segment);int id;
            if(p.fraction<1e-8)id=e.a;else if(p.fraction>1-1e-8)id=e.b;
            else{
                var list=splits.computeIfAbsent(p.segment,k->new ArrayList<>());id=-1;
                for(var old:list)if(Math.abs(old.fraction-p.fraction)<1e-9){id=old.id;break;}
                if(id<0){id=coords.size();coords.add(p.point);arcs.add(new ArrayList<>());list.add(new Split(p.fraction,id));}
            }
            snapped.add(new Snap(stops.get(i),coords.get(id),p.distance,id));
        }
        for(var row:splits.entrySet()){
            var e=segments.get(row.getKey());var list=row.getValue();list.add(new Split(0,e.a));list.add(new Split(1,e.b));list.sort(Comparator.comparingDouble(Split::fraction));
            for(int j=1;j<list.size();j++){var a=list.get(j-1);var b=list.get(j);link(arcs,a.id,b.id,coords.get(a.id).distance(coords.get(b.id)),e.factor,e.forward,e.backward);}
        }
        var legs=new ArrayList<Leg>();double meters=0;
        for(int i=1;i<snapped.size();i++){
            var leg=search(coords,arcs,snapped.get(i-1).node,snapped.get(i).node,i,budget);legs.add(leg);meters+=leg.meters;
        }
        if(meters<.1)throw new Failure(Reason.DISCONNECTED,-1,"Selected points produce no measurable road route");
        return new Plan(legs,snapped,meters);
    }
    public record Statistics(int nodes,int edges,int components,double largestRatio,int isolated,int dangling) {}
    private int[] components(){
        int[] ids=new int[nodes.size()];Arrays.fill(ids,-1);var rows=new ArrayList<List<Integer>>();for(var ignored:nodes)rows.add(new ArrayList<>());
        for(var edge:segments){rows.get(edge.a).add(edge.b);rows.get(edge.b).add(edge.a);}
        int component=0;for(int i=0;i<ids.length;i++)if(ids[i]<0){var queue=new ArrayDeque<Integer>();ids[i]=component;queue.add(i);while(!queue.isEmpty()){int u=queue.remove();for(int v:rows.get(u))if(ids[v]<0){ids[v]=component;queue.add(v);}}component++;}return ids;
    }
    public Statistics statistics(){int[] ids=components(),degrees=new int[nodes.size()];var counts=new HashMap<Integer,Integer>();for(int id:ids)counts.merge(id,1,Integer::sum);for(var e:segments){degrees[e.a]++;degrees[e.b]++;}int isolated=0,dangling=0;for(int d:degrees){if(d==0)isolated++;if(d==1)dangling++;}int largest=counts.values().stream().mapToInt(Integer::intValue).max().orElse(0);return new Statistics(nodes.size(),segments.size(),counts.size(),nodes.isEmpty()?0:(double)largest/nodes.size(),isolated,dangling);}
    public record Candidate(int segment,long wayId,Geo road,double meters,int layer,String bridge,String tunnel,int component,boolean walkable,String decision) {}
    private List<Projection> projections(Geo point,int k,Budget budget)throws Failure{
        if(k<1||k>10)throw new IllegalArgumentException("K must be 1..10");
        var best=new ArrayList<Projection>();
        for(int i=0;i<segments.size();i++){
            if((i&255)==0)budget.check();var e=segments.get(i);var a=nodes.get(e.a);var b=nodes.get(e.b);
            double cos=Math.cos(Math.toRadians(point.latitude)),dx=(b.longitude-a.longitude)*cos,dy=b.latitude-a.latitude;
            double x=(point.longitude-a.longitude)*cos,y=point.latitude-a.latitude;
            double fraction=Math.max(0,Math.min(1,(x*dx+y*dy)/(dx*dx+dy*dy)));
            var q=new Geo(a.latitude+(b.latitude-a.latitude)*fraction,a.longitude+(b.longitude-a.longitude)*fraction);double d=point.distance(q);
            if(d<=Math.min(150, budget.limits.snapMeters())){
                // Several arms can project onto exactly the same junction. They have
                // identical directed reachability. Reserve K for distinct snap nodes.
                int endpoint = fraction < 1e-8 ? e.a : fraction > 1-1e-8 ? e.b : -1;
                if (endpoint >= 0 && best.stream().anyMatch(old -> {
                    Segment s = segments.get(old.segment);
                    return (old.fraction < 1e-8 && s.a == endpoint) || (old.fraction > 1-1e-8 && s.b == endpoint);
                })) continue;
                best.add(new Projection(i,fraction,q,d));best.sort(Comparator.comparingDouble(Projection::distance).thenComparingInt(Projection::segment));if(best.size()>k)best.remove(best.size()-1);
            }
        }
        return best;
    }
    public List<Candidate> candidates(Geo point,int k,Budget budget)throws Failure{
        int[] ids=components();var result=new ArrayList<Candidate>();for(var p:projections(point,k,budget)){var e=segments.get(p.segment);result.add(new Candidate(p.segment,e.wayId,p.point,p.distance,e.layer,e.bridge,e.tunnel,ids[e.a],true,"WITHIN_150M_LEGAL_GEOMETRY"));}return List.copyOf(result);
    }
    public Plan planWalking(List<Geo> stops, Budget budget) throws Failure {
        try { return plan(stops, budget, 3); }
        catch (Failure failure) {
            if (failure.reason != Reason.SNAP_CANDIDATES_DISCONNECTED && failure.reason != Reason.NO_LEGAL_PATH)
                throw failure;
            return plan(stops, budget, 10);
        }
    }
    /** Joint candidate selection: an intermediate stop has one identity for both adjacent legs. */
    public Plan plan(List<Geo> stops,Budget budget,int k)throws Failure{
        if(k==1)return plan(stops,budget);
        if(stops.size()<2)throw new IllegalArgumentException("Select start and destination");
        if(stops.size()>budget.limits.waypoints()+2)throw new Failure(Reason.RESOURCE_LIMIT,-1,"Too many waypoints");
        var choices=new ArrayList<List<Projection>>();for(int i=0;i<stops.size();i++){
            var row=projections(stops.get(i),k,budget);if(row.isEmpty())throw new Failure(Reason.SNAP_TOO_FAR,i,"No legal candidate inside unchanged snap radius");choices.add(row);
        }
        var coords=new ArrayList<>(nodes);var arcs=new ArrayList<List<Arc>>();for(var row:adjacency)arcs.add(new ArrayList<>(row));
        record Split(double fraction,int id){}var splits=new HashMap<Integer,List<Split>>();var snapped=new ArrayList<List<Snap>>();
        var componentRows=new ArrayList<List<Integer>>();int[] component=components();
        for(int i=0;i<choices.size();i++){
            var row=new ArrayList<Snap>();var comp=new ArrayList<Integer>();
            for(var p:choices.get(i)){var e=segments.get(p.segment);int id;
                if(p.fraction<1e-8)id=e.a;else if(p.fraction>1-1e-8)id=e.b;
                else{var list=splits.computeIfAbsent(p.segment,ignored->new ArrayList<>());id=-1;for(var old:list)if(Math.abs(old.fraction-p.fraction)<1e-9){id=old.id;break;}
                    if(id<0){id=coords.size();coords.add(p.point);arcs.add(new ArrayList<>());list.add(new Split(p.fraction,id));}}
                row.add(new Snap(stops.get(i),coords.get(id),p.distance,id));comp.add(component[e.a]);
            }snapped.add(row);componentRows.add(comp);
        }
        for(var row:splits.entrySet()){var e=segments.get(row.getKey());var list=row.getValue();list.add(new Split(0,e.a));list.add(new Split(1,e.b));list.sort(Comparator.comparingDouble(Split::fraction));for(int j=1;j<list.size();j++){var a=list.get(j-1);var b=list.get(j);link(arcs,a.id,b.id,coords.get(a.id).distance(coords.get(b.id)),e.factor,e.forward,e.backward);}}
        double[][] cost=new double[stops.size()][k];int[][] previous=new int[stops.size()][k];Leg[][] chosen=new Leg[stops.size()][k];
        for(int i=0;i<stops.size();i++){Arrays.fill(cost[i],Double.POSITIVE_INFINITY);Arrays.fill(previous[i],-1);}
        for(int j=0;j<snapped.get(0).size();j++)cost[0][j]=2*snapped.get(0).get(j).meters;
        for(int i=1;i<stops.size();i++){
            boolean connected=false;
            for(int b=0;b<snapped.get(i).size();b++)for(int a=0;a<snapped.get(i-1).size();a++){
                budget.check();if(!Double.isFinite(cost[i-1][a])||!componentRows.get(i-1).get(a).equals(componentRows.get(i).get(b)))continue;
                connected=true;Leg leg;try{leg=search(coords,arcs,snapped.get(i-1).get(a).node,snapped.get(i).get(b).node,i,budget);}catch(Failure failure){if(failure.reason==Reason.DISCONNECTED)continue;throw failure;}
                double total=cost[i-1][a]+leg.meters+2*snapped.get(i).get(b).meters;
                if(total<cost[i][b]){cost[i][b]=total;previous[i][b]=a;chosen[i][b]=leg;}
            }
            if(Arrays.stream(cost[i]).noneMatch(Double::isFinite))throw new Failure(connected?Reason.NO_LEGAL_PATH:Reason.SNAP_CANDIDATES_DISCONNECTED,i,"No legal path through ordered snap candidates");
        }
        int last=stops.size()-1,index=0;for(int j=1;j<k;j++)if(cost[last][j]<cost[last][index])index=j;
        var legs=new ArrayList<Leg>();var selected=new ArrayList<Snap>();double meters=0;
        for(int i=last;i>=0;i--){selected.add(snapped.get(i).get(index));if(i>0){var leg=chosen[i][index];legs.add(leg);meters+=leg.meters;index=previous[i][index];}}
        Collections.reverse(legs);Collections.reverse(selected);if(meters<.1)throw new Failure(Reason.NO_LEGAL_PATH,-1,"No measurable route");return new Plan(legs,selected,meters);
    }
    private static Leg search(List<Geo> points,List<List<Arc>> arcs,int from,int to,int stop,Budget budget)throws Failure{
        record QueueNode(int id,double cost,double priority){}
        var queue=new PriorityQueue<QueueNode>(Comparator.comparingDouble(QueueNode::priority));
        double[] costs=new double[points.size()];Arrays.fill(costs,Double.POSITIVE_INFINITY);costs[from]=0;
        int[] previous=new int[points.size()];Arrays.fill(previous,-1);queue.add(new QueueNode(from,0,points.get(from).distance(points.get(to))));int visits=0;
        while(!queue.isEmpty()){
            budget.check();if(++visits>budget.limits.nodes()*6L)throw new Failure(Reason.RESOURCE_LIMIT,stop,"Route search expansion limit reached");
            var current=queue.remove();int u=current.id;if(current.cost>costs[u])continue;
            if(u==to){
                var ids=new ArrayList<Integer>();for(int v=to;v!=-1;v=previous[v])ids.add(v);Collections.reverse(ids);
                var geometry=ids.stream().map(points::get).toList();double meters=0;for(int i=1;i<geometry.size();i++)meters+=geometry.get(i-1).distance(geometry.get(i));return new Leg(geometry,meters);
            }
            for(var edge:arcs.get(u)){
                double cost=current.cost+edge.cost;if(cost>=costs[edge.to])continue;costs[edge.to]=cost;previous[edge.to]=u;
                queue.add(new QueueNode(edge.to,cost,cost+points.get(edge.to).distance(points.get(to))));
            }
        }
        throw new Failure(Reason.DISCONNECTED,stop,"No connected pedestrian road path to point "+(stop+1)+" in the bounded map area; selected points are retained");
    }
}
