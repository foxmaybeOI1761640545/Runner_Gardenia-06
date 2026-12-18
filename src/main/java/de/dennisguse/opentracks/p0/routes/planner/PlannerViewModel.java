package de.dennisguse.opentracks.p0.routes.planner;

import android.app.Application;
import de.dennisguse.opentracks.R;
import android.os.*;
import androidx.lifecycle.*;
import de.dennisguse.opentracks.p0.map.OfflineMapRepository;
import de.dennisguse.opentracks.p0.routes.*;
import de.dennisguse.opentracks.p0.routes.planner.RoadGraph.*;
import java.io.File;
import java.util.*;
import java.util.concurrent.*;
import org.mapsforge.core.model.BoundingBox;
import org.mapsforge.map.reader.MapFile;

/** Owns one cancellable calculation and serial repository writes across Activity recreation. */
public final class PlannerViewModel extends AndroidViewModel {
    public record State(PlannerDraft draft,String status,boolean busy,Plan plan,Route preview,UUID saved) {}
    public record Search(List<MapsforgeRoadReader.Place> places,String status,boolean busy,int indexedPlaces,int scannedBlocks,boolean cached){
        public Search(List<MapsforgeRoadReader.Place> places,String status,boolean busy){this(places,status,busy,0,0,false);}
        public Search{places=List.copyOf(places);}
    }
    private final SavedStateHandle handle;
    private final MutableLiveData<State> state=new MutableLiveData<>();
    private final MutableLiveData<Search> search=new MutableLiveData<>(new Search(List.of(),"",false));
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final ExecutorService searchWorker=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private Future<?> calculation,lookup;
    private long generation,searchGeneration;
    private volatile boolean cleared;private boolean saving;
    private List<List<Candidate>> snapCandidates=List.of();
    public List<List<Candidate>> snapCandidates(){return snapCandidates;}
    public record LocationState(PlannerLocation.Fix fix,PlannerLocation.Status status,boolean busy,long sequence) {}
    private final MutableLiveData<LocationState> location=new MutableLiveData<>(new LocationState(null,PlannerLocation.Status.LOCATION_UNAVAILABLE,false,0));
    private PlannerLocator locator;
    private long draftRevision,locationSequence,locationRequest,locationStartedNanos;
    public LiveData<LocationState> location(){return location;}
    public boolean locationPermitted(){return locator.permitted();}
    public boolean locationPrecise(){return locator.precise();}
    public boolean gpsAvailable(){return locator.gpsAvailable();}
    public boolean mapMoved(){return Boolean.TRUE.equals(handle.get("p092.mapMoved"));}
    public void mapMoved(boolean value){handle.set("p092.mapMoved",value);}
    public void requestLocation(boolean asStart){
        final long[] revision={draftRevision};final long request=++locationRequest;locationStartedNanos=SystemClock.elapsedRealtimeNanos();
        locator.request((fix,status)->{
            if(cleared||request!=locationRequest)return;
            var old=location.getValue();var retained=fix==null?old.fix():fix;
            boolean busy=status==PlannerLocation.Status.LOCATION_REQUESTING||(fix!=null&&(fix.cached()||fix.accuracy()>150||fix.approximate()));
            if(fix!=null){
                Bundle b=new Bundle();b.putDouble("lat",fix.point().latitude());b.putDouble("lon",fix.point().longitude());b.putFloat("accuracy",fix.accuracy());b.putString("provider",fix.provider());b.putLong("time",fix.timeMillis());b.putLong("elapsed",fix.elapsedNanos());b.putBoolean("approximate",fix.approximate());handle.set("p092.location",b);
                if(asStart&&revision[0]==draftRevision){
                    if(target()==0)target(1);
                    update(state.getValue().draft().replace(0,new PlannerDraft.Stop(fix.point(),text(R.string.p092_my_location))));
                    revision[0]=draftRevision;
                }
            }
            location.setValue(new LocationState(retained,status,busy,++locationSequence));
            try{var diagnostics=new org.json.JSONObject().put("permission",locator.permitted()).put("precise",locator.precise()).put("gpsProvider",locator.gpsAvailable()).put("status",status.name()).put("requestElapsedMillis",(SystemClock.elapsedRealtimeNanos()-locationStartedNanos)/1000000);
                if(retained!=null)diagnostics.put("fixTimeMillis",retained.timeMillis()).put("ageMillis",Math.max(0,(SystemClock.elapsedRealtimeNanos()-retained.elapsedNanos())/1000000)).put("accuracyMeters",retained.accuracy()).put("provider",retained.provider()).put("cached",retained.cached()).put("approximate",retained.approximate());
                String report=diagnostics.toString();worker.execute(()->{try{File folder=new File(getApplication().getFilesDir(),"routing-lab");if(folder.isDirectory()||folder.mkdirs()){var atomic=new android.util.AtomicFile(new File(folder,"location-diagnostics.json"));java.io.FileOutputStream output=null;try{output=atomic.startWrite();output.write(report.getBytes(java.nio.charset.StandardCharsets.UTF_8));atomic.finishWrite(output);}catch(Exception failure){if(output!=null)atomic.failWrite(output);}}}catch(Exception ignored){}});
            }catch(org.json.JSONException ignored){}

        });
    }
    public void cancelLocation(){locationRequest++;locator.cancel();var old=location.getValue();if(old.busy())location.setValue(new LocationState(old.fix(),PlannerLocation.Status.LOCATION_CANCELLED,false,++locationSequence));}
    public PlannerViewModel(Application app,SavedStateHandle handle){
        super(app);this.handle=handle;locator=new PlannerLocator(app);
        Bundle savedLocation=handle.get("p092.location");if(savedLocation!=null)try{
            var fix=new PlannerLocation.Fix(new Geo(savedLocation.getDouble("lat"),savedLocation.getDouble("lon")),savedLocation.getFloat("accuracy"),savedLocation.getString("provider"),savedLocation.getLong("time"),savedLocation.getLong("elapsed"),true,savedLocation.getBoolean("approximate"));
            location.setValue(new LocationState(fix,PlannerLocation.classify(fix,SystemClock.elapsedRealtimeNanos()),false,0));
        }catch(RuntimeException invalid){handle.remove("p092.location");}
        var rows=handle.<ArrayList<String>>get("p09.stops");PlannerDraft draft=PlannerDraft.empty();
        if(rows!=null)try{var vias=new ArrayList<PlannerDraft.Stop>();for(int i=2;i<rows.size();i++)vias.add(decode(rows.get(i)));draft=new PlannerDraft(decode(rows.get(0)),decode(rows.get(1)),vias);}catch(RuntimeException invalid){draft=PlannerDraft.empty();}
        state.setValue(new State(draft,text(R.string.p09_select_points),false,null,null,null));
    }
    private String text(int resource,Object... args){return getApplication().getString(resource,args);}
    private static String encode(PlannerDraft.Stop p){return p==null?"":p.point().latitude()+","+p.point().longitude()+"\n"+p.name();}
    private static PlannerDraft.Stop decode(String text){if(text.isEmpty())return null;String[] p=text.split("\n",2);var stop=PlannerDraft.coordinates(p[0]);if(stop==null)throw new IllegalArgumentException("Invalid saved stop");return new PlannerDraft.Stop(stop.point(),p.length>1?p[1]:"");}
    public LiveData<State> state(){return state;}
    public LiveData<Search> search(){return search;}
    public boolean saving(){return saving;}
    public int target(){Integer value=handle.get("p09.target");return value==null?0:value;}
    public void target(int target){handle.set("p09.target",target);}
    public boolean wholeMapSearch(){Boolean value=handle.get("p09.wholeMapSearch");return value==null||value;}
    public void wholeMapSearch(boolean value){handle.set("p09.wholeMapSearch",value);}
    public void clearSearch(){searchGeneration++;if(lookup!=null)lookup.cancel(true);search.setValue(new Search(List.of(),"",false));}
    public void update(PlannerDraft draft){
        if(saving)return;draftRevision++;snapCandidates=List.of();cancelCalculation();var rows=new ArrayList<String>();rows.add(encode(draft.start()));rows.add(encode(draft.end()));for(var p:draft.vias())rows.add(encode(p));handle.set("p09.stops",rows);
        state.setValue(new State(draft,text(R.string.p09_points_changed),false,null,null,null));
        if(draft.complete())calculate();
    }
    private record Opened(MapFile file,String key,File path){}
    private MapFile open()throws Exception{return openSelected().file();}
    private Opened openSelected()throws Exception{
        var repository=new OfflineMapRepository(getApplication());var maps=repository.read();
        if(maps.current()==null)throw new Failure(Reason.NO_MAP,-1,"No selected offline map. Import a map in Map management first.");
        MapFile f;try{f=repository.open(maps.current());}catch(java.io.IOException invalid){throw new Failure(Reason.CORRUPT_MAP,-1,"Offline map cannot be opened; reimport a verified map");}
        if(f.getMapFileInfo().fileSize!=maps.current().bytes()){f.close();throw new Failure(Reason.CORRUPT_MAP,-1,"Offline map file is truncated");}var path=new File(getApplication().getFilesDir(),"offline-maps/"+maps.current().id()+".map");return new Opened(f,maps.current().id()+":"+maps.current().bytes()+":"+path.lastModified(),path);
    }
    private void cancelCalculation(){generation++;if(calculation!=null){calculation.cancel(true);calculation=null;}}
    public void cancel(){cancelLocation();clearSearch();if(saving)return;cancelCalculation();var old=state.getValue();state.setValue(new State(old.draft(),text(R.string.p09_cancelled),false,null,null,null));}
    public void calculate(){
        if(saving)return;var draft=state.getValue().draft();if(!draft.complete()){state.setValue(new State(draft,text(R.string.p09_select_points),false,null,null,null));return;}
        cancelCalculation();long token=generation;state.setValue(new State(draft,text(R.string.p09_calculating),true,null,null,null));
        calculation=worker.submit(()->{
            MapFile file=null;List<List<Candidate>> candidates=List.of();
            try{
                var budget=new Budget(Limits.DEFAULT);var opened=openSelected();file=opened.file();var stops=draft.ordered().stream().map(PlannerDraft.Stop::point).toList();
                String sha=PersistentPlaceIndex.sha256(opened.path());File topology=RoadTopologyStore.path(getApplication().getFilesDir(),sha);
                MapsforgeRoadReader.inside(file,stops);
                var extracted=topology.isFile()?RoadTopologyStore.read(topology,sha,stops,budget):new MapsforgeRoadReader().read(file,stops,budget);
                var candidateRows=new ArrayList<List<Candidate>>();for(var stop:stops)candidateRows.add(extracted.graph().candidates(stop,3,budget));candidates=List.copyOf(candidateRows);
                var snapshot=candidates;main.post(()->{if(!cleared&&token==generation)snapCandidates=snapshot;});
                Plan plan;
                try { plan = extracted.graph().planWalking(stops, budget); }
                catch (Failure first) {
                    if (topology.isFile() || (first.reason != Reason.SNAP_CANDIDATES_DISCONNECTED
                            && first.reason != Reason.NO_LEGAL_PATH)) throw first;
                    // A detour may have been clipped. Keep the same absolute time and tile budgets.
                    try {
                        var wider = new MapsforgeRoadReader().read(file,stops,budget,3000);
                        plan = wider.graph().planWalking(stops, budget);
                    } catch (Failure wide) {
                        if (wide.reason == Reason.RESOURCE_LIMIT) throw first;
                        throw wide;
                    }
                }
                var resolved = plan;
                var preview=PlannerRoutes.create(draft,plan,text(R.string.p09_default_name),System.currentTimeMillis());
                String status=text(R.string.p09_road_ready,plan.meters(),plan.legs().size());
                if(!extracted.footTagsAvailable())status+="\n"+text(R.string.p09_access_hint);
                String ready=status;main.post(()->{if(!cleared&&token==generation)state.setValue(new State(draft,ready,false,resolved,preview,null));});
            }catch(Exception problem){
                try{var opened=openSelected();try{FailedRouteCapture.save(getApplication(),draft,PersistentPlaceIndex.sha256(opened.path()),problem,location.getValue().fix(),candidates);}finally{opened.file().close();}}catch(Exception captureFailure){/* Evidence failure must not hide the routing error. */}
                postFailure(token,draft,problem);
            }finally{if(file!=null)file.close();}
        });
    }
    private void postFailure(long token,PlannerDraft draft,Exception problem){
        String reason=PlannerMessages.failure(getApplication(),problem);
        main.post(()->{if(!cleared&&token==generation)state.setValue(new State(draft,reason,false,null,null,null));});
    }
    public void save(String name){
        var current=state.getValue();if(saving||current.busy()||current.plan()==null||name.strip().isEmpty())return;
        saving=true;state.setValue(new State(current.draft(),text(R.string.p09_saving),true,current.plan(),current.preview(),null));long token=generation;
        calculation=worker.submit(()->{
            try{
                var route=current.preview().renamed(name);new RouteRepository(new File(getApplication().getFilesDir(),"route-library")).add(List.of(route),false);
                main.post(()->{saving=false;if(!cleared&&token==generation)state.setValue(new State(current.draft(),text(R.string.p09_saved),false,current.plan(),route,route.id()));});
            }catch(Exception problem){main.post(()->{saving=false;if(!cleared&&token==generation)state.setValue(new State(current.draft(),text(R.string.p09_save_failed),false,current.plan(),current.preview(),null));});}
        });
    }
    public void search(String query,BoundingBox viewport){searchIndex(query,viewport);}
    public void searchAll(String query){searchIndex(query,null);}
    private void searchIndex(String query,BoundingBox viewport){
        searchGeneration++;long token=searchGeneration;if(lookup!=null)lookup.cancel(true);search.setValue(new Search(List.of(),text(R.string.p09_index_prepare),true));
        lookup=searchWorker.submit(()->{
            MapFile file=null;
            try{
                var opened=openSelected();file=opened.file();String sha=PersistentPlaceIndex.sha256(opened.path());
                var budget=new Budget(new Limits(120000,240000,80000,20,180000,150));
                try(var index=new PersistentPlaceIndex(new File(getApplication().getFilesDir(),"place-index"),sha)){
                    final long[] reportedPercent={-1};
                    index.build(file,opened.path(),budget,(blocks,total)->{long percent=blocks*100L/Math.max(1,total);if(percent==reportedPercent[0])return;reportedPercent[0]=percent;String progress=text(R.string.p09_index_progress,blocks*100L/Math.max(1,total));main.post(()->{if(!cleared&&token==searchGeneration)search.setValue(new Search(List.of(),progress,true,0,blocks,false));});});
                    var result=index.find(query,viewport,budget);int count=index.count();boolean cached=index.cached();int scanned=Math.toIntExact(file.getMapFileHeader().getSubFileParameter(file.getMapFileInfo().zoomLevelMax).numberOfBlocks);
                    String status=result.complete()?(result.places().isEmpty()?text(viewport==null?R.string.p09_no_map_poi:R.string.p09_no_area_poi):text(R.string.p09_choose_map_poi)):text(R.string.p09_first_pois);
                    main.post(()->{if(!cleared&&token==searchGeneration)search.setValue(new Search(result.places(),status,false,count,scanned,cached));});
                }
            }catch(Exception problem){main.post(()->{if(!cleared&&token==searchGeneration)search.setValue(new Search(List.of(),PlannerMessages.failure(getApplication(),problem),false));});}finally{if(file!=null)file.close();}
        });
    }
    @Override protected void onCleared(){cleared=true;locator.cancel();cancelCalculation();searchGeneration++;worker.shutdownNow();searchWorker.shutdownNow();main.removeCallbacksAndMessages(null);}
}
