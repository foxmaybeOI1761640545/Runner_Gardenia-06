package de.dennisguse.opentracks.p0.map;

import de.dennisguse.opentracks.p0.routes.follow.RouteMapGeometry;
import org.mapsforge.core.graphics.*;
import org.mapsforge.core.model.*;
import org.mapsforge.core.util.MercatorProjection;
import org.mapsforge.map.android.graphics.AndroidGraphicFactory;
import org.mapsforge.map.layer.Layer;

/** One retained Mapsforge overlay. Segment boundaries and world wrapping are independent of live GPS overlays. */
final class PlannedRouteLayer extends Layer {
    private final RouteMapGeometry geometry;
    private final Paint line,waypoint,start,end,outline,text,textOutline;
    private final float density;
    PlannedRouteLayer(RouteMapGeometry geometry,float density){
        this.geometry=geometry;this.density=density;
        line=paint(0xffff9800,Style.STROKE,5*density);line.setStrokeCap(Cap.ROUND);line.setStrokeJoin(Join.ROUND);
        waypoint=paint(0xffff9800,Style.FILL,0);start=paint(0xff238636,Style.FILL,0);end=paint(0xffb42318,Style.FILL,0);outline=paint(0xffffffff,Style.STROKE,2*density);
        text=paint(0xff171717,Style.FILL,0);text.setTextSize(12*density);text.setTypeface(FontFamily.DEFAULT,FontStyle.NORMAL);
        textOutline=paint(0xfffafafa,Style.STROKE,3*density);textOutline.setTextSize(12*density);textOutline.setTypeface(FontFamily.DEFAULT,FontStyle.NORMAL);
    }
    private static Paint paint(int color,Style style,float width){Paint p=AndroidGraphicFactory.INSTANCE.createPaint();p.setColor(color);p.setStyle(style);p.setStrokeWidth(width);return p;}
    @Override public synchronized void draw(BoundingBox box,byte zoom,Canvas canvas,Point topLeft,Rotation rotation){
        long size=MercatorProjection.getMapSize(zoom,displayModel.getTileSize());double center=(topLeft.x+canvas.getWidth()/2.0)/size;
        for(var segment:geometry.segments()){
            if(segment.isEmpty())continue;double shift=Math.rint(center-segment.get(0).x());Path path=AndroidGraphicFactory.INSTANCE.createPath();boolean first=true;
            for(var point:segment){float x=(float)((point.x()+shift)*size-topLeft.x),y=(float)(point.y()*size-topLeft.y);if(first){path.moveTo(x,y);first=false;}else path.lineTo(x,y);}
            canvas.drawPath(path,line);if(segment.size()==1)circle(canvas,segment.get(0),center,size,topLeft,5,waypoint);
        }
        for(var point:geometry.namedPoints()){
            int x=x(point,center,size,topLeft),y=(int)Math.round(point.y()*size-topLeft.y);if(x< -200||x>canvas.getWidth()+200||y< -100||y>canvas.getHeight()+100)continue;
            circle(canvas,point,center,size,topLeft,4,waypoint);int tx=x+(int)(10*density),ty=y-(int)(9*density);canvas.drawText(point.name(),tx,ty,textOutline);canvas.drawText(point.name(),tx,ty,text);
        }
        if(geometry.start()!=null)circle(canvas,geometry.start(),center,size,topLeft,8,start);
        if(geometry.end()!=null)circle(canvas,geometry.end(),center,size,topLeft,5,end);
    }
    private int x(RouteMapGeometry.Point p,double center,long size,Point topLeft){double normalized=(p.longitude()+180)/360;return (int)Math.round((normalized+Math.rint(center-normalized))*size-topLeft.x);}
    private void circle(Canvas canvas,RouteMapGeometry.Point point,double center,long size,Point topLeft,float radius,Paint fill){int x=x(point,center,size,topLeft),y=(int)Math.round(point.y()*size-topLeft.y),r=Math.max(1,Math.round(radius*density));canvas.drawCircle(x,y,r,fill);canvas.drawCircle(x,y,r,outline);}
}
