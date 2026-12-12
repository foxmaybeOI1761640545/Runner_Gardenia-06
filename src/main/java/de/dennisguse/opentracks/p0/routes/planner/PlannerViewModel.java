package de.dennisguse.opentracks.p0.routes.planner;

import android.app.Application;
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
    public record Search(List<MapsforgeRoadReader.Place> places,String status,boolean busy){public Search{places=List.copyOf(places);}}
    private final SavedStateHandle handle;
    private final MutableLiveData<State> state=new MutableLiveData<>();
    private final MutableLiveData<Search> search=new MutableLiveData<>(new Search(List.of(),"",false));
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final ExecutorService searchWorker=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private Future<?> calculation,lookup;
    private long generation,searchGeneration;
    private boolean cleared,saving;
    public PlannerViewModel(Application app,SavedStateHandle handle){
        super(app);this.handle=handle;var rows=handle.<ArrayList<String>>get("p09.stops");PlannerDraft draft=PlannerDraft.empty();
        if(rows!=null)try{var vias=new ArrayList<PlannerDraft.Stop>();for(int i=2;i<rows.size();i++)vias.add(decode(rows.get(i)));draft=new PlannerDraft(decode(rows.get(0)),decode(rows.get(1)),vias);}catch(RuntimeException invalid){draft=PlannerDraft.empty();}
        state.setValue(new State(draft,"Select start and destination",false,null,null,null));
    }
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
        if(saving)return;cancelCalculation();var rows=new ArrayList<String>();rows.add(encode(draft.start()));rows.add(encode(draft.end()));for(var p:draft.vias())rows.add(encode(p));handle.set("p09.stops",rows);
        state.setValue(new State(draft,"Points changed; route needs calculation",false,null,null,null));
        if(draft.complete())calculate();
    }
    private MapFile open()throws Exception{
        var repository=new OfflineMapRepository(getApplication());var maps=repository.read();
        if(maps.current()==null)throw new Failure(Reason.NO_MAP,-1,"No selected offline map. Import a map in Map management first.");
        MapFile f;try{f=repository.open(maps.current());}catch(java.io.IOException invalid){throw new Failure(Reason.CORRUPT_MAP,-1,"Offline map cannot be opened; reimport a verified map");}
        if(f.getMapFileInfo().fileSize!=maps.current().bytes()){f.close();throw new Failure(Reason.CORRUPT_MAP,-1,"Offline map file is truncated");}return f;
    }
    private void cancelCalculation(){generation++;if(calculation!=null){calculation.cancel(true);calculation=null;}}
    public void cancel(){clearSearch();if(saving)return;cancelCalculation();var old=state.getValue();state.setValue(new State(old.draft(),"Cancelled; selected points retained",false,null,null,null));}
    public void calculate(){
        if(saving)return;var draft=state.getValue().draft();if(!draft.complete()){state.setValue(new State(draft,"Select start and destination",false,null,null,null));return;}
        cancelCalculation();long token=generation;state.setValue(new State(draft,"Reading offline roads and calculating…",true,null,null,null));
        calculation=worker.submit(()->{
            MapFile file=null;
            try{
                var budget=new Budget(Limits.DEFAULT);file=open();var stops=draft.ordered().stream().map(PlannerDraft.Stop::point).toList();var extracted=new MapsforgeRoadReader().read(file,stops,budget);
                var plan=extracted.graph().plan(stops,budget);var preview=PlannerRoutes.create(draft,plan,"Offline route",System.currentTimeMillis());
                String status=String.format(Locale.ROOT,"Road route · %.0f m · %d road Ways · %d tiles",plan.meters(),extracted.roadWays(),extracted.tiles());
                if(!extracted.footTagsAvailable())status+="\nMap omits foot restrictions. Verify local access.";
                String ready=status;main.post(()->{if(!cleared&&token==generation)state.setValue(new State(draft,ready,false,plan,preview,null));});
            }catch(Exception problem){postFailure(token,draft,problem);}finally{if(file!=null)file.close();}
        });
    }
    private void postFailure(long token,PlannerDraft draft,Exception problem){
        String reason=problem instanceof Failure f?f.reason+": "+f.getMessage():"Offline route failed: "+problem.getClass().getSimpleName()+" · "+problem.getMessage();
        main.post(()->{if(!cleared&&token==generation)state.setValue(new State(draft,reason,false,null,null,null));});
    }
    public void save(String name){
        var current=state.getValue();if(saving||current.busy()||current.plan()==null||name.strip().isEmpty())return;
        saving=true;state.setValue(new State(current.draft(),"Saving in route library…",true,current.plan(),current.preview(),null));long token=generation;
        calculation=worker.submit(()->{
            try{
                var route=current.preview().renamed(name);new RouteRepository(new File(getApplication().getFilesDir(),"route-library")).add(List.of(route),false);
                main.post(()->{saving=false;if(!cleared&&token==generation)state.setValue(new State(current.draft(),"Saved in route library",false,current.plan(),route,route.id()));});
            }catch(Exception problem){main.post(()->{saving=false;if(!cleared&&token==generation)state.setValue(new State(current.draft(),"Save failed: "+problem.getMessage(),false,current.plan(),current.preview(),null));});}
        });
    }
    public void search(String text,BoundingBox viewport){
        searchGeneration++;long token=searchGeneration;if(lookup!=null)lookup.cancel(true);search.setValue(new Search(List.of(),"Searching offline POIs in displayed area…",true));
        lookup=searchWorker.submit(()->{
            MapFile file=null;
            try{file=open();var matches=new MapsforgeRoadReader().search(file,viewport,text,new Budget(Limits.DEFAULT));main.post(()->{if(!cleared&&token==searchGeneration)search.setValue(new Search(matches,matches.isEmpty()?"No matching offline POI in displayed area":"Choose an offline POI",false));});}
            catch(Exception problem){main.post(()->{if(!cleared&&token==searchGeneration)search.setValue(new Search(List.of(),problem.getMessage(),false));});}finally{if(file!=null)file.close();}
        });
    }
    public void searchAll(String text){
        searchGeneration++;long token=searchGeneration;if(lookup!=null)lookup.cancel(true);search.setValue(new Search(List.of(),"Searching the installed offline map…",true));
        lookup=searchWorker.submit(()->{
            MapFile file=null;
            try{
                file=open();var result=new MapsforgeRoadReader().searchAll(file,text,new Budget(new Limits(120000,240000,80000,20,45000,150)));
                String status=result.complete()?(result.places().isEmpty()?"No matching POI in installed offline map":"Choose an installed-map POI"):"Partial offline results · scanned "+result.blocks()+" / "+result.totalBlocks()+" blocks";
                main.post(()->{if(!cleared&&token==searchGeneration)search.setValue(new Search(result.places(),status,false));});
            }catch(Exception problem){main.post(()->{if(!cleared&&token==searchGeneration)search.setValue(new Search(List.of(),problem.getMessage(),false));});}finally{if(file!=null)file.close();}
        });
    }
    @Override protected void onCleared(){cleared=true;cancelCalculation();searchGeneration++;worker.shutdownNow();searchWorker.shutdownNow();main.removeCallbacksAndMessages(null);}
}
