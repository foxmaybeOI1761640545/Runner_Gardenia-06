package de.dennisguse.opentracks.p0.routes.follow;

import de.dennisguse.opentracks.p0.routes.Route;
import java.util.*;

/** Immutable preprojected route overlay. Coordinates remain GPX values; projection never changes recorded GPS. */
public final class RouteMapGeometry {
    public static final double MAX_MERCATOR_LATITUDE=85.05112878;
    public record Point(double latitude,double longitude,double x,double y,String name) {}
    private final List<List<Point>> segments;
    private final List<Point> named;
    private final Point start,end;
    private final boolean limited;
    public RouteMapGeometry(Route route){
        List<List<Point>> groups=new ArrayList<>();List<Point> labels=new ArrayList<>();Point first=null,last=null;boolean clipped=false;
        for(var segment:route.segments()){
            List<Point> line=new ArrayList<>();Double previous=null;
            for(var p:segment.points()){
                double x=(p.longitude()+180)/360;if(previous!=null)x+=Math.rint(previous-x);previous=x;
                double latitude=Math.max(-MAX_MERCATOR_LATITUDE,Math.min(MAX_MERCATOR_LATITUDE,p.latitude()));clipped|=latitude!=p.latitude();double radians=Math.toRadians(latitude);
                double y=(1-Math.log(Math.tan(radians)+1/Math.cos(radians))/Math.PI)/2;
                String name=p.metadata().getOrDefault("name","");if(name.length()>40){int limit=40;if(Character.isHighSurrogate(name.charAt(limit-1)))limit--;name=name.substring(0,limit)+"…";}
                Point point=new Point(p.latitude(),p.longitude(),x,y,name);line.add(point);if(first==null)first=point;last=point;if(!name.isBlank()&&labels.size()<32)labels.add(point);
            }
            groups.add(List.copyOf(line));
        }
        segments=List.copyOf(groups);named=List.copyOf(labels);start=first;end=last;limited=clipped;
    }
    public List<List<Point>> segments(){return segments;}
    public List<Point> namedPoints(){return named;}
    public Point start(){return start;}
    public Point end(){return end;}
    public boolean mercatorLimited(){return limited;}
    public int pointCount(){return segments.stream().mapToInt(List::size).sum();}
    public int drawableSegments(){return (int)segments.stream().filter(s->!s.isEmpty()).count();}
}
