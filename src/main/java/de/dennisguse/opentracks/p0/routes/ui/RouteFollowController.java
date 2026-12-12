package de.dennisguse.opentracks.p0.routes.ui;

import android.app.*;
import android.content.*;
import android.os.*;
import android.util.AtomicFile;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import de.dennisguse.opentracks.data.models.Position;
import de.dennisguse.opentracks.p0.routes.*;
import de.dennisguse.opentracks.p0.routes.follow.*;
import de.dennisguse.opentracks.services.TrackRecordingService;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;

/** Application-wide foreground consumer of EXISTING service data. Owns no GPS request or workout command. */
public final class RouteFollowController implements Application.ActivityLifecycleCallbacks {
    public enum Phase { NONE, SELECTED, FOLLOWING, PAUSED, ENDED }
    public record State(Phase phase,UUID id,Route route,RouteMapGeometry geometry,RouteMatcher.Result progress,
                        Position position,boolean loading,boolean restored,String error) {}
    private static RouteFollowController instance;
    public static RouteFollowController get(Context context){
        if(Looper.myLooper()!=Looper.getMainLooper())throw new IllegalStateException("Route follow UI access belongs on the main thread");
        if(instance==null)instance=new RouteFollowController((Application)context.getApplicationContext());return instance;
    }
    private final Application app;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Set<Activity> started=Collections.newSetFromMap(new IdentityHashMap<>());
    // UI readers of an already-running service; these are NOT sensor/GPS owners.
    private final Set<Object> previewReaders=Collections.newSetFromMap(new IdentityHashMap<>());
    private final MutableLiveData<Position> preview=new MutableLiveData<>(null);
    private final MutableLiveData<State> state=new MutableLiveData<>(new State(Phase.NONE,null,null,null,null,null,false,false,null));
    private RouteMatcher engine;
    private TrackRecordingService service;
    private boolean bound,matching;
    private long generation;
    private Instant lastPositionTime;
    private final Runnable configurationTimeout=this::reconcile;
    private final Runnable poll=new Runnable(){@Override public void run(){tick();if(wanted())main.postDelayed(this,1000);}};
    private final ServiceConnection connection=new ServiceConnection(){
        @Override public void onServiceConnected(ComponentName name,IBinder binder){if(!wanted()){release();return;}service=((TrackRecordingService.Binder)binder).getService();}
        @Override public void onServiceDisconnected(ComponentName name){service=null;}
        @Override public void onBindingDied(ComponentName name){release();}
        @Override public void onNullBinding(ComponentName name){release();}
    };
    private RouteFollowController(Application application){app=application;app.registerActivityLifecycleCallbacks(this);restore();}
    public LiveData<State> state(){return state;}
    public LiveData<Position> preview(){return preview;}
    public void attachPreviewReader(Object reader){previewReaders.add(Objects.requireNonNull(reader));reconcile();}
    public void detachPreviewReader(Object reader){previewReaders.remove(reader);reconcile();}
    public State snapshot(){return state.getValue();}
    private AtomicFile storage(){return new AtomicFile(new File(app.getFilesDir(),"route-follow/state.json"));}
    private RouteRepository repository(){return new RouteRepository(new File(app.getFilesDir(),"route-library"));}
    private void emit(State value){state.setValue(value);}
    private State changed(Phase phase,boolean restored,String error){State s=snapshot();return new State(phase,s.id(),s.route(),s.geometry(),s.progress(),s.position(),s.loading(),restored,error);}
    private void restore(){long token=generation;worker.execute(()->{
        UUID id=null;Phase phase=Phase.NONE;String error=null;boolean resumed=false;
        try(var input=storage().openRead();var bytes=new ByteArrayOutputStream()){
            byte[] buffer=new byte[1024];int n;while((n=input.read(buffer))!=-1){if(bytes.size()+n>16384)throw new IOException("Follow state exceeds limit");bytes.write(buffer,0,n);}
            var json=new org.json.JSONObject(bytes.toString(StandardCharsets.UTF_8.name()));if(json.getInt("schema")!=1)throw new IOException("Unsupported follow-state version");phase=Phase.valueOf(json.getString("phase"));if(phase!=Phase.NONE)id=UUID.fromString(json.getString("route"));if(phase==Phase.FOLLOWING){phase=Phase.PAUSED;resumed=true;}
        }catch(FileNotFoundException absent){/* New installs/upgrades have no selected route. */}catch(Exception invalid){error="Follow state unavailable: "+invalid.getMessage();phase=Phase.NONE;id=null;}
        var selected=id;var next=phase;var restored=resumed;var problem=error;main.post(()->{if(token!=generation)return;if(selected==null){emit(new State(Phase.NONE,null,null,null,null,null,false,false,problem));return;}load(selected,next,restored);});
    });}
    private void persist(){State current=snapshot();long token=generation;worker.execute(()->{
        AtomicFile file=storage();FileOutputStream output=null;
        try{File directory=new File(app.getFilesDir(),"route-follow");if(!directory.isDirectory()&&!directory.mkdirs())throw new IOException("Cannot create follow-state directory");
            var json=new org.json.JSONObject().put("schema",1).put("phase",current.phase().name());if(current.id()!=null)json.put("route",current.id().toString());output=file.startWrite();output.write(json.toString().getBytes(StandardCharsets.UTF_8));file.finishWrite(output);
        }catch(Exception failure){if(output!=null)file.failWrite(output);main.post(()->{State s=snapshot();if(token==generation&&s.id()!=null&&s.id().equals(current.id()))emit(changed(s.phase(),s.restored(),"Follow state could not be saved: "+failure.getMessage()));});}
    });}
    public void select(UUID id){load(Objects.requireNonNull(id),Phase.SELECTED,false);}
    public void start(UUID id){
        State s=snapshot();if(id.equals(s.id())&&s.route()!=null&&engine!=null&&!s.loading()){
            if(!engine.followable()){emit(changed(Phase.SELECTED,false,"Route has no unambiguous nonzero segment to follow"));return;}
            if(s.phase()==Phase.ENDED){RouteMatcher current=engine;worker.execute(current::reset);}
            ++generation;lastPositionTime=null;
            if(s.phase()==Phase.ENDED){var old=s.progress();var empty=old==null?null:new RouteMatcher.Result(RouteMatcher.Status.WAITING_FIX,old.totalMeters(),null,null,null,null);emit(new State(Phase.FOLLOWING,s.id(),s.route(),s.geometry(),empty,null,false,false,null));}
            else emit(changed(Phase.FOLLOWING,false,null));persist();reconcile();
        }else load(id,Phase.FOLLOWING,false);
    }
    public void pause(){if(snapshot().phase()!=Phase.FOLLOWING)return;++generation;emit(changed(Phase.PAUSED,false,null));persist();reconcile();}
    public void end(){if(snapshot().id()==null)return;++generation;emit(changed(Phase.ENDED,false,null));persist();reconcile();}
    public void clear(){++generation;engine=null;lastPositionTime=null;emit(new State(Phase.NONE,null,null,null,null,null,false,false,null));persist();reconcile();}
    public void endForDeletion(UUID id){if(id.equals(snapshot().id()))clear();}
    public void updateAlias(UUID id,String name){State s=snapshot();if(id.equals(s.id())&&s.route()!=null&&!name.equals(s.route().displayName()))emit(new State(s.phase(),s.id(),s.route().renamed(name),s.geometry(),s.progress(),s.position(),s.loading(),s.restored(),s.error()));}
    private void load(UUID id,Phase phase,boolean restored){
        long token=++generation;release();main.removeCallbacks(poll);engine=null;lastPositionTime=null;emit(new State(phase,id,null,null,null,null,true,restored,null));
        worker.execute(()->{
            Route route=null;RouteMapGeometry geometry=null;RouteMatcher matcher=null;String error=null;
            try{route=repository().get(id);if(route==null)throw new IOException("Selected route has been deleted");geometry=new RouteMapGeometry(route);matcher=new RouteMatcher(route);}
            catch(Exception failure){error=failure.getClass().getSimpleName()+": "+failure.getMessage();}
            var data=route;var shape=geometry;var math=matcher;var problem=error;
            main.post(()->{if(token!=generation)return;if(data==null||math==null){engine=null;emit(new State(Phase.NONE,null,null,null,null,null,false,false,problem));persist();reconcile();return;}
                engine=math;Phase actual=phase==Phase.FOLLOWING&&!math.followable()?Phase.SELECTED:phase;String message=phase==Phase.FOLLOWING&&!math.followable()?"Route has no unambiguous nonzero segment to follow":problem;
                emit(new State(actual,id,data,shape,math.result(),null,false,restored,message));persist();reconcile();
            });
        });
    }
    private boolean followingWanted(){State s=snapshot();return !started.isEmpty()&&s.phase()==Phase.FOLLOWING&&s.route()!=null&&!s.loading();}
    private boolean wanted(){return !started.isEmpty()&&(!previewReaders.isEmpty()||followingWanted());}
    private void reconcile(){main.removeCallbacks(poll);if(!wanted()){release();preview.setValue(null);return;}main.post(poll);}
    private void release(){service=null;if(bound){bound=false;try{app.unbindService(connection);}catch(IllegalArgumentException ignored){}}}
    private void tick(){
        if(!wanted())return;
        if(!bound){try{bound=app.bindService(new Intent(app,TrackRecordingService.class),connection,0);}catch(RuntimeException unavailable){bound=false;}}
        Position position=null;boolean fresh=false;
        try{if(service!=null){fresh=service.hasFreshGpsPreview();position=service.getGpsPreview();}}catch(RuntimeException unavailable){release();}
        long now=System.currentTimeMillis();
        if(position!=null&&position.time()!=null){long age=now-position.time().toEpochMilli();fresh&=age<=RouteMatcher.MAX_FIX_AGE_MILLIS&&age>=-RouteMatcher.MAX_FUTURE_MILLIS;}
        boolean usable=fresh&&position!=null&&position.hasValidLocation()&&position.time()!=null;
        preview.setValue(usable?position:null);
        if(!followingWanted())return;
        State s=snapshot();if(!usable){
            RouteMatcher.Result old=s.progress();var waiting=old==null?null:new RouteMatcher.Result(RouteMatcher.Status.WAITING_FIX,old.totalMeters(),old.completedMeters(),old.remainingMeters(),old.fraction(),null);
            emit(new State(s.phase(),s.id(),s.route(),s.geometry(),waiting,null,false,s.restored(),s.error()));return;
        }
        if(matching||position.time().equals(lastPositionTime))return;lastPositionTime=position.time();matching=true;long token=generation;RouteMatcher math=engine;Position fix=position;
        double accuracy=fix.hasHorizontalAccuracy()?fix.horizontalAccuracy().toM():Double.NaN;long wall=System.currentTimeMillis(),elapsed=SystemClock.elapsedRealtime();
        worker.execute(()->{
            RouteMatcher.Result result;try{result=math.update(new RouteMatcher.Fix(fix.latitude(),fix.longitude(),accuracy,fix.time().toEpochMilli(),elapsed),wall);}catch(RuntimeException invalid){result=math.unavailable(RouteMatcher.Status.INVALID_FIX);}
            var outcome=result;main.post(()->{matching=false;if(token!=generation||!followingWanted())return;State current=snapshot();emit(new State(current.phase(),current.id(),current.route(),current.geometry(),outcome,fix,false,current.restored(),current.error()));});
        });
    }
    @Override public void onActivityStarted(Activity activity){main.removeCallbacks(configurationTimeout);started.add(activity);reconcile();}
    @Override public void onActivityStopped(Activity activity){started.remove(activity);if(started.isEmpty()&&activity.isChangingConfigurations())main.postDelayed(configurationTimeout,500);else reconcile();}
    @Override public void onActivityResumed(Activity activity){reconcile();}
    @Override public void onActivityCreated(Activity activity,Bundle saved){}
    @Override public void onActivityPaused(Activity activity){}
    @Override public void onActivitySaveInstanceState(Activity activity,Bundle state){}
    @Override public void onActivityDestroyed(Activity activity){if(started.remove(activity))reconcile();}
}
