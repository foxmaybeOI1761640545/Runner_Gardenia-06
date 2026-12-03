package de.dennisguse.opentracks.p0.routes.follow;

import de.dennisguse.opentracks.p0.routes.Route;
import de.dennisguse.opentracks.p0.routes.RouteDistance;
import java.util.*;

/** Foreground read-only geometry math. Never mutates a recorded position or joins route segments. */
public final class RouteMatcher {
    public enum Status { WAITING_FIX, TRACKING, OFF_ROUTE, POOR_ACCURACY, STALE_FIX, INVALID_FIX, JUMP_REJECTED, AMBIGUOUS, REACQUIRING, UNSUPPORTED_GEOMETRY }
    public record Fix(double latitude, double longitude, double accuracyMeters, long capturedMillis, long observedElapsedMillis) {}
    public record Projection(double deviationMeters, double alongMeters, int segment, int edge) {}
    public record Result(Status status, Double totalMeters, Double completedMeters, Double remainingMeters, Double fraction, Double deviationMeters) {}
    // Fixed validation safeguards, not a configurable navigation/off-route alert system.
    public static final double MAX_ACCURACY_METERS = 30, MAX_MOTION_METERS_PER_SECOND = 45;
    public static final long MAX_FIX_AGE_MILLIS = 5_000, MAX_FUTURE_MILLIS = 2_000, REACQUIRE_GAP_MILLIS = 15_000;
    private static final double R = RouteDistance.EARTH_METERS;
    private record Vec(double x,double y,double z) {
        Vec plus(Vec p){return new Vec(x+p.x,y+p.y,z+p.z);} Vec times(double k){return new Vec(x*k,y*k,z*k);}
        double dot(Vec p){return x*p.x+y*p.y+z*p.z;} Vec cross(Vec p){return new Vec(y*p.z-z*p.y,z*p.x-x*p.z,x*p.y-y*p.x);}
        double length(){return Math.sqrt(dot(this));} Vec unit(){double n=length();return n<1e-15?null:times(1/n);}
    }
    private record Edge(Vec a,Vec b,Vec normal,double angle,double startMeters,int segment,int ordinal) {}
    private final List<Edge> edges;
    private final Double total;
    private final boolean supported;
    private Double completed;
    private Fix previous;
    private boolean reacquiring;
    private int stable;
    private long lastTrackedElapsed = -1;
    private Double lastReacquired;
    private Result result;
    public RouteMatcher(Route route) {
        Objects.requireNonNull(route);List<Edge> next=new ArrayList<>();double cumulative=0;boolean ambiguous=false;int segment=0;
        for(var part:route.segments()){
            for(int i=1;i<part.points().size();i++){
                var p=part.points().get(i-1);var q=part.points().get(i);Vec a=vector(p.latitude(),p.longitude()),b=vector(q.latitude(),q.longitude());double arc=angle(a,b);
                double length=RouteDistance.meters(p.latitude(),p.longitude(),q.latitude(),q.longitude());
                if(Math.PI-arc<1e-7)ambiguous=true;
                Vec normal=a.cross(b).unit();if(normal!=null&&arc>1e-12&&Math.PI-arc>=1e-7)next.add(new Edge(a,b,normal,arc,cumulative,segment,i-1));
                cumulative+=length;
            }
            segment++;
        }
        edges=List.copyOf(next);var length=route.distanceMeters();total=length.isPresent()?length.getAsDouble():null;supported=!ambiguous&&!edges.isEmpty()&&total!=null&&total>0;result=make(supported?Status.WAITING_FIX:Status.UNSUPPORTED_GEOMETRY,null);
    }
    public boolean followable(){return supported;}
    public int edgeCount(){return edges.size();}
    public Result result(){return result;}
    public void reset(){completed=null;previous=null;reacquiring=false;stable=0;lastReacquired=null;lastTrackedElapsed=-1;result=make(supported?Status.WAITING_FIX:Status.UNSUPPORTED_GEOMETRY,null);}
    private static Vec vector(double latitude,double longitude){double p=Math.toRadians(latitude),l=Math.toRadians(longitude);return new Vec(Math.cos(p)*Math.cos(l),Math.cos(p)*Math.sin(l),Math.sin(p));}
    private static double angle(Vec a,Vec b){return Math.atan2(a.cross(b).length(),Math.max(-1,Math.min(1,a.dot(b))));}
    private static boolean coordinate(double latitude,double longitude){return Double.isFinite(latitude)&&Double.isFinite(longitude)&&Math.abs(latitude)<=90&&Math.abs(longitude)<=180;}
    private static Projection project(Vec p,Edge edge){
        Vec q=p.plus(edge.normal().times(-p.dot(edge.normal()))).unit();
        if(q!=null){
            double from=angle(edge.a(),q),to=angle(q,edge.b());
            if(Math.abs(from+to-edge.angle())<1e-7&&from<=edge.angle()+1e-10&&to<=edge.angle()+1e-10)
                return new Projection(R*angle(p,q),edge.startMeters()+R*Math.max(0,Math.min(edge.angle(),from)),edge.segment(),edge.ordinal());
        }
        double a=angle(p,edge.a()),b=angle(p,edge.b());return a<=b?new Projection(R*a,edge.startMeters(),edge.segment(),edge.ordinal()):new Projection(R*b,edge.startMeters()+R*edge.angle(),edge.segment(),edge.ordinal());
    }
    /** Great-circle nearest point on a finite segment, including its interior rather than only vertices. */
    public Projection nearest(double latitude,double longitude){
        if(!coordinate(latitude,longitude))throw new IllegalArgumentException("Invalid match coordinate");Vec p=vector(latitude,longitude);Projection best=null;
        for(var edge:edges){Projection current=project(p,edge);if(best==null||current.deviationMeters()<best.deviationMeters())best=current;}return best;
    }
    /** Retain last reliable progress while explicitly removing stale/unavailable deviation. */
    public Result unavailable(Status status){result=make(status,null);return result;}
    private Result make(Status status,Double deviation){return new Result(status,total,completed,completed==null||total==null?null:Math.max(0,total-completed),completed==null||total==null||total<=0?null:Math.max(0,Math.min(1,completed/total)),deviation);}
    public Result update(Fix fix,long nowWallMillis){
        if(!supported)return unavailable(Status.UNSUPPORTED_GEOMETRY);
        if(fix==null||!coordinate(fix.latitude(),fix.longitude())||!Double.isFinite(fix.accuracyMeters())||fix.accuracyMeters()<0||fix.capturedMillis()<=0||fix.observedElapsedMillis()<0)return unavailable(Status.INVALID_FIX);
        if(fix.accuracyMeters()>MAX_ACCURACY_METERS)return unavailable(Status.POOR_ACCURACY);
        long age=nowWallMillis-fix.capturedMillis();if(age>MAX_FIX_AGE_MILLIS||age< -MAX_FUTURE_MILLIS)return unavailable(Status.STALE_FIX);
        if(previous!=null&&fix.observedElapsedMillis()<=previous.observedElapsedMillis())return unavailable(Status.STALE_FIX);
        if(previous!=null&&fix.capturedMillis()==previous.capturedMillis())return result;
        long gap=previous==null?0:fix.observedElapsedMillis()-previous.observedElapsedMillis();
        double moved=previous==null?0:RouteDistance.meters(previous.latitude(),previous.longitude(),fix.latitude(),fix.longitude());
        if(previous!=null&&gap<=REACQUIRE_GAP_MILLIS&&moved>MAX_MOTION_METERS_PER_SECOND*(gap/1000.0)+previous.accuracyMeters()+fix.accuracyMeters()+15)return unavailable(Status.JUMP_REJECTED);
        if(!reacquiring&&completed!=null&&(gap>REACQUIRE_GAP_MILLIS||lastTrackedElapsed>=0&&fix.observedElapsedMillis()-lastTrackedElapsed>REACQUIRE_GAP_MILLIS)){reacquiring=true;stable=0;lastReacquired=null;}
        Vec point=vector(fix.latitude(),fix.longitude());List<Projection> candidates=new ArrayList<>(edges.size());Projection best=null,local=null;
        double forward=Math.max(25,Math.min(MAX_MOTION_METERS_PER_SECOND*Math.min(5,gap/1000.0)+2*fix.accuracyMeters()+15,2*moved+2*fix.accuracyMeters()+10));
        for(var edge:edges){var p=project(point,edge);candidates.add(p);if(best==null||p.deviationMeters()<best.deviationMeters())best=p;
            if(completed!=null&&p.alongMeters()>=completed-Math.max(25,2*fix.accuracyMeters())&&p.alongMeters()<=completed+forward)
                if(local==null||p.deviationMeters()+.05*Math.abs(p.alongMeters()-completed)<local.deviationMeters()+.05*Math.abs(local.alongMeters()-completed))local=p;
        }
        previous=fix;
        if(best.deviationMeters()>Math.max(35,2*fix.accuracyMeters())){result=make(Status.OFF_ROUTE,best.deviationMeters());return result;}
        double band=Math.max(3,fix.accuracyMeters()*.5);boolean ambiguous=false;
        for(var p:candidates)if(p.deviationMeters()<=best.deviationMeters()+band&&Math.abs(p.alongMeters()-best.alongMeters())>80){ambiguous=true;break;}
        Projection chosen=best;
        if(completed!=null&&!reacquiring){
            if(local==null||local.deviationMeters()>best.deviationMeters()+Math.max(10,fix.accuracyMeters())){result=make(Status.AMBIGUOUS,best.deviationMeters());return result;}
            chosen=local;
        }else if(ambiguous){stable=0;lastReacquired=null;result=make(Status.AMBIGUOUS,best.deviationMeters());return result;}
        if(reacquiring){
            if(best.alongMeters()<completed-25){stable=0;lastReacquired=null;result=make(Status.AMBIGUOUS,best.deviationMeters());return result;}
            if(lastReacquired==null||Math.abs(best.alongMeters()-lastReacquired)>Math.max(50,2*moved+2*fix.accuracyMeters()))stable=1;else stable++;
            lastReacquired=best.alongMeters();if(stable<3){result=make(Status.REACQUIRING,best.deviationMeters());return result;}reacquiring=false;
        }
        completed=Math.min(total,Math.max(completed==null?0:completed,chosen.alongMeters()));lastTrackedElapsed=fix.observedElapsedMillis();result=make(Status.TRACKING,best.deviationMeters());return result;
    }
}
