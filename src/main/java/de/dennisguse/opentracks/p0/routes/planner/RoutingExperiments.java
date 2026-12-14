package de.dennisguse.opentracks.p0.routes.planner;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Consumer;
import org.mapsforge.map.reader.MapFile;
import static de.dennisguse.opentracks.p0.routes.planner.RoadGraph.*;

/** Run only in the isolated Lab process (or a dedicated JVM), never in the renderer process. */
public final class RoutingExperiments {
    public static final Object EXCLUSIVE=new Object();
    public record Filter(boolean enabled,int meters){public String label(){return enabled?"ON_"+meters:"OFF";}}
    public static final List<Filter> FILTERS=List.of(new Filter(true,20),new Filter(true,50),new Filter(true,100),new Filter(true,250),new Filter(true,500),new Filter(false,20));
    public static final List<Integer> RADII=List.of(1500,3000,5000),KS=List.of(1,3,5,10);
    public record Row(Map<String,Object> values){public Row{values=Collections.unmodifiableMap(new LinkedHashMap<>(values));}}
    public static String error(Throwable failure){
        if(failure instanceof org.mapsforge.map.reader.header.MapFileException)return "MAP_FILE_INVALID";
        if(failure instanceof OutOfMemoryError)return "MEMORY_LIMIT";
        if(failure instanceof Failure f)return switch(f.reason){
            case CORRUPT_MAP->"MAP_FILE_INVALID";case OUTSIDE_MAP->"MAP_COVERAGE_LIMIT";case NO_ROADS->"NO_WALKABLE_ROAD";case SNAP_FAILED->"SNAP_TOO_FAR";case DISCONNECTED->"GRAPH_DISCONNECTED";
            case RESOURCE_LIMIT->f.getMessage().contains("time limit")?"TIMEOUT":"MEMORY_LIMIT";default->f.reason.name();};
        return "INTERNAL_ERROR";
    }
    public static List<Row> run(File map,List<Geo> stops,String sha,String source,Float accuracy,Consumer<Row> progress)throws IOException{
        try{var digest=java.security.MessageDigest.getInstance("SHA-256");try(var input=new FileInputStream(map)){byte[] bytes=new byte[65536];int n;while((n=input.read(bytes))>=0){if(Thread.currentThread().isInterrupted())return List.of();digest.update(bytes,0,n);}}var actual=new StringBuilder();for(byte b:digest.digest())actual.append(String.format(java.util.Locale.ROOT,"%02x",b&255));if(!sha.equals(actual.toString()))throw new IOException("Map SHA differs before experiments");}catch(java.security.NoSuchAlgorithmException impossible){throw new IOException(impossible);}
        var results=new ArrayList<Row>();synchronized(EXCLUSIVE){boolean enabled=MapFile.wayFilterEnabled;int distance=MapFile.wayFilterDistance;
            try{for(var filter:FILTERS)for(int radius:RADII){
                if(Thread.currentThread().isInterrupted())return List.copyOf(results);
                MapsforgeRoadReader.Extracted extracted=null;Throwable readFailure=null;long start=System.nanoTime();boolean predicate=false;
                MapFile.wayFilterEnabled=filter.enabled;MapFile.wayFilterDistance=filter.meters;
                MapFile file=null;try{file=new MapFile(map);
                    byte zoom=(byte)Math.max(16,file.getMapFileInfo().zoomLevelMax);var sub=file.getMapFileHeader().getSubFileParameter(zoom);predicate=sub!=null&&zoom>sub.baseZoomLevel;
                    extracted=new MapsforgeRoadReader().read(file,stops,new Budget(new Limits(120000,240000,1024,20,30000,150)),radius);
                }catch(Exception|OutOfMemoryError failure){readFailure=failure;}finally{if(file!=null)file.close();}
                long readMillis=(System.nanoTime()-start)/1000000;
                for(int k:KS){
                    if(Thread.currentThread().isInterrupted())return List.copyOf(results);
                    var row=new LinkedHashMap<String,Object>();row.put("mapSha256",sha);row.put("inputCoordinatesFingerprint",fingerprint(stops));row.put("sourceCommit",source);row.put("filterConfiguration",filter.label());row.put("filterEnabled",filter.enabled);row.put("filterMeters",filter.enabled?filter.meters:null);row.put("filterPredicateActive",predicate);row.put("filterEffectiveStatus",predicate?(filter.enabled?"ACTIVE_PREDICATE":"DISABLED_CONTROL"):"NOT_TRIGGERED");row.put("queryRadius",radius);row.put("snapCandidateK",k);row.put("gpsAccuracy",accuracy);row.put("readTimeMs",readMillis);row.put("coverageEvidence","BBOX_ONLY_POLYGON_UNVERIFIED");
                    row.put("roadWaysCount",extracted==null?0:extracted.roadWays());row.put("walkableWaysCount",extracted==null?0:extracted.walkableWays());
                    row.put("nodeCount",0);row.put("edgeCount",0);row.put("connectedComponentCount",0);row.put("largestComponentRatio",0);row.put("isolatedNodeCount",0);row.put("danglingEndpointCount",0);row.put("snapDistance",List.of());row.put("routeDistance",null);
                    start=System.nanoTime();
                    try{
                        if(readFailure!=null){if(readFailure instanceof OutOfMemoryError)throw new Failure(Reason.MEMORY_LIMIT,-1,"Read memory limit");throw (Exception)readFailure;}
                        var graph=extracted.graph();var stats=graph.statistics();row.put("nodeCount",stats.nodes());row.put("edgeCount",stats.edges());row.put("connectedComponentCount",stats.components());row.put("largestComponentRatio",stats.largestRatio());row.put("isolatedNodeCount",stats.isolated());row.put("danglingEndpointCount",stats.dangling());
                        var budget=new Budget(new Limits(120000,240000,1024,20,30000,150));
                        var candidates=new ArrayList<Object>();for(var stop:stops){var choices=new ArrayList<Object>();for(var c:graph.candidates(stop,k,budget)){var m=new LinkedHashMap<String,Object>();m.put("segment",c.segment());m.put("wayId",c.wayId());m.put("osmIdAvailable",c.wayId()!=0);m.put("distance",c.meters());m.put("layer",c.layer());m.put("bridge",c.bridge());m.put("tunnel",c.tunnel());m.put("component",c.component());m.put("walkable",c.walkable());m.put("reason",c.decision());choices.add(m);}candidates.add(choices);}row.put("candidates",candidates);
                        var plan=graph.plan(stops,budget,k);row.put("snapDistance",plan.snaps().stream().map(Snap::meters).toList());row.put("routeStatus","SUCCESS");row.put("routeDistance",plan.meters());row.put("failureReason",null);
                    }catch(Exception|OutOfMemoryError failure){row.put("routeStatus",error(failure));row.put("failureReason",failure.getMessage());}
                    row.put("calculationTimeMs",(System.nanoTime()-start)/1000000);row.put("memoryUsage",Runtime.getRuntime().totalMemory()-Runtime.getRuntime().freeMemory());row.put("walkingRules","p09-preserved");
                    var value=new Row(row);results.add(value);progress.accept(value);
                }
            }}finally{MapFile.wayFilterEnabled=enabled;MapFile.wayFilterDistance=distance;}
        }return List.copyOf(results);
    }
    private static String fingerprint(List<Geo> stops)throws IOException{try{var hash=java.security.MessageDigest.getInstance("SHA-256");var text=new StringBuilder();for(var p:stops)text.append(p.latitude()).append(',').append(p.longitude()).append(';');var result=new StringBuilder();for(byte b:hash.digest(text.toString().getBytes(StandardCharsets.UTF_8)))result.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return result.toString();}catch(java.security.NoSuchAlgorithmException impossible){throw new IOException(impossible);}}
    public static String json(Object value){
        if(value==null)return "null";if(value instanceof Number||value instanceof Boolean)return value.toString();
        if(value instanceof Map<?,?> m){var parts=new ArrayList<String>();for(var e:m.entrySet())parts.add(json(e.getKey().toString())+":"+json(e.getValue()));return "{"+String.join(",",parts)+"}";}
        if(value instanceof Iterable<?> rows){var parts=new ArrayList<String>();for(var item:rows)parts.add(json(item));return "["+String.join(",",parts)+"]";}
        return "\""+value.toString().replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r").replace("\t","\\t")+"\"";
    }
    public static void export(File directory,List<Row> rows)throws IOException{
        if(!directory.isDirectory()&&!directory.mkdirs())throw new IOException("Report directory unavailable");
        write(new File(directory,"experiment-results.json"),json(rows.stream().map(Row::values).toList()));
        var columns=new LinkedHashSet<String>();for(var row:rows)columns.addAll(row.values.keySet());var csv=new StringBuilder(String.join(",",columns)+"\n");
        for(var row:rows){var values=new ArrayList<String>();for(String column:columns){Object v=row.values.get(column);String text=v instanceof Iterable<?>||v instanceof Map<?,?>?json(v):v==null?"":v.toString();values.add("\""+text.replace("\"","\"\"")+"\"");}csv.append(String.join(",",values)).append('\n');}write(new File(directory,"experiment-results.csv"),csv.toString());
    }
    private static void write(File file,String text)throws IOException{File temporary=new File(file.getPath()+".pending");try(var out=new FileOutputStream(temporary)){out.write(text.getBytes(StandardCharsets.UTF_8));out.getFD().sync();}java.nio.file.Files.move(temporary.toPath(),file.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING,java.nio.file.StandardCopyOption.ATOMIC_MOVE);}
    private RoutingExperiments(){}
}
