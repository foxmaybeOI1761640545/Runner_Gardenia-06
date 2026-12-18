package de.dennisguse.opentracks.p0.routes.planner;
import java.io.*;import java.util.*;
import org.junit.Test;import static org.junit.Assert.*;
import org.mapsforge.map.reader.MapFile;
import org.mapsforge.core.model.Tile;
import org.mapsforge.core.util.MercatorProjection;
import static de.dennisguse.opentracks.p0.routes.planner.RoadGraph.*;
public class P092RealNamesTest {
 @Test public void originalMapContainsEnglishVariantsAndNamedWays()throws Exception{
  String path=System.getenv("RG_REAL_MAP");assertNotNull("Mandatory actual map",path);File file=new File(path);assertEquals(105834033,file.length());var zh=new MapFile(file,"zh");var en=new MapFile(file,"en");
  try{
   var reader=new MapsforgeRoadReader();var limits=new Limits(120000,240000,80000,20,90000,150);var chinese=reader.indexAll(zh,new Budget(limits));var english=reader.indexAll(en,new Budget(limits));var names=new HashSet<String>();for(var p:chinese.places())names.add(p.name());assertTrue(english.places().stream().filter(p->!names.contains(p.name())).count()>1000);assertTrue(english.places().stream().anyMatch(p->p.name().equals("Shimukeng")));
   byte zoom=zh.getMapFileInfo().zoomLevelMax;var tile=new Tile(MercatorProjection.longitudeToTileX(117.429,zoom),MercatorProjection.latitudeToTileY(23.701,zoom),zoom,256);var data=zh.readNamedItems(tile);assertNotNull(data);
   var way=data.ways.stream().filter(w->w.tags.stream().anyMatch(t->t.key.equals("name")&&!t.value.isBlank())).findFirst().orElseThrow();var name=way.tags.stream().filter(t->t.key.equals("name")).findFirst().orElseThrow().value;assertTrue(MapsforgeRoadReader.namedPlaces(data).stream().anyMatch(p->p.name().equals(name)));
  }finally{zh.close();en.close();}
 }
 @Test public void baseBlockQueryRetainsHighestDetailAndRestoresReaderCallback()throws Exception{
  String path=System.getenv("RG_REAL_MAP");assertNotNull(path);File file=new File(path);
  for(String language:new String[]{"", "zh", "en"}){
   var map=new MapFile(file,language);try{
    byte detail=map.getMapFileInfo().zoomLevelMax;var sub=map.getMapFileHeader().getSubFileParameter(detail);long scale=1L<<(detail-sub.baseZoomLevel);
    long x=MercatorProjection.longitudeToTileX(117.429,sub.baseZoomLevel),y=MercatorProjection.latitudeToTileY(23.701,sub.baseZoomLevel),ex=Math.min(x+7,sub.boundaryTileRight),ey=Math.min(y+7,sub.boundaryTileBottom);
    org.mapsforge.map.datastore.MapCallback previous=ignored->detail;map.setMapCallback(previous);
    boolean filter=MapFile.wayFilterEnabled;int distance=MapFile.wayFilterDistance;
    var legacy=map.readNamedItems(new Tile(Math.toIntExact(x*scale),Math.toIntExact(y*scale),detail,256),new Tile(Math.toIntExact((ex+1)*scale-1),Math.toIntExact((ey+1)*scale-1),detail,256));
    var optimized=MapsforgeRoadReader.readNameBlocks(map,x,y,ex,ey);
    assertTrue(legacy.ways.size()>0);assertTrue(legacy.pois.size()>0);assertEquals(legacy.ways.size(),optimized.ways.size());assertEquals(legacy.pois.size(),optimized.pois.size());assertEquals(new HashSet<>(MapsforgeRoadReader.namedPlaces(legacy)),new HashSet<>(MapsforgeRoadReader.namedPlaces(optimized)));
    assertSame(previous,map.getMapCallback());assertEquals(filter,MapFile.wayFilterEnabled);assertEquals(distance,MapFile.wayFilterDistance);
   }finally{map.close();}
  }
 }
}
