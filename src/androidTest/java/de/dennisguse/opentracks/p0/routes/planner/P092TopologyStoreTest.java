package de.dennisguse.opentracks.p0.routes.planner;
import org.junit.Test;import static org.junit.Assert.*;
import android.database.sqlite.SQLiteDatabase;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.*;import java.nio.file.*;import java.util.*;
import static de.dennisguse.opentracks.p0.routes.planner.RoadGraph.*;
/** Synthetic SQLite tests of identity and atomic replacement; not a real-PBF acceptance. */
public class P092TopologyStoreTest {
 @Test public void invalidReplacementKeepsPreviouslyVerifiedTopology()throws Exception{
  var app=InstrumentationRegistry.getInstrumentation().getTargetContext();var root=Files.createTempDirectory(app.getCacheDir().toPath(),"p092-topology").toFile();String sha="a".repeat(64);File source=new File(root,"source.db");
  try{
   try(var db=SQLiteDatabase.openOrCreateDatabase(source,null)){db.execSQL("CREATE TABLE metadata(schema_version INTEGER,map_sha256 TEXT,source_pbf_sha256 TEXT)");db.execSQL("INSERT INTO metadata VALUES(1,?,?)",new Object[]{sha,"b".repeat(64)});db.execSQL("CREATE TABLE nodes(id INTEGER PRIMARY KEY,lat REAL,lon REAL)");db.execSQL("CREATE TABLE ways(id INTEGER PRIMARY KEY,tags TEXT,min_lat REAL,max_lat REAL,min_lon REAL,max_lon REAL)");db.execSQL("CREATE TABLE way_nodes(way_id INTEGER REFERENCES ways(id),seq INTEGER,node_id INTEGER REFERENCES nodes(id))");db.execSQL("INSERT INTO nodes VALUES(1,0,0),(2,0,0.001),(3,0,0.002)");db.execSQL("INSERT INTO ways VALUES(1,'{\"highway\":\"footway\"}',0,0,0,0.001),(2,'{\"highway\":\"footway\",\"bridge\":\"yes\",\"layer\":\"1\"}',0,0,0.001,0.002)");db.execSQL("INSERT INTO way_nodes VALUES(1,0,1),(1,1,2),(2,0,2),(2,1,3)");}
   try(var in=new FileInputStream(source)){RoadTopologyStore.importFile(root,in,sha);}File selected=RoadTopologyStore.path(root,sha);assertTrue(selected.isFile());String before=PersistentPlaceIndex.sha256(selected);
   try{RoadTopologyStore.importFile(root,new ByteArrayInputStream("damaged".getBytes()),sha);fail();}catch(Exception expected){}
   assertEquals(selected,RoadTopologyStore.path(root,sha));assertEquals(before,PersistentPlaceIndex.sha256(selected));var graph=RoadTopologyStore.read(selected,sha,List.of(new Geo(0,0),new Geo(0,.002)),new Budget(Limits.DEFAULT)).graph();assertEquals(3,graph.nodes().size());assertTrue(graph.plan(List.of(new Geo(0,0),new Geo(0,.002)),new Budget(Limits.DEFAULT)).meters()>200);
  }finally{try(var paths=Files.walk(root.toPath())){for(var path:paths.sorted(Comparator.reverseOrder()).toList())Files.delete(path);}}
 }
}
