package de.dennisguse.opentracks.p0.routes.planner;

import android.database.sqlite.*;
import org.mapsforge.map.reader.MapFile;
import org.mapsforge.core.model.*;
import java.io.*;
import java.security.*;
import java.util.*;
import java.util.function.BiConsumer;
import de.dennisguse.opentracks.p0.routes.planner.RoadGraph.*;

/** Worker only. Checkpoint + batch rows commit together. Incomplete indexes never answer searches. */
public final class PersistentPlaceIndex implements AutoCloseable {
    public static final int VERSION=3;
    private static final java.util.concurrent.locks.ReentrantLock BUILD_LOCK=new java.util.concurrent.locks.ReentrantLock();
    private final SQLiteDatabase db;
    private final boolean wasReady;
    public static String sha256(File file)throws Exception{
        var hash=MessageDigest.getInstance("SHA-256");try(var in=new FileInputStream(file)){byte[] b=new byte[65536];int n;while((n=in.read(b))>=0){if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();hash.update(b,0,n);}}var result=new StringBuilder();for(byte b:hash.digest())result.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return result.toString();
    }
    public PersistentPlaceIndex(File directory,String sha)throws IOException{
        if(!sha.matches("[0-9a-f]{64}"))throw new IOException("Invalid map SHA");if(!directory.isDirectory()&&!directory.mkdirs())throw new IOException("Index directory unavailable");
        File file=new File(directory,sha+"-v"+VERSION+".sqlite");SQLiteDatabase opened;
        try{opened=SQLiteDatabase.openOrCreateDatabase(file,null);try(var c=opened.rawQuery("PRAGMA quick_check",null)){if(!c.moveToFirst()||!"ok".equals(c.getString(0)))throw new SQLiteDatabaseCorruptException();}}
        catch(SQLiteException invalid){SQLiteDatabase.deleteDatabase(file);opened=SQLiteDatabase.openOrCreateDatabase(file,null);}
        db=opened;db.enableWriteAheadLogging();db.execSQL("CREATE TABLE IF NOT EXISTS meta (id INTEGER PRIMARY KEY CHECK(id=1), next_batch INTEGER NOT NULL, ready INTEGER NOT NULL)");
        db.execSQL("INSERT OR IGNORE INTO meta VALUES(1,0,0)");
        db.execSQL("CREATE TABLE IF NOT EXISTS places (name TEXT NOT NULL,norm TEXT NOT NULL,lat REAL NOT NULL,lon REAL NOT NULL,PRIMARY KEY(name,lat,lon)) WITHOUT ROWID");
        wasReady=ready();
    }
    public boolean cached(){return wasReady;}
    public boolean ready(){try(var c=db.rawQuery("SELECT ready FROM meta WHERE id=1",null)){return c.moveToFirst()&&c.getInt(0)==1;}}
    public int count(){try(var c=db.rawQuery("SELECT count(*) FROM places",null)){c.moveToFirst();return c.getInt(0);}}
    public void build(MapFile map,Budget budget,BiConsumer<Integer,Long> progress)throws Failure{build(map,null,budget,progress);}
    public void build(MapFile map,File source,Budget budget,BiConsumer<Integer,Long> progress)throws Failure{
        try{while(!BUILD_LOCK.tryLock(100,java.util.concurrent.TimeUnit.MILLISECONDS))budget.check();}catch(InterruptedException cancelled){Thread.currentThread().interrupt();throw new Failure(Reason.CANCELLED,-1,"Name index cancelled");}
        try{
            budget.check();MapFile english=null,chinese=null;
            try{if(source!=null){english=new MapFile(source,"en");chinese=new MapFile(source,"zh");}buildLanguages(map,english,chinese,budget,progress);}finally{if(english!=null)english.close();if(chinese!=null)chinese.close();}
        }finally{BUILD_LOCK.unlock();}
    }
    private void buildLanguages(MapFile map,MapFile english,MapFile chinese,Budget budget,BiConsumer<Integer,Long> progress)throws Failure{
        if(ready())return;db.execSQL("DROP INDEX IF EXISTS place_order");var info=map.getMapFileInfo();byte zoom=info.zoomLevelMax;var sub=map.getMapFileHeader().getSubFileParameter(zoom);
        if(sub==null||zoom<sub.baseZoomLevel||zoom-sub.baseZoomLevel>16)throw new Failure(Reason.MAP_FILE_INVALID,-1,"Invalid name-index subfile");
        int resume;try(var c=db.rawQuery("SELECT next_batch FROM meta WHERE id=1",null)){c.moveToFirst();resume=c.getInt(0);}
        int scale=1<<(zoom-sub.baseZoomLevel),batch=0;long done=0,total=sub.numberOfBlocks;
        try(var insert=db.compileStatement("INSERT OR IGNORE INTO places(name,norm,lat,lon) VALUES(?,?,?,?)")){
        for(long y=sub.boundaryTileTop;y<=sub.boundaryTileBottom;y+=8)for(long x=sub.boundaryTileLeft;x<=sub.boundaryTileRight;x+=8){
            budget.check();long ex=Math.min(x+7,sub.boundaryTileRight),ey=Math.min(y+7,sub.boundaryTileBottom);done+=(ex-x+1)*(ey-y+1);
            if(batch++<resume)continue;
            var data=map.readNamedItems(new Tile(Math.toIntExact(x*scale),Math.toIntExact(y*scale),zoom,256),new Tile(Math.toIntExact((ex+1)*scale-1),Math.toIntExact((ey+1)*scale-1),zoom,256));
            if(data==null)throw new Failure(Reason.MAP_FILE_INVALID,-1,"Unreadable named block");
            if(data.pois.size()+data.ways.size()>200000)throw new Failure(Reason.MEMORY_LIMIT,-1,"Named batch limit");
            db.beginTransaction();try{
                var named=new java.util.LinkedHashSet<>(MapsforgeRoadReader.namedPlaces(data));
                for(var localized:new MapFile[]{english,chinese})if(localized!=null){budget.check();var local=localized.readNamedItems(new Tile(Math.toIntExact(x*scale),Math.toIntExact(y*scale),zoom,256),new Tile(Math.toIntExact((ex+1)*scale-1),Math.toIntExact((ey+1)*scale-1),zoom,256));if(local==null)throw new Failure(Reason.MAP_FILE_INVALID,-1,"Unreadable localized named block");if(local.pois.size()+local.ways.size()>200000)throw new Failure(Reason.MEMORY_LIMIT,-1,"Localized batch limit");named.addAll(MapsforgeRoadReader.namedPlaces(local));}
                for(var place:named){budget.check();insert.bindString(1,place.name());insert.bindString(2,PlaceNames.normalize(place.name()));insert.bindDouble(3,place.position().latitude());insert.bindDouble(4,place.position().longitude());insert.execute();}
                db.execSQL("UPDATE meta SET next_batch=? WHERE id=1",new Object[]{batch});db.setTransactionSuccessful();
            }finally{db.endTransaction();}
            progress.accept((int)done,total);checkDiskLimit();
        }
        }
        budget.check();db.execSQL("CREATE INDEX IF NOT EXISTS place_order ON places(norm,lat,lon)");checkDiskLimit();budget.check();db.execSQL("UPDATE meta SET ready=1 WHERE id=1");
    }
    private void checkDiskLimit()throws Failure{long bytes=0;for(String suffix:new String[]{"","-wal","-shm"})bytes+=new File(db.getPath()+suffix).length();if(bytes>256L*1024*1024)throw new Failure(Reason.MEMORY_LIMIT,-1,"Name index disk limit");}
    public MapsforgeRoadReader.PoiSearch find(String query,BoundingBox viewport,Budget budget)throws Failure{
        if(!ready())throw new IllegalStateException("Incomplete index");String norm=PlaceNames.normalize(query);if(norm.isEmpty()||query.length()>128)throw new IllegalArgumentException("Invalid query");
        var args=new ArrayList<String>();args.add(norm);String scope="";if(viewport!=null){scope=" AND lat>=? AND lat<=? AND lon>=? AND lon<=?";args.add(""+viewport.minLatitude);args.add(""+viewport.maxLatitude);args.add(""+viewport.minLongitude);args.add(""+viewport.maxLongitude);}args.add(norm);
        var rows=new ArrayList<MapsforgeRoadReader.Place>();try(var cursor=db.rawQuery("SELECT name,lat,lon FROM places WHERE instr(norm,?)>0"+scope+" ORDER BY CASE WHEN norm=? THEN 0 ELSE 1 END,norm COLLATE BINARY,name COLLATE BINARY,lat,lon LIMIT 101",args.toArray(new String[0]))){while(cursor.moveToNext()){budget.check();rows.add(new MapsforgeRoadReader.Place(cursor.getString(0),new Geo(cursor.getDouble(1),cursor.getDouble(2))));}}
        boolean complete=rows.size()<=100;return new MapsforgeRoadReader.PoiSearch(rows.subList(0,Math.min(100,rows.size())),complete,0,0);
    }
    @Override public void close(){db.close();}
}
