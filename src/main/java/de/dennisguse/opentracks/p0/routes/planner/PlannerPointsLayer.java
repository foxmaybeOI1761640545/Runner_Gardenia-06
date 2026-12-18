package de.dennisguse.opentracks.p0.routes.planner;

import org.mapsforge.core.graphics.*;
import org.mapsforge.core.model.*;
import org.mapsforge.core.util.MercatorProjection;
import org.mapsforge.map.android.graphics.AndroidGraphicFactory;
import org.mapsforge.map.layer.Layer;
import de.dennisguse.opentracks.p0.routes.planner.RoadGraph.*;

/** Native Mapsforge hit testing preserves its tap/long-press/pan/pinch gesture recognizer. */
final class PlannerPointsLayer extends Layer {
    interface Selection { void at(Geo point,boolean longPress); }
    private final Selection selection;
    private PlannerLocation.Fix location;
    synchronized void location(PlannerLocation.Fix fix){location=fix;requestRedraw();}
    private PlannerDraft draft=PlannerDraft.empty();private Plan plan;
    private final float density;private final Paint line,halo,border,start,end,via,text;
    PlannerPointsLayer(float density,int color,Selection selection){
        this.density=density;this.selection=selection;line=paint(color,Style.STROKE,5*density);halo=paint(0xff242424,Style.STROKE,9*density);border=paint(0xff242424,Style.FILL,0);
        start=paint(0xff176b37,Style.FILL,0);end=paint(0xffad231b,Style.FILL,0);via=paint(0xff194f90,Style.FILL,0);text=paint(0xffffffff,Style.FILL,0);text.setTextSize(11*density);text.setTypeface(FontFamily.DEFAULT,FontStyle.BOLD);
    }
    private static Paint paint(int color,Style style,float width){var p=AndroidGraphicFactory.INSTANCE.createPaint();p.setColor(color);p.setStyle(style);p.setStrokeWidth(width);return p;}
    synchronized void bind(PlannerDraft draft,Plan plan){this.draft=draft;this.plan=plan;requestRedraw();}
    @Override public boolean onTap(LatLong point,Point layer,Point tap){selection.at(new Geo(point.latitude,point.longitude),false);return true;}
    @Override public boolean onLongPress(LatLong point,Point layer,Point tap){selection.at(new Geo(point.latitude,point.longitude),true);return true;}
    @Override public synchronized void draw(BoundingBox box,byte zoom,Canvas canvas,Point origin,Rotation rotation){
        long size=MercatorProjection.getMapSize(zoom,displayModel.getTileSize());
        if(plan!=null){
            var path=AndroidGraphicFactory.INSTANCE.createPath();boolean first=true;
            for(var leg:plan.legs())for(var p:leg.points()){float x=(float)(MercatorProjection.longitudeToPixelX(p.longitude(),size)-origin.x),y=(float)(MercatorProjection.latitudeToPixelY(p.latitude(),size)-origin.y);if(first){path.moveTo(x,y);first=false;}else path.lineTo(x,y);}
            canvas.drawPath(path,halo);canvas.drawPath(path,line);
        }
        if(location!=null){
            var p=location.point();int x=(int)Math.round(MercatorProjection.longitudeToPixelX(p.longitude(),size)-origin.x),y=(int)Math.round(MercatorProjection.latitudeToPixelY(p.latitude(),size)-origin.y);
            double metersPerPixel=40075016.686*Math.cos(Math.toRadians(p.latitude()))/size;
            var accuracy=paint(0x303b82f6,Style.FILL,0);var gps=paint(0xff1676dd,Style.FILL,0);
            canvas.drawCircle(x,y,(int)Math.min(100000,Math.max(1,location.accuracy()/metersPerPixel)),accuracy);canvas.drawCircle(x,y,Math.round(6*density),gps);
        }
        if(plan!=null)for(var snap:plan.snaps()){
            int x=(int)Math.round(MercatorProjection.longitudeToPixelX(snap.road().longitude(),size)-origin.x),y=(int)Math.round(MercatorProjection.latitudeToPixelY(snap.road().latitude(),size)-origin.y);
            canvas.drawCircle(x,y,Math.round(5*density),start);
        }
        if(draft.start()!=null)marker(canvas,draft.start().point(),"S",start,size,origin);
        for(int i=0;i<draft.vias().size();i++)marker(canvas,draft.vias().get(i).point(),"W"+(i+1),via,size,origin);
        if(draft.end()!=null)marker(canvas,draft.end().point(),"E",end,size,origin);
    }
    private void marker(Canvas c,Geo p,String label,Paint fill,long size,Point origin){
        int x=(int)Math.round(MercatorProjection.longitudeToPixelX(p.longitude(),size)-origin.x),y=(int)Math.round(MercatorProjection.latitudeToPixelY(p.latitude(),size)-origin.y),r=Math.round(15*density);
        if(label.equals("S")&&location!=null&&p.distance(location.point())<.5){x+=2*r;y-=2*r;}
        if(x< -r||y< -r||x>c.getWidth()+r||y>c.getHeight()+r)return;
        c.drawCircle(x,y,r+Math.round(2*density),border);c.drawCircle(x,y,r,fill);c.drawText(label,x-text.getTextWidth(label)/2,y+Math.round(4*density),text);
    }
}
