package de.dennisguse.opentracks.p0.routes.planner;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.mapsforge.map.reader.MapFile;
import static org.junit.Assert.*;
import static de.dennisguse.opentracks.p0.routes.planner.RoadGraph.*;
public class P092PoiPersistenceTest {
 @Test public void realMapNamesPersistAcrossIndexReopenAndSearchScope()throws Exception{
  var app=InstrumentationRegistry.getInstrumentation().getTargetContext();var folder=Files.createTempDirectory(app.getCacheDir().toPath(),"p092-poi").toFile();var file=new File(folder,"real.map");
  try(var in=InstrumentationRegistry.getInstrumentation().getContext().getAssets().open("p061/real.map");var out=new FileOutputStream(file)){in.transferTo(out);}
  String sha=PersistentPlaceIndex.sha256(file);assertEquals("5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e",sha);
  var map=new MapFile(file);List<MapsforgeRoadReader.Place> first;
  try{
   try(var partial=new PersistentPlaceIndex(folder,sha)){
    try{partial.build(map,file,new Budget(new Limits(120000,240000,80000,20,300000,150)),(blocks,total)->Thread.currentThread().interrupt());fail("Cancellation must stop an incomplete index");}
    catch(Failure expected){assertEquals(Reason.CANCELLED,expected.reason);}finally{Thread.interrupted();}
    assertFalse(partial.ready());try{partial.find("东山县",null,new Budget(Limits.DEFAULT));fail("Partial rows must not answer searches");}catch(IllegalStateException expected){}
   }
   try(var database=android.database.sqlite.SQLiteDatabase.openDatabase(new File(folder,sha+"-v"+PersistentPlaceIndex.VERSION+".sqlite").getPath(),null,android.database.sqlite.SQLiteDatabase.OPEN_READONLY);var checkpoint=database.rawQuery("SELECT next_batch,ready FROM meta WHERE id=1",null)){
    assertTrue(checkpoint.moveToFirst());assertTrue("At least one batch must be atomically checkpointed",checkpoint.getInt(0)>0);assertEquals(0,checkpoint.getInt(1));
   }
   try(var index=new PersistentPlaceIndex(folder,sha)){assertFalse(index.ready());index.build(map,file,new Budget(new Limits(120000,240000,80000,20,300000,150)),(blocks,total)->{});first=index.find("东山县",null,new Budget(Limits.DEFAULT)).places();assertFalse(first.isEmpty());assertTrue(index.count()>100000);}
   try(var reopened=new PersistentPlaceIndex(folder,sha)){assertTrue(reopened.ready());assertTrue(reopened.cached());assertFalse(reopened.find("Shimukeng",null,new Budget(Limits.DEFAULT)).places().isEmpty());assertEquals(first,reopened.find(" 东 山 县 ",null,new Budget(Limits.DEFAULT)).places());var p=first.get(0).position();var scope=new org.mapsforge.core.model.BoundingBox(p.latitude()-.001,p.longitude()-.001,p.latitude()+.001,p.longitude()+.001);assertTrue(reopened.find("东山县",scope,new Budget(Limits.DEFAULT)).places().contains(first.get(0)));}
  }finally{map.close();try(var files=Files.walk(folder.toPath())){for(var p:files.sorted(Comparator.reverseOrder()).toList())Files.delete(p);}}
 }
 @Test public void corruptIndexIsRebuiltWithoutServingPartialRows()throws Exception{
  var app=InstrumentationRegistry.getInstrumentation().getTargetContext();var directory=Files.createTempDirectory(app.getCacheDir().toPath(),"p092-corrupt").toFile();String sha="a".repeat(64);File file=new File(directory,sha+"-v"+PersistentPlaceIndex.VERSION+".sqlite");Files.write(file.toPath(),"damaged database".getBytes(java.nio.charset.StandardCharsets.UTF_8));try(var index=new PersistentPlaceIndex(directory,sha)){assertFalse(index.ready());assertEquals(0,index.count());try{index.find("name",null,new Budget(Limits.DEFAULT));fail();}catch(IllegalStateException expected){}}finally{try(var files=Files.walk(directory.toPath())){for(var p:files.sorted(Comparator.reverseOrder()).toList())Files.delete(p);}}
 }
}
