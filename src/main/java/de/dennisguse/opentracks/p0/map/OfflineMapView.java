package de.dennisguse.opentracks.p0.map;

import android.content.Context;
import android.widget.FrameLayout;
import org.mapsforge.core.graphics.Style;
import org.mapsforge.core.model.LatLong;
import org.mapsforge.map.android.graphics.AndroidGraphicFactory;
import org.mapsforge.map.android.view.MapView;
import org.mapsforge.map.layer.Layer;
import org.mapsforge.map.layer.cache.InMemoryTileCache;
import org.mapsforge.map.layer.overlay.FixedPixelCircle;
import org.mapsforge.map.layer.overlay.Polyline;
import org.mapsforge.map.layer.renderer.TileRendererLayer;
import org.mapsforge.map.reader.MapFile;
import org.mapsforge.map.rendertheme.internal.MapsforgeThemes;
import de.dennisguse.opentracks.p0.app.RouteGeometry;
import de.dennisguse.opentracks.data.models.Position;
import java.util.*;

/** Owns exactly one native offline renderer. No downloader or network tile layer. */
public final class OfflineMapView extends FrameLayout {
    private MapView map;
    private boolean following=true,touching;
    private Runnable viewportChanged=()->{};
    public boolean isFollowing(){return following;}
    public void setFollowing(boolean value){following=value;}
    public void setOnViewportChanged(Runnable callback){viewportChanged=callback;}
    public void loadEmpty(){load(null);}
    private DiagnosticRenderer renderer;
    /** Query the same key as TileLayer, without a lossy history of completed jobs. */
    private static final class DiagnosticRenderer extends TileRendererLayer {
        DiagnosticRenderer(InMemoryTileCache cache,MapFile file,org.mapsforge.map.model.MapViewPosition position){
            super(cache,file,position,AndroidGraphicFactory.INSTANCE);
        }
        boolean cached(org.mapsforge.core.model.Tile tile){return getTileCache().containsKey(createJob(tile));}
    }
    private InMemoryTileCache tileCache;
    public record TileState(org.mapsforge.core.model.Tile tile, boolean cached) {}
    public record DiagnosticViewport(LatLong center, byte zoom, List<TileState> tiles,
            int tileSize,int cacheCapacity,int viewWidth,int viewHeight,int frameWidth,int frameHeight,
            double overdraw,int completedTiles) {}
    /** Only captures UI/cache state here; file reads belong to the Activity's worker. */
    public DiagnosticViewport diagnosticViewport() {
        if (map == null || renderer == null) return null;
        var center = map.getModel().mapViewPosition.getCenter();
        byte zoom = map.getModel().mapViewPosition.getZoomLevel();
        var box = map.getBoundingBox();
        int left = org.mapsforge.core.util.MercatorProjection.longitudeToTileX(box.minLongitude, zoom);
        int right = org.mapsforge.core.util.MercatorProjection.longitudeToTileX(box.maxLongitude, zoom);
        int top = org.mapsforge.core.util.MercatorProjection.latitudeToTileY(box.maxLatitude, zoom);
        int bottom = org.mapsforge.core.util.MercatorProjection.latitudeToTileY(box.minLatitude, zoom);
        var rows = new ArrayList<TileState>();
        synchronized (tileCache) {
            for (int y = top; y <= bottom && rows.size() < 128; y++) {
                for (int x = left; x <= right && rows.size() < 128; x++) {
                    var tile = new org.mapsforge.core.model.Tile(x, y, zoom, map.getModel().displayModel.getTileSize());
                    rows.add(new TileState(tile,renderer.cached(tile)));
                }
            }
        }
        var frame=map.getFrameBuffer().getDimension();
        return new DiagnosticViewport(center,zoom,List.copyOf(rows),map.getModel().displayModel.getTileSize(),
                tileCache.getCapacity(),map.getWidth(),map.getHeight(),frame==null?0:frame.width,frame==null?0:frame.height,
                map.getModel().frameBufferModel.getOverdrawFactor(),renderedTiles.get());
    }
    private final List<Layer> overlays=new ArrayList<>();
    private de.dennisguse.opentracks.p0.routes.follow.RouteMapGeometry planned;
    private PlannedRouteLayer plannedLayer;
    private List<RouteGeometry.Point> route=List.of();
    private Position position;
    private int segmentCount;
    private boolean history;
    private final java.util.concurrent.atomic.AtomicInteger renderedTiles=new java.util.concurrent.atomic.AtomicInteger();
    public OfflineMapView(Context context){super(context);setContentDescription(context.getString(de.dennisguse.opentracks.R.string.p06_offline_map));}
    public void load(MapFile file){
        clear();AndroidGraphicFactory.createInstance(getContext().getApplicationContext());MapRenderBudget.configure();
        map=new MapView(getContext());map.getModel().frameBufferModel.setOverdrawFactor(MapRenderBudget.OVERDRAW);map.setClickable(true);map.getMapScaleBar().setVisible(true);map.setBuiltInZoomControls(true);map.setZoomLevelMin((byte)2);map.setZoomLevelMax((byte)20);
        map.getMapZoomControls().setAutoHide(false);
        map.getMapZoomControls().getButtonZoomIn().setId(de.dennisguse.opentracks.R.id.p06_zoom_in);
        map.getMapZoomControls().getButtonZoomIn().setContentDescription(getContext().getString(de.dennisguse.opentracks.R.string.p06_zoom_in));
        map.getMapZoomControls().getButtonZoomOut().setId(de.dennisguse.opentracks.R.id.p06_zoom_out);
        map.getMapZoomControls().getButtonZoomOut().setContentDescription(getContext().getString(de.dennisguse.opentracks.R.string.p06_zoom_out));
        map.setBackgroundColor(0xffeeeeee);
        map.setOnTouchListener(new android.view.View.OnTouchListener(){
            private float x,y;
            @Override public boolean onTouch(android.view.View view,android.view.MotionEvent event){
                if(event.getActionMasked()==android.view.MotionEvent.ACTION_DOWN){touching=true;x=event.getX();y=event.getY();getParent().requestDisallowInterceptTouchEvent(true);}
                if(event.getActionMasked()==android.view.MotionEvent.ACTION_POINTER_DOWN)following=false;
                if(event.getActionMasked()==android.view.MotionEvent.ACTION_MOVE&&Math.hypot(event.getX()-x,event.getY()-y)>android.view.ViewConfiguration.get(getContext()).getScaledTouchSlop())following=false;
                if(event.getActionMasked()==android.view.MotionEvent.ACTION_UP||event.getActionMasked()==android.view.MotionEvent.ACTION_CANCEL){touching=false;getParent().requestDisallowInterceptTouchEvent(false);viewportChanged.run();}
                return false;
            }
        });
        map.getModel().mapViewPosition.addObserver(()->viewportChanged.run());
        addView(map,new LayoutParams(LayoutParams.MATCH_PARENT,LayoutParams.MATCH_PARENT));
        int tileSize=map.getModel().displayModel.getTileSize();
        int capacity=MapRenderBudget.capacity(tileSize);
        renderedTiles.set(0);
        var cache=new InMemoryTileCache(capacity){
            @Override public synchronized void put(org.mapsforge.map.layer.queue.Job job,org.mapsforge.core.graphics.TileBitmap bitmap){super.put(job,bitmap);renderedTiles.incrementAndGet();}
        };
        tileCache=cache;
        if(file==null){map.setCenter(new LatLong(0,0));map.setZoomLevel((byte)15);drawPlanned();drawOverlays();return;}
        renderer=new DiagnosticRenderer(cache,file,map.getModel().mapViewPosition);
        renderer.setXmlRenderTheme(MapsforgeThemes.DEFAULT);map.getLayerManager().getLayers().add(renderer);
        map.setCenter(file.startPosition());map.setZoomLevel(file.startZoomLevel());
        drawPlanned();drawOverlays();
    }
    public void bindHistory(List<RouteGeometry.Point> points) { history=true;bind(points,null); }
    public void bind(List<RouteGeometry.Point> points,Position current){route=List.copyOf(points);position=current;drawOverlays();}
    public void bindPlanned(de.dennisguse.opentracks.p0.routes.follow.RouteMapGeometry geometry){if(planned==geometry)return;planned=geometry;drawPlanned();}
    private void drawPlanned(){
        if(map==null)return;var layers=map.getLayerManager().getLayers();synchronized(layers){
            if(plannedLayer!=null)layers.remove(plannedLayer,false);plannedLayer=null;
            if(planned!=null){plannedLayer=new PlannedRouteLayer(planned,getResources().getDisplayMetrics().density);layers.add(renderer==null?0:1,plannedLayer,false);}
        }map.getLayerManager().redrawLayers();
    }
    public int plannedSegmentCount(){return planned==null?0:planned.drawableSegments();}
    public int plannedPointCount(){return planned==null?0:planned.pointCount();}
    public void fitPlanned(){
        if(map==null||planned==null||planned.pointCount()==0)return;java.util.ArrayList<RouteGeometry.Point> points=new java.util.ArrayList<>();
        for(var segment:planned.segments()){boolean first=true;for(var point:segment){points.add(new RouteGeometry.Point(point.latitude(),point.longitude(),first));first=false;}}
        var v=MapViewport.fit(points,getWidth(),getHeight(),map.getModel().displayModel.getTileSize());map.setCenter(new LatLong(v.latitude(),v.longitude()));map.setZoomLevel(v.zoom());
    }
    private void drawOverlays(){
        if(map==null)return;var layers=map.getLayerManager().getLayers();
        // LayerManager draws under this same monitor. Publish one complete overlay
        // frame, never an intermediate accuracy-only or marker-free snapshot.
        synchronized(layers){
        for(Layer layer:overlays)layers.remove(layer,false);overlays.clear();segmentCount=0;
        for(var segment:MapRouteSegments.split(route)){
            var paint=AndroidGraphicFactory.INSTANCE.createPaint();paint.setColor(0xff007f86);paint.setStrokeWidth(6*getResources().getDisplayMetrics().density);paint.setStyle(Style.STROKE);
            Polyline line=new Polyline(paint,AndroidGraphicFactory.INSTANCE);
            line.setPoints(segment.stream().map(p->new LatLong(p.latitude(),p.longitude())).toList());
            overlays.add(line);layers.add(line,false);segmentCount++;
            if(segment.size()==1){
                var fill=AndroidGraphicFactory.INSTANCE.createPaint();fill.setColor(0xff007f86);fill.setStyle(Style.FILL);
                var only=segment.get(0);var dot=new FixedPixelCircle(new LatLong(only.latitude(),only.longitude()),5*getResources().getDisplayMetrics().density,fill,null);
                dot.setScaleRadius(false);overlays.add(dot);layers.add(dot,false);
            }
        }
        if(history && !route.isEmpty()){
            var valid=route.stream().filter(RouteGeometry.Point::valid).toList();
            if(!valid.isEmpty()){
                historyMarker(layers,valid.get(0),0xff16834b,9);
                if(valid.size()>1)historyMarker(layers,valid.get(valid.size()-1),0xffd35432,6);
            }
        }
        if(position!=null&&position.hasValidLocation()&&Double.isFinite(position.latitude())&&Double.isFinite(position.longitude())){
            if(position.hasHorizontalAccuracy()&&Double.isFinite(position.horizontalAccuracy().toM())&&position.horizontalAccuracy().toM()>0){
                var accuracy=AndroidGraphicFactory.INSTANCE.createPaint();accuracy.setColor(0x339b3dc8);accuracy.setStyle(Style.FILL);
                var circle=new org.mapsforge.map.layer.overlay.Circle(new LatLong(position.latitude(),position.longitude()),(float)Math.min(position.horizontalAccuracy().toM(),100000),accuracy,null);
                overlays.add(circle);layers.add(circle,false);
            }
            var fill=AndroidGraphicFactory.INSTANCE.createPaint();fill.setColor(0xff9b3dc8);fill.setStyle(Style.FILL);
            var stroke=AndroidGraphicFactory.INSTANCE.createPaint();stroke.setColor(0xffffffff);stroke.setStrokeWidth(3);stroke.setStyle(Style.STROKE);
            FixedPixelCircle marker=new FixedPixelCircle(new LatLong(position.latitude(),position.longitude()),8*getResources().getDisplayMetrics().density,fill,stroke);marker.setScaleRadius(false);overlays.add(marker);layers.add(marker,false);
        }
        }
        map.getLayerManager().redrawLayers();
    }
    private void historyMarker(org.mapsforge.map.layer.Layers layers,RouteGeometry.Point point,int color,int radius){
        var fill=AndroidGraphicFactory.INSTANCE.createPaint();fill.setColor(color);fill.setStyle(Style.FILL);
        var stroke=AndroidGraphicFactory.INSTANCE.createPaint();stroke.setColor(0xffffffff);stroke.setStrokeWidth(2*getResources().getDisplayMetrics().density);stroke.setStyle(Style.STROKE);
        var dot=new FixedPixelCircle(new LatLong(point.latitude(),point.longitude()),radius*getResources().getDisplayMetrics().density,fill,stroke);
        dot.setScaleRadius(false);overlays.add(dot);layers.add(dot,false);
    }
    public void fitRoute(){if(map==null||route.isEmpty())return;var v=MapViewport.fit(route,getWidth(),getHeight(),map.getModel().displayModel.getTileSize());map.setCenter(new LatLong(v.latitude(),v.longitude()));map.setZoomLevel(v.zoom());}
    public boolean centerPosition(){if(touching||map==null||position==null||!position.hasValidLocation())return false;map.setCenter(new LatLong(position.latitude(),position.longitude()));return true;}
    public int segmentCount(){return segmentCount;}
    public int renderedTileCount(){return renderedTiles.get();}
    public MapView mapView(){return map;}
    public void clear(){touching=false;if(map!=null){map.destroyAll();if(renderer==null&&tileCache!=null)tileCache.destroy();removeView(map);map=null;}overlays.clear();plannedLayer=null;renderer=null;tileCache=null;segmentCount=0;}
}
