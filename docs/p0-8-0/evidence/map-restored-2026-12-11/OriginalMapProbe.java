import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import org.mapsforge.map.reader.MapFile;
import org.mapsforge.core.model.Tile;
import org.mapsforge.core.util.MercatorProjection;
public class OriginalMapProbe {
  static String sha(Path path)throws Exception {MessageDigest digest=MessageDigest.getInstance("SHA-256");try(var in=Files.newInputStream(path)){byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)digest.update(b,0,n);}return HexFormat.of().formatHex(digest.digest());}
  public static void main(String[] args)throws Exception {
    Path path=Path.of(args[0]);String expected="5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e";
    if(Files.size(path)!=105834033L||!sha(path).equals(expected))throw new AssertionError("Original map identity");
    System.out.println("MapFileAutoCloseable="+AutoCloseable.class.isAssignableFrom(MapFile.class));
    String[] names={"Guangzhou","Shenzhen","Zhangzhou","Dongshan"};double[][] points={{23.1291,113.2644},{22.5431,114.0579},{24.513,117.6471},{23.701,117.429}};
    for(int pass=0;pass<2;pass++) {MapFile file=new MapFile(path.toFile());try {
      if(file.getMapFileInfo().fileSize!=105834033L)throw new AssertionError("Header size");
      System.out.println("OPEN "+pass+" bounds="+file.boundingBox()+" version="+file.getMapFileInfo().fileVersion);
      for(int i=0;i<points.length;i++) {byte z=16;Tile tile=new Tile(MercatorProjection.longitudeToTileX(points[i][1],z),MercatorProjection.latitudeToTileY(points[i][0],z),z,256);
        var data=file.readMapData(tile);if(!file.supportsTile(tile)||data==null||(data.ways.isEmpty()&&data.pois.isEmpty()))throw new AssertionError(names[i]);
        System.out.println("TILE "+names[i]+" ways="+data.ways.size()+" pois="+data.pois.size());
      }
    } finally {file.close();}}
    if(!sha(path).equals(expected))throw new AssertionError("Original source modified");
    System.out.println("ORIGINAL_READER_0250_OK bytes=105834033 sha256="+expected+"; JVM reader only, not Android rendering");
  }
}
