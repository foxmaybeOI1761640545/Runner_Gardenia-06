package de.dennisguse.opentracks.p0.routes.planner;

import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import de.dennisguse.opentracks.AbstractActivity;
import de.dennisguse.opentracks.BuildConfig;
import de.dennisguse.opentracks.p0.map.*;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.*;
import static de.dennisguse.opentracks.p0.routes.planner.RoadGraph.*;

/** Separate :routing_lab process has no MapView/renderer and owns its static filter settings. */
public final class RoutingLabActivity extends AbstractActivity {
    private LinearLayout panel;private TextView status;private EditText input;private Button run;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();private final Handler main=new Handler(Looper.getMainLooper());
    private Future<?> task;private boolean closed;private File exportFile,lastReport,capture;private List<RoutingExperiments.Row> rows=List.of();
    private final androidx.activity.result.ActivityResultLauncher<Intent> export=registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),result->{
        if(result.getResultCode()!=RESULT_OK||result.getData()==null||exportFile==null)return;var uri=result.getData().getData();var file=exportFile;
        worker.execute(()->{try(var out=getContentResolver().openOutputStream(uri);var in=new FileInputStream(file)){if(out==null)throw new IOException("Export unavailable");byte[] bytes=new byte[65536];int n;while((n=in.read(bytes))>=0)out.write(bytes,0,n);show("Export complete");}catch(Exception failure){show("Export failed: "+failure.getClass().getSimpleName());}});
    });
    @Override protected View createRootView(){var scroll=new ScrollView(this);panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(16,16,16,16);scroll.addView(panel);return scroll;}
    private Button button(String label,Runnable action){var button=new Button(this);button.setText(label);panel.addView(button);button.setOnClickListener(v->action.run());return button;}
    @Override protected void onCreate(Bundle state){super.onCreate(state);if(!BuildConfig.ROUTING_LAB){finish();return;}
        status=new TextView(this);status.setTextIsSelectable(true);panel.addView(status);status.setText("Offline Routing Lab · local only · isolated process");
        button("Map Data Diagnostics / Import map",()->new AlertDialog.Builder(this).setItems(new String[]{"Inspect selected map","Import using Map management"},(d,w)->{if(w==1)startActivity(new Intent(this,P06MapActivity.class));else inspect();}).show());
        button("Mapsforge Filter Experiments",()->message("Mapsforge 0.25.0: ON 20/50/100/250/500 metres, OFF. Predicate active only at query zoom > base zoom. Static settings are isolated in this process and restored in finally."));
        button("Road Graph Diagnostics",()->results("nodeCount","edgeCount","connectedComponentCount","largestComponentRatio","isolatedNodeCount","danglingEndpointCount"));
        button("Snap Candidate Experiments",()->results("snapCandidateK","snapDistance","candidates","routeStatus"));
        var label=new TextView(this);label.setText("Routing Experiment Runner: one lat,lon per line (S, vias, E). Default is a public Dongshan sample, not GPS.");panel.addView(label);
        input=new EditText(this);input.setMinLines(3);input.setText(state==null?"23.701,117.429\n23.705,117.432":state.getString("stops"));panel.addView(input);
        run=button("Run All Experiments (72)",this::run);button("Cancel",()->{if(task!=null)task.cancel(true);show("Cancellation requested; completed rows retained");});
        button("POI Search Diagnostics",()->{var query=new EditText(this);new AlertDialog.Builder(this).setTitle("Persistent full-map name search").setView(query).setPositiveButton("Search",(d,w)->search(query.getText().toString())).setNegativeButton(android.R.string.cancel,null).show();});
        button("Location Diagnostics",()->{var locator=new PlannerLocator(this);worker.execute(()->{String report="No recent planner diagnostics";try{report=new String(Files.readAllBytes(new File(getFilesDir(),"routing-lab/location-diagnostics.json").toPath()),StandardCharsets.UTF_8);}catch(Exception ignored){}String value="Permission: "+locator.permitted()+"\nPrecise: "+locator.precise()+"\nGPS_PROVIDER: "+locator.gpsAvailable()+"\n"+report;main.post(()->{if(!closed)message(value);});});});
        button("Capture Failed Route / Queue",this::captures);button("Experiment History",this::history);
        button("Export Reports JSON (coordinates omitted)",()->export("experiment-results.json"));button("Export Reports CSV (coordinates omitted)",()->export("experiment-results.csv"));
        button("Export selected failed case (precise location)",()->{if(capture==null){show("Select a captured failure first");return;}new AlertDialog.Builder(this).setMessage("Contains exact start, vias, destination and possible GPS position. Share only with people you trust.").setNegativeButton(android.R.string.cancel,null).setPositiveButton("Export precise coordinates",(d,w)->saveDocument(capture)).show();});
        inspect();
    }
    private void show(String text){main.post(()->{if(!closed)status.setText(text);});}
    private void message(String text){var view=new TextView(this);view.setText(text);view.setTextIsSelectable(true);var scroll=new ScrollView(this);scroll.addView(view);new AlertDialog.Builder(this).setView(scroll).setPositiveButton(android.R.string.ok,null).show();}
    private File selected()throws Exception{
        // Cross-process read only: repository.read() reclaims .pending imports using a process-local lock.
        // Read the published base index directly, never AtomicFile recovery or cleanup in the Lab.
        var bytes=new ByteArrayOutputStream();try(var in=new FileInputStream(new File(getFilesDir(),"offline-maps/index.json"))){byte[] block=new byte[4096];int n;while((n=in.read(block))>=0){if(bytes.size()+n>1024*1024)throw new IOException("Map index exceeds limit");bytes.write(block,0,n);}}
        var index=new JSONObject(bytes.toString(StandardCharsets.UTF_8.name()));String id=index.optString("selected","");boolean present=false;var maps=index.getJSONArray("maps");for(int i=0;i<maps.length();i++)if(id.equals(maps.getJSONObject(i).getString("id")))present=true;
        if(index.getInt("schema")!=1||!present||!id.matches("[0-9a-f-]{36}"))throw new IOException("Import/select the SAME map in this diagnostic app first");File file=new File(getFilesDir(),"offline-maps/"+id+".map");if(!file.isFile())throw new IOException("Selected map unavailable; retry after import completes");return file;
    }
    private void inspect(){worker.execute(()->{try{File path=selected();String sha=PersistentPlaceIndex.sha256(path);var map=new org.mapsforge.map.reader.MapFile(path);try{show("Map bytes="+path.length()+"\nSHA-256="+sha+"\nzoomMax="+map.getMapFileInfo().zoomLevelMax+"\ncoverage=BBOX_ONLY_POLYGON_UNVERIFIED\nMapsforge does not expose OSM node IDs. No polygon coverage assertion.");}finally{map.close();}}catch(Exception failure){show(failure.getMessage());}});}
    private void run(){
        if(task!=null&&!task.isDone())return;var stops=new ArrayList<Geo>();for(String line:input.getText().toString().split("\n")){var stop=PlannerDraft.coordinates(line);if(stop==null){show("Invalid lat,lon input");return;}stops.add(stop.point());}if(stops.size()<2||stops.size()>22){show("Use 2..22 ordered stops");return;}
        String capturedSha=null;Float accuracy=null;if(capture!=null)try{var value=new JSONObject(new String(Files.readAllBytes(capture.toPath()),StandardCharsets.UTF_8));capturedSha=value.getString("mapSha256");if(value.has("gps"))accuracy=(float)value.getJSONObject("gps").getDouble("accuracy");}catch(Exception invalid){show("Invalid capture");return;}
        final String expected=capturedSha;final Float gpsAccuracy=accuracy;run.setEnabled(false);
        task=worker.submit(()->{try{
            File path=selected();String sha=PersistentPlaceIndex.sha256(path);if(expected!=null&&!expected.equals(sha))throw new IOException("Captured map SHA differs; import the exact map");
            lastReport=new File(getFilesDir(),"routing-lab/history/"+System.currentTimeMillis());if(!lastReport.mkdirs())throw new IOException("Cannot create history");
            var privateStops=new JSONArray();for(var stop:stops)privateStops.put(new JSONObject().put("lat",stop.latitude()).put("lon",stop.longitude()));
            Files.write(new File(lastReport,"private-input.json").toPath(),new JSONObject().put("mapSha256",sha).put("containsPreciseLocation",true).put("stops",privateStops).toString().getBytes(StandardCharsets.UTF_8));var partial=new ArrayList<RoutingExperiments.Row>();
            rows=RoutingExperiments.run(path,stops,sha,BuildConfig.SOURCE_COMMIT,gpsAccuracy,row->{partial.add(row);try{RoutingExperiments.export(lastReport,partial);}catch(IOException failure){throw new java.io.UncheckedIOException(failure);}show(partial.size()+"/72 · "+row.values().get("routeStatus"));});
            RoutingExperiments.export(lastReport,rows);show("Completed "+rows.size()+"/72; data failures are recorded individually.");
        }catch(Exception failure){show("Lab failure: "+failure.getMessage());}finally{main.post(()->{if(!closed)run.setEnabled(true);});}});
    }
    private void results(String...keys){var text=new StringBuilder();for(var row:rows){for(String key:keys)text.append(key).append('=').append(row.values().get(key)).append(' ');text.append('\n');}message(text.length()==0?"Run experiments first":text.toString());}
    private void captures(){File folder=new File(getFilesDir(),"routing-lab/captures");File[] files=folder.listFiles((d,n)->n.endsWith(".json"));if(files==null||files.length==0){message("No captured failures. Failed planner requests are stored locally automatically. Plan a route in this diagnostic app first.");return;}Arrays.sort(files,Comparator.comparingLong(File::lastModified).reversed());new AlertDialog.Builder(this).setTitle("Local failed routes").setItems(Arrays.stream(files).map(f->new Date(f.lastModified()).toString()).toArray(String[]::new),(d,w)->{try{capture=files[w];var json=new JSONObject(new String(Files.readAllBytes(capture.toPath()),StandardCharsets.UTF_8));var stops=json.getJSONArray("stops");var text=new StringBuilder();for(int i=0;i<stops.length();i++){var stop=stops.getJSONObject(i);text.append(stop.getDouble("lat")).append(',').append(stop.getDouble("lon")).append('\n');}input.setText(text.toString().strip());show("Captured case queued. Its map SHA must match.");}catch(Exception failure){show("Invalid capture");}}).show();}
    private void history(){File folder=new File(getFilesDir(),"routing-lab/history");File[] files=folder.listFiles(File::isDirectory);if(files==null||files.length==0){message("No experiment history");return;}Arrays.sort(files,Comparator.comparing(File::getName).reversed());new AlertDialog.Builder(this).setTitle("Experiment History").setItems(Arrays.stream(files).map(File::getName).toArray(String[]::new),(d,w)->{lastReport=files[w];try{message(new String(Files.readAllBytes(new File(lastReport,"experiment-results.json").toPath()),StandardCharsets.UTF_8));}catch(Exception failure){show("Incomplete history");}}).show();}
    private void search(String text){task=worker.submit(()->{org.mapsforge.map.reader.MapFile map=null;try{File file=selected();String sha=PersistentPlaceIndex.sha256(file);map=new org.mapsforge.map.reader.MapFile(file);try(var index=new PersistentPlaceIndex(new File(getFilesDir(),"place-index"),sha)){var budget=new Budget(new Limits(120000,240000,80000,20,180000,150));index.build(map,file,budget,(blocks,total)->show("Index "+blocks+"/"+total));var result=index.find(text,null,budget);show("SHA="+sha+"\nIndex v"+PersistentPlaceIndex.VERSION+" rows="+index.count()+" cached="+index.cached()+"\n"+result.places().stream().map(MapsforgeRoadReader.Place::name).toList());}}catch(Exception failure){show("POI: "+failure.getMessage());}finally{if(map!=null)map.close();}});}
    private void export(String name){if(lastReport==null){show("Run or select history first");return;}saveDocument(new File(lastReport,name));}
    private void saveDocument(File file){if(!file.isFile()){show("Report missing");return;}exportFile=file;export.launch(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType(file.getName().endsWith("csv")?"text/csv":"application/json").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,file.getName()));}
    @Override protected void onSaveInstanceState(Bundle out){out.putString("stops",input.getText().toString());super.onSaveInstanceState(out);}
    @Override protected void onDestroy(){closed=true;if(task!=null)task.cancel(true);worker.shutdownNow();main.removeCallbacksAndMessages(null);super.onDestroy();}
}
