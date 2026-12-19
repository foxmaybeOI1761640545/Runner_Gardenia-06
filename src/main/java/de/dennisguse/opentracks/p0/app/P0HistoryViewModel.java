package de.dennisguse.opentracks.p0.app;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;
import android.net.Uri;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import de.dennisguse.opentracks.R;
import de.dennisguse.opentracks.data.models.Track;
import de.dennisguse.opentracks.p0.data.WorkoutRepository;
import de.dennisguse.opentracks.p0.data.WorkoutSummary;
import de.dennisguse.opentracks.p0.export.P0GpxFiles;

/** One history worker. Query generations never invalidate a confirmed operation or its result. */
public class P0HistoryViewModel extends AndroidViewModel {
    public record State(List<WorkoutSummary> rows,WorkoutSummary selected,boolean protectedWorkout,boolean loading,String error,boolean more) {}
    public record ExportResult(android.content.Intent share,String message) {}
    public record Selection(boolean active,List<Long> ids){public Selection{ids=List.copyOf(ids);}}
    public record Operation(boolean busy,int done,int total,boolean packing) {}
    private final MutableLiveData<ExportResult> exported=new MutableLiveData<>();
    private final MutableLiveData<String> operationError=new MutableLiveData<>();
    private final MutableLiveData<State> state=new MutableLiveData<>(new State(List.of(),null,false,true,null,false));
    private final MutableLiveData<Selection> selection=new MutableLiveData<>(new Selection(false,List.of()));
    private final MutableLiveData<Operation> operation=new MutableLiveData<>(new Operation(false,0,0,false));
    private final LinkedHashSet<Long> chosen=new LinkedHashSet<>();
    private final WorkoutRepository repository;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private final de.dennisguse.opentracks.chart.HeartRateChartHistory chartHistory=new de.dennisguse.opentracks.chart.HeartRateChartHistory();
    private final MutableLiveData<List<de.dennisguse.opentracks.chart.HeartRatePlot.Point>> chartPoints=new MutableLiveData<>(List.of());
    public LiveData<List<de.dennisguse.opentracks.chart.HeartRatePlot.Point>> chartPoints(){return chartPoints;}
    public record Visualization(List<RouteGeometry.Point> route, List<de.dennisguse.opentracks.chart.ChartPoint> speed,
                                boolean estimated, boolean loading, boolean failed, String mapName) {}
    private final MutableLiveData<Visualization> visualization=new MutableLiveData<>(emptyVisualization(false));
    private org.mapsforge.map.reader.MapFile pendingMap;
    private Visualization pendingOwner;
    public LiveData<Visualization> visualization(){return visualization;}
    private static Visualization emptyVisualization(boolean loading){return new Visualization(List.of(),List.of(),false,loading,false,null);}
    /** Exactly one Activity/renderer may own a verified file. Rotation reloads after destroying the old renderer. */
    public org.mapsforge.map.reader.MapFile takeMap(Visualization owner){
        if(owner!=pendingOwner)return null;
        var file=pendingMap;pendingMap=null;pendingOwner=null;return file;
    }
    private void discardPendingMap(){if(pendingMap!=null){pendingMap.close();pendingMap=null;pendingOwner=null;}}
    private void checkGeneration(int token){if(closed||generation!=token||Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException();}
    private Long selectedId;
    private int limit=50,operationToken;
    private volatile int generation;
    private volatile boolean closed;
    public P0HistoryViewModel(Application app){super(app);repository=new WorkoutRepository(app);}
    public LiveData<State> state(){return state;}
    public LiveData<ExportResult> exported(){return exported;}
    public LiveData<String> operationError(){return operationError;}
    public LiveData<Selection> selection(){return selection;}
    public LiveData<Operation> operation(){return operation;}
    public boolean busy(){return operation.getValue().busy();}
    public void consumeExport(){exported.setValue(null);}
    public Long selectedId(){return selectedId;}
    public void open(Long id){selectedId=id!=null&&id>0?id:null;if(selectedId!=null)exitSelection();refresh();}
    public void more(){limit=Math.addExact(limit,50);refresh();}
    public void restoreSelection(boolean active,long[] ids){chosen.clear();for(long id:ids)if(id>0)chosen.add(id);publishSelection(active);}
    public void manage(){publishSelection(true);}
    public void toggle(long id){if(busy())return;if(chosen.contains(id))chosen.remove(id);else chosen.add(id);publishSelection(true);}
    public void selectAllLoaded(){if(busy())return;for(var row:state.getValue().rows())chosen.add(row.track().id().id());publishSelection(true);}
    public void exitSelection(){chosen.clear();publishSelection(false);}
    private void publishSelection(boolean active){selection.setValue(new Selection(active,new ArrayList<>(chosen)));}
    public void refresh() {
        if(closed)return;
        int token=++generation,window=limit;Long id=selectedId;
        discardPendingMap();visualization.setValue(emptyVisualization(id!=null));chartPoints.setValue(List.of());
        State previous=state.getValue();
        var previousSelected=previous.selected()!=null&&java.util.Objects.equals(id,previous.selected().track().id().id())?previous.selected():null;
        state.setValue(new State(previous.rows(),previousSelected,previousSelected!=null&&previous.protectedWorkout(),true,null,previous.more()));
        worker.execute(()->{
            try {
                checkGeneration(token);
                List<WorkoutSummary> rows=id==null?repository.listNewest(window):List.of();
                WorkoutSummary selected=id==null?null:repository.find(new Track.Id(id));
                var points=selected==null?List.<de.dennisguse.opentracks.chart.HeartRatePlot.Point>of():chartHistory.load(getApplication(),selected.track().id()).points();
                boolean locked=selected!=null&&repository.isProtected(selected.track().id());
                String error=id!=null&&selected==null?getApplication().getString(R.string.p0_workout_missing):null;
                HistoryTrackData data=null;boolean failed=false;
                org.mapsforge.map.reader.MapFile map=null;String mapName=null;
                if(selected!=null){
                    try{data=HistoryVisualization.load(repository,selected.track().id(),()->checkGeneration(token));}
                    catch(java.util.concurrent.CancellationException cancelled){return;}
                    catch(RuntimeException unreadable){failed=true;}
                    if(data!=null&&!data.route().isEmpty()){
                        var mapRepository=new de.dennisguse.opentracks.p0.map.OfflineMapRepository(getApplication());
                        var coverage=data.coverage();
                        try{
                            var maps=mapRepository.read();
                            var match=de.dennisguse.opentracks.p0.map.HistoryMapSelector.select(maps.entries(),maps.current(),
                                new de.dennisguse.opentracks.p0.map.HistoryMapSelector.Source<de.dennisguse.opentracks.p0.map.OfflineMapRepository.Entry,org.mapsforge.map.reader.MapFile>(){
                                    public org.mapsforge.map.reader.MapFile open(de.dennisguse.opentracks.p0.map.OfflineMapRepository.Entry entry)throws java.io.IOException{return mapRepository.open(entry);}
                                    public boolean covers(org.mapsforge.map.reader.MapFile handle){checkGeneration(token);return coverage.covers(handle,()->closed||generation!=token);}
                                    public void close(org.mapsforge.map.reader.MapFile handle){handle.close();}
                                },()->closed||generation!=token);
                            if(match!=null){map=match.handle();mapName=match.entry().name();}
                        }catch(java.io.IOException|RuntimeException unavailable){/* Standalone geometry remains available. */}
                    }
                }
                var result=data==null?new Visualization(List.of(),List.of(),false,false,failed,null):new Visualization(data.route(),HistoryVisualization.chart(data,de.dennisguse.opentracks.settings.PreferencesUtils.getUnitSystem()),data.speeds().includesEstimates(),false,false,mapName);
                var opened=map;
                main.post(()->{
                    if(closed||token!=generation){if(opened!=null)opened.close();return;}
                    discardPendingMap();pendingMap=opened;pendingOwner=result;visualization.setValue(result);
                    chartPoints.setValue(points);state.setValue(new State(rows,selected,locked,false,error,id==null&&rows.size()==window));
                });
            }catch(RuntimeException failure){main.post(()->{if(!closed&&token==generation){visualization.setValue(emptyVisualization(false));state.setValue(new State(List.of(),null,false,false,getApplication().getString(R.string.p0_operation_failed),false));}});}
        });
    }
    private boolean begin(int total){if(closed||busy()||total==0)return false;operationError.setValue(null);operation.setValue(new Operation(true,0,total,false));operationToken++;return true;}
    private String reason(Throwable failure){return failure.getMessage()==null?getApplication().getString(R.string.p0_operation_failed):failure.getMessage();}
    private void validate(long id){
        if(Thread.currentThread().isInterrupted())throw new IllegalStateException(getApplication().getString(R.string.p05_interrupted));
        var key=new Track.Id(id);
        if(repository.find(key)==null)throw new IllegalStateException(getApplication().getString(R.string.p0_workout_missing));
        if(repository.isProtected(key))throw new IllegalStateException(getApplication().getString(R.string.p0_workout_protected));
    }
    public void deleteSelected(){if(selectedId!=null&&!state.getValue().loading())deleteSnapshot(List.of(selectedId));}
    public void deleteSnapshot(List<Long> selected){
        List<Long> ids=List.copyOf(selected);if(new HashSet<>(ids).size()!=ids.size())throw new IllegalArgumentException("Duplicate IDs");if(!begin(ids.size()))return;
        int token=operationToken;
        worker.execute(()->{
            List<Long> deleted=new ArrayList<>();Long current=null;String error=null;
            try{
                // A protected/missing member rejects the whole set before any deletion.
                for(long id:ids){current=id;validate(id);}
                for(long id:ids){
                    current=id;validate(id);repository.delete(new Track.Id(id));
                    if(repository.find(new Track.Id(id))!=null)throw new IllegalStateException(getApplication().getString(R.string.p05_delete_failed));
                    deleted.add(id);int done=deleted.size();main.post(()->{if(!closed&&token==operationToken)operation.setValue(new Operation(true,done,ids.size(),false));});
                }
            }catch(RuntimeException failure){error=getApplication().getString(R.string.p05_record_error,String.valueOf(current),reason(failure));}
            boolean failed=error!=null;String message=error==null?getApplication().getString(R.string.p05_deleted,deleted.size()):getApplication().getString(R.string.p05_delete_partial,deleted.size(),ids.size(),error);
            main.post(()->{if(!closed&&token==operationToken){chosen.removeAll(deleted);if(selectedId!=null&&deleted.contains(selectedId))selectedId=null;publishSelection(selection.getValue().active()&&!chosen.isEmpty());operation.setValue(new Operation(false,deleted.size(),ids.size(),false));refresh();if(failed)operationError.setValue(message);exported.setValue(new ExportResult(null,message));}});
        });
    }
    public record Retry(List<Long> ids, boolean zip, boolean save) {}
    private Retry retry;
    public Retry retry() { return retry; }
    private volatile boolean cancelling;
    private volatile Thread exportThread;
    private boolean exporting;
    public boolean exporting() { return exporting; }
    public synchronized void cancelExport() {
        if (!exporting) return;
        cancelling=true;
        if (exportThread!=null) exportThread.interrupt();
    }
    public String protection(long id) { return repository.protection(new Track.Id(id)); }
    public void exportSelected(Uri destination){if(selectedId!=null&&!state.getValue().loading()&&!state.getValue().protectedWorkout())exportSnapshot(List.of(selectedId),false,destination);}
    public void exportSnapshot(List<Long> selected,boolean zip,Uri destination){
        List<Long> ids=List.copyOf(selected);
        if (busy() || closed || ids.isEmpty()) return;
        if (!zip && destination!=null && ids.size()>1) throw new IllegalArgumentException("ZIP required for multiple records");
        retry=null; exporting=true; cancelling=false;
        if(!begin(ids.size()))return;
        int token=operationToken;
        worker.execute(()->{
            synchronized(this) { exportThread=Thread.currentThread(); if(cancelling) exportThread.interrupt(); }
            P0GpxFiles.Batch batch=null;boolean keep=false;android.content.Intent share=null;String message;int finished=0;
            try{
                P0GpxFiles files=new P0GpxFiles(getApplication());List<Track.Id> keys=ids.stream().map(Track.Id::new).toList();
                batch=files.prepareBatch(keys,zip,(done,total,packing)->main.post(()->{if(!closed&&token==operationToken)operation.setValue(new Operation(true,done,total,packing));}));
                if(destination==null){share=files.share(batch);keep=true;message=getApplication().getString(R.string.p05_share_ready,ids.size());}
                else {files.save(zip?batch.zip():batch.gpx().get(0),destination);message=getApplication().getString(R.string.p05_saved,ids.size());}
                finished=ids.size();
            }catch(java.io.InterruptedIOException failure){message=getApplication().getString(R.string.p05_interrupted);}
            catch(P0GpxFiles.BatchFailure failure){message=getApplication().getString(R.string.p05_record_error,failure.workoutId==null?"—":Long.toString(failure.workoutId),reason(failure));}
            catch(java.io.IOException|RuntimeException failure){message=destination==null?getApplication().getString(R.string.p0_export_failed):getApplication().getString(R.string.p05_document_failed);}
            finally{
                synchronized(this) { exportThread=null; Thread.interrupted(); }
                if(batch!=null&&(!keep||closed))batch.close();
            }
            if (finished==0) {
                de.dennisguse.opentracks.p0.gps.GpsDiagnostics.export = cancelling ? "cancelled" : batch == null ? "GPX/ZIP preparation failed" : destination == null ? "share failed" : "save failed";
                if (destination!=null && android.provider.DocumentsContract.isDocumentUri(getApplication(),destination)) {
                    // This URI came from ACTION_CREATE_DOCUMENT. Never delete source records or a reused file.
                    try { android.provider.DocumentsContract.deleteDocument(getApplication().getContentResolver(),destination); }
                    catch (Exception ignored) { message=getApplication().getString(R.string.p05_document_failed); }
                }
            }
            ExportResult result=new ExportResult(share,message);int done=finished;
            main.post(()->{if(!closed&&token==operationToken){exporting=false;retry=done==ids.size()?null:new Retry(ids,zip,destination!=null);operation.setValue(new Operation(false,done,ids.size(),false));if(done!=ids.size())operationError.setValue(result.message());exported.setValue(result);}});
        });
    }
    @Override protected void onCleared(){closed=true;generation++;operationToken++;discardPendingMap();worker.shutdownNow();super.onCleared();}
}
