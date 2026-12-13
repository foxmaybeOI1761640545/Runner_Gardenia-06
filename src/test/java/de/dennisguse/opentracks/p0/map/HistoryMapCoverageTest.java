package de.dennisguse.opentracks.p0.map;
import java.io.File;
import java.util.List;
import org.junit.Test;
import org.mapsforge.map.reader.MapFile;
import de.dennisguse.opentracks.p0.app.RouteGeometry;
import static org.junit.Assert.*;
public class HistoryMapCoverageTest {
    private MapFile fixture(){return new MapFile(new File("src/androidTest/assets/p06/gardenia-synthetic.map"));}
    @Test public void realReadableVectorTilesCoverFixtureRoute(){var map=fixture();try{var c=new HistoryMapCoverage();c.add(new RouteGeometry.Point(1.3,103.8,true));c.add(new RouteGeometry.Point(1.30001,103.8,false));assertTrue(c.covers(map));}finally{map.close();}}
    @Test public void partialBoundingBoxIsRejectedBeforeSampling(){var map=fixture();try{var c=new HistoryMapCoverage();c.add(new RouteGeometry.Point(1.3,103.8,true));c.add(new RouteGeometry.Point(40,20,true));assertFalse(c.covers(map));}finally{map.close();}}
    @Test public void emptyRouteCannotChooseMap(){var map=fixture();try{assertFalse(new HistoryMapCoverage().covers(map));}finally{map.close();}}
    @Test public void dateLineAndPolesUseStandaloneForLocalFixture(){var map=fixture();try{for(var p:List.of(new RouteGeometry.Point(0,179.99,true),new RouteGeometry.Point(90,0,true))){var c=new HistoryMapCoverage();c.add(p);assertFalse(c.covers(map));}}finally{map.close();}}
    @Test public void fullRawEnvelopeSurvivesDisplayDownsampling(){var map=fixture();try{var c=new HistoryMapCoverage();for(int i=0;i<100000;i++)c.add(new RouteGeometry.Point(i==12345?40:1.3,103.8,false));assertFalse(c.covers(map));}finally{map.close();}}
    @Test public void nonNullEmptyTileIsNotCoverage(){var map=new MapFile(new File("src/androidTest/assets/p06/gardenia-synthetic.map")){
        @Override public org.mapsforge.map.datastore.MapReadResult readMapData(org.mapsforge.core.model.Tile tile){return new org.mapsforge.map.datastore.MapReadResult();}
    };try{var c=new HistoryMapCoverage();c.add(new RouteGeometry.Point(1.3,103.8,true));assertFalse(c.covers(map));}finally{map.close();}}
}
