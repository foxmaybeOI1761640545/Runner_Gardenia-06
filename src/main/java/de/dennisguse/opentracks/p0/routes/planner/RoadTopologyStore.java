package de.dennisguse.opentracks.p0.routes.planner;
import android.database.sqlite.*;
import org.json.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import static de.dennisguse.opentracks.p0.routes.planner.RoadGraph.*;
/** Schema1 OSM identities. Optional; absent sidecars retain conservative Mapsforge fallback. */
public final class RoadTopologyStore {
    private static void validate(SQLiteDatabase db,String mapSha)throws IOException{
        try(var c=db.rawQuery("PRAGMA integrity_check",null)){if(!c.moveToFirst()||!"ok".equals(c.getString(0)))throw new IOException("Topology integrity failure");}
        try(var c=db.rawQuery("SELECT schema_version,map_sha256,source_pbf_sha256 FROM metadata",null)){if(!c.moveToFirst()||c.getInt(0)!=1||!mapSha.equals(c.getString(1))||!c.getString(2).matches("[0-9a-f]{64}")||c.moveToNext())throw new IOException("Topology/map identity differs");}
        try(var c=db.rawQuery("PRAGMA foreign_key_check",null)){if(c.moveToFirst())throw new IOException("Topology references missing node");}
    }
    public static File path(File files,String mapSha){return new File(files,"road-topology/"+mapSha+".sqlite");}
    public static void importFile(File files,InputStream source,String mapSha)throws Exception{
        File target=path(files,mapSha);if(!target.getParentFile().isDirectory()&&!target.getParentFile().mkdirs())throw new IOException("Topology directory unavailable");
        File temporary=File.createTempFile("topology-",".pending",target.getParentFile());try{
            try(var out=new FileOutputStream(temporary)){byte[] bytes=new byte[65536];int n;long count=0;while((n=source.read(bytes))>=0){if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();count+=n;if(count>512L*1024*1024)throw new IOException("Topology exceeds size limit");out.write(bytes,0,n);}out.getFD().sync();}
            try(var db=SQLiteDatabase.openDatabase(temporary.getPath(),null,SQLiteDatabase.OPEN_READONLY)){validate(db,mapSha);}
            String sha=PersistentPlaceIndex.sha256(temporary);
            Files.move(temporary.toPath(),target.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            Files.write(new File(target.getPath()+".sha256").toPath(),sha.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }finally{temporary.delete();}
    }
    public static MapsforgeRoadReader.Extracted read(File file,String mapSha,List<Geo> stops,Budget budget)throws Exception{
        String hash=new String(Files.readAllBytes(new File(file.getPath()+".sha256").toPath()),java.nio.charset.StandardCharsets.UTF_8).strip();if(!hash.equals(PersistentPlaceIndex.sha256(file)))throw new Failure(Reason.MAP_FILE_INVALID,-1,"Topology checksum differs; reimport");
        double minLat=90,maxLat=-90,minLon=180,maxLon=-180;for(var stop:stops){minLat=Math.min(minLat,stop.latitude());maxLat=Math.max(maxLat,stop.latitude());minLon=Math.min(minLon,stop.longitude());maxLon=Math.max(maxLon,stop.longitude());}double dLat=1500/111195.0,dLon=dLat/Math.max(.01,Math.cos(Math.toRadians((minLat+maxLat)/2)));
        var builder=new RoadGraph.Builder(budget);int ways=0,walkable=0;
        try(var db=SQLiteDatabase.openDatabase(file.getPath(),null,SQLiteDatabase.OPEN_READONLY)){
            validate(db,mapSha);
            try(var rows=db.rawQuery("SELECT id,tags FROM ways WHERE max_lat>=? AND min_lat<=? AND max_lon>=? AND min_lon<=? ORDER BY id",new String[]{""+(minLat-dLat),""+(maxLat+dLat),""+(minLon-dLon),""+(maxLon+dLon)})){
                while(rows.moveToNext()){budget.check();long wayId=rows.getLong(0);var json=new JSONObject(rows.getString(1));var tags=new HashMap<String,String>();for(var keys=json.keys();keys.hasNext();){String key=keys.next();tags.put(key,json.getString(key));}ways++;if(!walkable(tags))continue;walkable++;
                    var points=new ArrayList<Geo>();var ids=new ArrayList<Long>();try(var nodes=db.rawQuery("SELECT n.id,n.lat,n.lon FROM way_nodes w JOIN nodes n ON n.id=w.node_id WHERE w.way_id=? ORDER BY w.seq",new String[]{""+wayId})){while(nodes.moveToNext()){budget.check();if(points.size()>=120000)throw new Failure(Reason.MEMORY_LIMIT,-1,"Way geometry limit");ids.add(nodes.getLong(0));points.add(new Geo(nodes.getDouble(1),nodes.getDouble(2)));}}
                    int layer;try{layer=Integer.parseInt(tags.getOrDefault("layer","0"));}catch(NumberFormatException invalid){throw new IOException("Invalid OSM layer");}builder.add(new Road(points,tags,layer,ids,wayId));
                }
            }
        }return new MapsforgeRoadReader.Extracted(builder.build(),List.of(),0,ways,walkable,true);
    }
    private RoadTopologyStore(){}
}
