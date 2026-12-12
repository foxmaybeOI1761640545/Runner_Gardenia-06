package de.dennisguse.opentracks.p0.routes.follow;

/** Geographic map-file bounds, including edges that cross the map while both vertices are outside. */
public final class RouteCoverage {
    public enum Coverage { INSIDE, PARTIAL, OUTSIDE }
    public record Bounds(double minLatitude,double minLongitude,double maxLatitude,double maxLongitude){
        public Bounds{if(!Double.isFinite(minLatitude)||!Double.isFinite(minLongitude)||!Double.isFinite(maxLatitude)||!Double.isFinite(maxLongitude)||minLatitude>maxLatitude||minLongitude>maxLongitude||minLatitude< -90||maxLatitude>90||minLongitude< -180||maxLongitude>180)throw new IllegalArgumentException("Invalid offline map bounds");}
    }
    private RouteCoverage(){}
    public static Coverage inspect(RouteMapGeometry geometry,Bounds box){
        int inside=0,total=0;boolean intersection=false;double left=(box.minLongitude()+180)/360,right=(box.maxLongitude()+180)/360,top=y(box.maxLatitude()),bottom=y(box.minLatitude());
        for(var segment:geometry.segments()){
            RouteMapGeometry.Point previous=null;
            for(var point:segment){
                total++;if(point.latitude()>=box.minLatitude()&&point.latitude()<=box.maxLatitude()&&point.longitude()>=box.minLongitude()&&point.longitude()<=box.maxLongitude())inside++;
                if(previous!=null){double shift=Math.rint((point.x()+previous.x())/2-(left+right)/2);for(int k=-1;k<=1&&!intersection;k++)intersection=intersects(previous.x(),previous.y(),point.x(),point.y(),left+shift+k,top,right+shift+k,bottom);}
                previous=point;
            }
        }
        return total>0&&inside==total?Coverage.INSIDE:inside>0||intersection?Coverage.PARTIAL:Coverage.OUTSIDE;
    }
    private static double y(double latitude){double rad=Math.toRadians(Math.max(-RouteMapGeometry.MAX_MERCATOR_LATITUDE,Math.min(RouteMapGeometry.MAX_MERCATOR_LATITUDE,latitude)));return (1-Math.log(Math.tan(rad)+1/Math.cos(rad))/Math.PI)/2;}
    private static boolean intersects(double x0,double y0,double x1,double y1,double left,double top,double right,double bottom){
        double dx=x1-x0,dy=y1-y0;double[] p={-dx,dx,-dy,dy},q={x0-left,right-x0,y0-top,bottom-y0};double low=0,high=1;
        for(int i=0;i<4;i++){if(Math.abs(p[i])<1e-15){if(q[i]<0)return false;}else{double t=q[i]/p[i];if(p[i]<0)low=Math.max(low,t);else high=Math.min(high,t);if(low>high)return false;}}return true;
    }
}
