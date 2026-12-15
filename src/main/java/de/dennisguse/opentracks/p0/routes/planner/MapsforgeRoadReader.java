package de.dennisguse.opentracks.p0.routes.planner;

import java.util.*;
import org.mapsforge.core.model.*;
import org.mapsforge.core.util.MercatorProjection;
import org.mapsforge.map.reader.MapFile;
import de.dennisguse.opentracks.p0.routes.planner.RoadGraph.*;

/** Worker-only adapter. Own MapFile per request; never modifies Mapsforge global read parameters. */
public final class MapsforgeRoadReader {
    public record Place(String name,Geo position) {}
    public record PoiSearch(List<Place> places,boolean complete,int blocks,long totalBlocks) { public PoiSearch {places=List.copyOf(places);} }
    /** Immutable per-installed-file name index; at most120000 names /2000000 UTF16 chars. */
    public record PoiIndex(List<Place> places,int blocks,long totalBlocks) {
        public PoiIndex {places=List.copyOf(places);}
        public PoiSearch find(String query,Budget budget)throws Failure{
            String text=PlaceNames.normalize(query);if(text.isEmpty()||text.length()>128)throw new IllegalArgumentException("Enter up to 128 search characters");
            var matches=new LinkedHashMap<String,Place>();int checked=0;
            for(var p:places){if((checked++&255)==0)budget.check();if(PlaceNames.normalize(p.name()).contains(text)){
                String key=p.name()+":"+Math.round(p.position().latitude()*1e6)+":"+Math.round(p.position().longitude()*1e6);matches.putIfAbsent(key,p);
                if(matches.size()>=100)return new PoiSearch(List.copyOf(matches.values()),false,blocks,totalBlocks);
            }}return new PoiSearch(List.copyOf(matches.values()),true,blocks,totalBlocks);
        }
    }
    public record Extracted(RoadGraph graph,List<Place> places,int tiles,int roadWays,int walkableWays,boolean footTagsAvailable) {
        public Extracted { places=List.copyOf(places); }
    }
    private static Map<String,String> tags(List<Tag> tags){var result=new HashMap<String,String>();for(var t:tags)result.put(t.key,t.value);return result;}
    private static String name(List<Tag> tags){for(var tag:tags)if("name".equals(tag.key))return tag.value;return "";}
    public static void inside(MapFile file,List<Geo> points)throws Failure{
        var b=file.boundingBox();
        for(int i=0;i<points.size();i++){var p=points.get(i);if(!b.contains(p.latitude(),p.longitude()))throw new Failure(Reason.OUTSIDE_MAP,i,"Point "+(i+1)+" is outside the installed map");}
    }
    public Extracted read(MapFile file,List<Geo> stops,Budget budget)throws Failure{
        return read(file,stops,budget,1500);
    }
    public Extracted read(MapFile file,List<Geo> stops,Budget budget,int radius)throws Failure{
        if(!Set.of(1500,3000,5000).contains(radius))throw new IllegalArgumentException("Unsupported query radius");
        inside(file,stops);var box=region(file,stops,radius);var builder=new RoadGraph.Builder(budget);var places=new LinkedHashMap<String,Place>();int tiles=0,ways=0,walkable=0;
        // Bound the geographic work on a zoom16 grid, but request the map's highest detail
        // so a writer's min-zoom rule cannot silently hide steps or minor footpaths.
        byte zoom=16;int left=MercatorProjection.longitudeToTileX(box.minLongitude,zoom),right=MercatorProjection.longitudeToTileX(box.maxLongitude,zoom);
        int top=MercatorProjection.latitudeToTileY(box.maxLatitude,zoom),bottom=MercatorProjection.latitudeToTileY(box.minLatitude,zoom);
        if((long)(right-left+1)*(bottom-top+1)>budget.limits.tiles())throw new Failure(Reason.RESOURCE_LIMIT,-1,"Selected area exceeds "+budget.limits.tiles()+" detailed tiles; select closer points");
        try{
            for(int y=top;y<=bottom;y++)for(int x=left;x<=right;x++){
                budget.check();byte detail=(byte)Math.max(zoom,file.getMapFileInfo().zoomLevelMax);int scale=1<<(detail-zoom);
                var data=file.readMapData(new Tile(x*scale,y*scale,detail,256),new Tile((x+1)*scale-1,(y+1)*scale-1,detail,256));tiles++;
                if(data==null)throw new Failure(Reason.CORRUPT_MAP,-1,"Offline map tile cannot be read");
                if(data.ways.size()>100000||data.pois.size()>100000)throw new Failure(Reason.RESOURCE_LIMIT,-1,"Map tile exceeds resource limit");
                for(var way:data.ways){
                    budget.check();var t=tags(way.tags);if(!t.containsKey("highway"))continue;ways++;if(RoadGraph.walkable(t))walkable++;
                    for(var line:way.latLongs){
                        if(line.length>budget.limits.nodes())throw new Failure(Reason.RESOURCE_LIMIT,-1,"Road geometry exceeds resource limit");
                        var points=new ArrayList<Geo>();for(var p:line)points.add(new Geo(p.latitude,p.longitude));builder.add(new Road(points,t,way.layer));
                    }
                }
                for(var poi:data.pois){String name=name(poi.tags).strip();if(!name.isEmpty()&&places.size()<20000){var p=new Geo(poi.position.latitude,poi.position.longitude);places.putIfAbsent(name+":"+p,new Place(name,p));}}
            }
            if(ways==0)throw new Failure(Reason.NO_ROAD_DATA,-1,"No highway geometry returned; coverage polygon remains unverified");
            if(walkable==0)throw new Failure(Reason.NO_WALKABLE_ROAD,-1,"Highways returned but none allow walking");
            boolean foot=Arrays.stream(file.getMapFileInfo().wayTags).anyMatch(t->t.key.equals("foot"));
            return new Extracted(builder.build(),new ArrayList<>(places.values()),tiles,ways,walkable,foot);
        }catch(Failure failure){throw failure;}
        catch(RuntimeException invalid){throw new Failure(Reason.CORRUPT_MAP,-1,"Offline map is damaged or unsupported: "+invalid.getClass().getSimpleName());}
    }
    /** POI search deliberately independent of road availability. Search the displayed map region, never a geocoder. */
    public List<Place> search(MapFile file,BoundingBox viewport,String query,Budget budget)throws Failure{
        String text=PlaceNames.normalize(query);if(text.isEmpty())return List.of();if(text.length()>128)throw new IllegalArgumentException("Search text too long");
        byte zoom=16;var map=file.boundingBox();
        double minLon=Math.max(map.minLongitude,viewport.minLongitude),maxLon=Math.min(map.maxLongitude,viewport.maxLongitude);
        double minLat=Math.max(map.minLatitude,viewport.minLatitude),maxLat=Math.min(map.maxLatitude,viewport.maxLatitude);
        if(minLon>maxLon||minLat>maxLat)throw new Failure(Reason.OUTSIDE_MAP,-1,"Displayed area is outside the installed map");
        int left=MercatorProjection.longitudeToTileX(minLon,zoom),right=MercatorProjection.longitudeToTileX(maxLon,zoom),top=MercatorProjection.latitudeToTileY(maxLat,zoom),bottom=MercatorProjection.latitudeToTileY(minLat,zoom);
        if((long)(right-left+1)*(bottom-top+1)>budget.limits.tiles())throw new Failure(Reason.RESOURCE_LIMIT,-1,"Zoom in to search offline POIs in the displayed area");
        var result=new LinkedHashMap<String,Place>();
        try{
            for(int y=top;y<=bottom;y++)for(int x=left;x<=right;x++){
                budget.check();byte detail=(byte)Math.max(zoom,file.getMapFileInfo().zoomLevelMax);int scale=1<<(detail-zoom);var data=file.readNamedItems(new Tile(x*scale,y*scale,detail,256),new Tile((x+1)*scale-1,(y+1)*scale-1,detail,256));if(data==null)throw new Failure(Reason.CORRUPT_MAP,-1,"Offline POI tile cannot be read");
                for(var place:namedPlaces(data))if(PlaceNames.normalize(place.name()).contains(text)&&viewport.contains(place.position().latitude(),place.position().longitude()))result.putIfAbsent(place.name()+":"+place.position(),place);
            }
        }catch(Failure failure){throw failure;}catch(RuntimeException invalid){throw new Failure(Reason.CORRUPT_MAP,-1,"Offline POI data cannot be read");}
        return result.values().stream().sorted(Comparator.comparing((Place p)->PlaceNames.normalize(p.name())).thenComparingDouble(p->p.position().latitude()).thenComparingDouble(p->p.position().longitude())).limit(100).toList();
    }
    /** Worker-owned MapFile only: retain maximum detail without enumerating every high-zoom child tile. */
    public static org.mapsforge.map.datastore.MapReadResult readNameBlocks(MapFile file,long left,long top,long right,long bottom){
        var info=file.getMapFileInfo();byte detail=info.zoomLevelMax;var sub=file.getMapFileHeader().getSubFileParameter(detail);
        if(sub==null||sub.baseZoomLevel<info.zoomLevelMin)throw new IllegalArgumentException("Unsupported name-index base zoom");
        var previous=file.getMapCallback();file.setMapCallback(ignored->detail);
        try{return file.readNamedItems(new Tile(Math.toIntExact(left),Math.toIntExact(top),sub.baseZoomLevel,256),new Tile(Math.toIntExact(right),Math.toIntExact(bottom),sub.baseZoomLevel,256));}
        finally{file.setMapCallback(previous);}
    }
    public static List<Place> namedPlaces(org.mapsforge.map.datastore.MapReadResult data){
        var result=new ArrayList<Place>();for(var poi:data.pois)addNames(result,poi.tags,new Geo(poi.position.latitude,poi.position.longitude));
        for(var way:data.ways){LatLong position=way.labelPosition;if(position==null&&way.latLongs.length>0&&way.latLongs[0].length>0)position=way.latLongs[0][way.latLongs[0].length/2];if(position!=null)addNames(result,way.tags,new Geo(position.latitude,position.longitude));}
        return result;
    }
    private static final Set<String> NAME_TAGS=Set.of("name","name:zh","name:zh-Hans","name:en","alt_name","official_name","short_name","int_name","loc_name","ref");
    private static void addNames(List<Place> result,List<Tag> tags,Geo point){for(var tag:tags)if(NAME_TAGS.contains(tag.key))for(var value:tag.value.split(";"))if(!value.isBlank()&&value.length()<=256)result.add(new Place(value.strip(),point));}
    /** Build once on the POI worker, streaming small batches at maximum map detail. */
    public PoiIndex indexAll(MapFile file,Budget budget)throws Failure{return indexAll(file,budget,(blocks,total)->{});}
    public PoiIndex indexAll(MapFile file,Budget budget,java.util.function.BiConsumer<Integer,Long> progress)throws Failure{
        var info=file.getMapFileInfo();byte zoom=info.zoomLevelMax;var sub=file.getMapFileHeader().getSubFileParameter(zoom);
        if(sub==null||zoom<sub.baseZoomLevel||zoom-sub.baseZoomLevel>16)throw new Failure(Reason.CORRUPT_MAP,-1,"Unsupported detailed POI subfile");
        long total=sub.numberOfBlocks;if(total>budget.limits.tiles())throw new Failure(Reason.RESOURCE_LIMIT,-1,"Installed map has too many POI blocks; choose displayed-area search");
        int scale=1<<(zoom-sub.baseZoomLevel),blocks=0,nextProgress=0;long characters=0;var names=new ArrayList<Place>();
        try{
            for(long y=sub.boundaryTileTop;y<=sub.boundaryTileBottom;y+=8)for(long x=sub.boundaryTileLeft;x<=sub.boundaryTileRight;x+=8){
                budget.check();long endX=Math.min(x+7,sub.boundaryTileRight),endY=Math.min(y+7,sub.boundaryTileBottom);
                int left=Math.toIntExact(x*scale),top=Math.toIntExact(y*scale),right=Math.toIntExact((endX+1)*scale-1),bottom=Math.toIntExact((endY+1)*scale-1);
                var data=file.readPoiData(new Tile(left,top,zoom,256),new Tile(right,bottom,zoom,256));blocks+=Math.toIntExact((endX-x+1)*(endY-y+1));
                if(blocks>=nextProgress){progress.accept(blocks,total);nextProgress=blocks+1024;}
                if(data==null)throw new Failure(Reason.CORRUPT_MAP,-1,"Detailed offline POI block cannot be read");
                if(data.pois.size()>100000)throw new Failure(Reason.RESOURCE_LIMIT,-1,"POI batch exceeds memory budget");
                for(var poi:data.pois){String name=name(poi.tags);if(!name.isBlank()){
                    characters+=name.length();if(names.size()>=120000||characters>2000000)throw new Failure(Reason.RESOURCE_LIMIT,-1,"Offline name index exceeds memory budget; choose displayed-area search");
                    names.add(new Place(name,new Geo(poi.position.latitude,poi.position.longitude)));
                }}
            }
        }catch(Failure failure){throw failure;}catch(RuntimeException invalid){throw new Failure(Reason.CORRUPT_MAP,-1,"Installed-map POI data cannot be read");}
        budget.check();return new PoiIndex(names,blocks,total);
    }
    private static BoundingBox region(MapFile file,List<Geo> stops,double padding){
        double minLat=90,maxLat=-90,minLon=180,maxLon=-180;
        for(var p:stops){minLat=Math.min(minLat,p.latitude());maxLat=Math.max(maxLat,p.latitude());minLon=Math.min(minLon,p.longitude());maxLon=Math.max(maxLon,p.longitude());}
        double lat=padding/111195,lon=lat/Math.max(.01,Math.cos(Math.toRadians((minLat+maxLat)/2)));var b=file.boundingBox();
        return new BoundingBox(Math.max(b.minLatitude,minLat-lat),Math.max(b.minLongitude,minLon-lon),Math.min(b.maxLatitude,maxLat+lat),Math.min(b.maxLongitude,maxLon+lon));
    }
}
