"""JDK17+, run in repo root. Executes original Java methods with a failing final writer.
Harness replaces Android scheduling, Context/preferences, sensors and writer only.
"""
from pathlib import Path
from subprocess import check_output,run
import tempfile,sys
base = 'a7bc4187100eee35a39ed2fe792545ec3259871c'
prefix = 'src/main/java/de/dennisguse/opentracks/'
def source(sha, path):
    return check_output(['git','show',sha+':'+prefix+path+'.java'],text=True)
def method(src, name):
    pos=src.index(name)
    braces=0
    for i in range(src.index('{',pos),len(src)):
        braces+=(src[i]=='{')-(src[i]=='}')
        if braces==0:return src[pos:i+1]
    raise ValueError(name)

stub="""
import java.util.*;
class SharedPreferences {
    Map<String,Object> values=new HashMap<>();
    long getLong(String key,long fallback){return (Long)values.getOrDefault(key,fallback);}
    boolean getBoolean(String key,boolean fallback){return (Boolean)values.getOrDefault(key,fallback);}
    class Editor {
        Editor putLong(String k,long v){values.put(k,v);return this;}
        Editor putBoolean(String k,boolean v){values.put(k,v);return this;}
        Editor remove(String k){values.remove(k);return this;}
        boolean commit(){return true;}
    }
    Editor edit(){return new Editor();}
}
class Context {
    static final int MODE_PRIVATE=0;
    Map<String,SharedPreferences> prefs=new HashMap<>();
    SharedPreferences getSharedPreferences(String name,int mode){return prefs.computeIfAbsent(name,n->new SharedPreferences());}
}
class Track {record Id(long id){}}
@interface Nullable {}
@interface NonNull {}
class Log {static void w(String tag,String msg){}}
class Check extends Context {
    final String TAG="probe";
    record Status(Track.Id trackId){}
    final Status STATUS_DEFAULT=new Status(null);
    Status recordingStatus=new Status(new Track.Id(3));
    boolean p0GpsGuard=true,foregroundGpsPreview=false,fail;
    final List<Object> mapGpsOwners=List.of();
    final SessionStore store=new SessionStore(this);
    RecordingSession session=RecordingSession.recover(3,true);
    boolean isRecording(){return recordingStatus.trackId()!=null;}
    Status getRecordingStatus(){return recordingStatus;}
    void updateRecordingStatus(Status s){recordingStatus=s;}
    void stopUpdateRecordingData(){} void startSensors(){} void stopSensors(){}
    void stopIdleSensors(){} void reloadHistory(){} void emit(){}
    void command(boolean start,java.util.function.Consumer<Check> action){action.accept(this);}
    class Writer {
        void endCurrentTrack(){if(fail)throw new IllegalStateException("injected final write failure");}
        void setP0GpsSession(boolean b){}
    }
    final Writer trackRecordingManager=new Writer();
    boolean blocked(){
        return store.recover().trackId()!=null||TrackIdStorage.get(this)!=null;
    }
    void sample(String label){
        System.out.println(label+" phase="+session.phase()+" service="+isRecording()+" journal="+
            store.recover().phase()+" active="+(TrackIdStorage.get(this)!=null)+" exportProtected="+blocked());
    }
    public static void main(String[] args){
        Check app=new Check();
        TrackIdStorage.set(app,app.recordingStatus.trackId(),true);app.store.save(app.session);
        app.sample("initial");
        app.fail=true;
        try{app.finish();throw new AssertionError();}catch(IllegalStateException e){
            if(!e.getMessage().startsWith("injected"))throw e;
        }
        app.sample("failure");
        boolean old=Boolean.parseBoolean(args[0]);
        if(!app.blocked()||app.isRecording()==old||app.session.phase().name().equals("FINISHED")!=old)throw new AssertionError();
        app.fail=false;app.finish();app.sample("retry");
        if(app.blocked()!=old)throw new AssertionError();
    }
"""
for sha in (base,sys.argv[1] if len(sys.argv)>1 else "HEAD"):
    print(check_output(['git','rev-parse',sha],text=True).strip(),flush=True)
    service=source(sha,'services/TrackRecordingService')
    view=source(sha,'p0/recording/P0RecordingViewModel')
    java=stub+method(view,'public void finish()')+method(service,'public void endCurrentTrack()')
    if sha!=base:
        java+=method(service,'public void closeWorkout(')+method(service,'private void endCurrentTrack(boolean')
    java+='}\n'
    for path in ['services/TrackIdStorage','p0/data/SessionStore','p0/recording/RecordingSession']:
        java+='\n'.join(line for line in source(sha,path).splitlines() if not line.startswith(('package ','import '))).replace('public final class ','final class ').replace('public record ','record ')+'\n'
    with tempfile.TemporaryDirectory() as root:
        f=Path(root)/'Check.java'
        f.write_text(java)
        run(['java','-m','jdk.compiler/com.sun.tools.javac.Main','-d',root,str(f)],check=True)
        run(['java','-cp',root,'Check',str(sha==base).lower()],check=True)
