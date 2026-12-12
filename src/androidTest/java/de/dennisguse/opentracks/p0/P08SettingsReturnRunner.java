package de.dennisguse.opentracks.p0;

import android.app.Activity;
import android.app.UiAutomation;
import android.provider.Settings;
import android.os.Bundle;
import android.os.SystemClock;
import android.content.res.Configuration;
import android.content.pm.ActivityInfo;
import android.view.Surface;
import android.view.WindowManager;
import androidx.lifecycle.Lifecycle;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;
import androidx.test.platform.app.InstrumentationRegistry;
import de.dennisguse.opentracks.TestRunner;
import de.dennisguse.opentracks.p0.app.P0SettingsActivity;
import de.dennisguse.opentracks.p0.app.P0SensorsActivity;
import de.dennisguse.opentracks.p0.app.P0HistoryActivity;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.runner.Description;
import org.junit.runner.notification.RunListener;

/** Test-only native return synchronization and per-case navigation display isolation. */
public class P08SettingsReturnRunner extends TestRunner {
    private static volatile boolean settingsReturnTest;
    private static volatile String navigationMethod;
    private record NavigationOrientation(Activity activity,int original){}
    private static final Map<Class<?>,NavigationOrientation> navigationOrientations=new HashMap<>();
    public static class SettingsReturnListener extends RunListener {
        private String rotation,accelerometer;
        @Override public void testStarted(Description description)throws Exception{
            settingsReturnTest=(description.getClassName().equals("de.dennisguse.opentracks.p0.P05SettingsHubTest")&&description.getMethodName().equals("sixCategoriesRestoreAndReturnToHubWithRealDeviceAndHistoryDestinations")) || description.getClassName().equals("de.dennisguse.opentracks.p0.P08SettingsReturnLifecycleTest");
            navigationMethod=description.getClassName().equals("de.dennisguse.opentracks.p0.P071NavigationTest")?description.getMethodName():null;
            if(description.getClassName().equals("de.dennisguse.opentracks.p0.P071NavigationTest")){
                rotation=SystemThemeTestUtils.shell("settings get system user_rotation");
                accelerometer=SystemThemeTestUtils.shell("settings get system accelerometer_rotation");
                SystemThemeTestUtils.shell("settings put system accelerometer_rotation 0");
                SystemThemeTestUtils.shell("settings put system user_rotation 0");
                long deadline=SystemClock.uptimeMillis()+10000;boolean ready;
                do{
                    AtomicReference<Boolean> portrait=new AtomicReference<>(false);
                    InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
                        var context=InstrumentationRegistry.getInstrumentation().getTargetContext();
                        portrait.set(context.getSystemService(WindowManager.class).getDefaultDisplay().getRotation()==Surface.ROTATION_0&&context.getResources().getConfiguration().orientation==Configuration.ORIENTATION_PORTRAIT);
                    });
                    ready=portrait.get();if(!ready)SystemClock.sleep(25);
                }while(!ready&&SystemClock.uptimeMillis()<deadline);
                if(!ready)throw new AssertionError("Native navigation display did not reach portrait baseline");
                System.out.println("P08 native navigation baseline portrait: "+description.getMethodName()+"; T14 still performs its original real rotation");
            }
        }
        @Override public void testFinished(Description description)throws Exception{
            try{
                if(navigationMethod!=null)InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
                    try{
                        for(var entry:new ArrayList<>(navigationOrientations.values()))if(!entry.activity().isDestroyed()&&!entry.activity().isFinishing())entry.activity().setRequestedOrientation(entry.original());
                    }finally{navigationOrientations.clear();}
                });
                if(rotation!=null){
                    restore("user_rotation",rotation);restore("accelerometer_rotation",accelerometer);
                    rotation=null;accelerometer=null;
                }
            }finally{settingsReturnTest=false;navigationMethod=null;}
        }
        private void restore(String key,String value)throws Exception{SystemThemeTestUtils.shell("settings "+(value.equals("null")?"delete system "+key:"put system "+key+" "+value));}
    }
    private void navigationViewport(Activity activity){
        // Ordinary navigation cases use a portrait fixture; T14 keeps its real OS rotation.
        if(navigationMethod==null||navigationMethod.equals("T14_actualRotationRetainsSelectedRoot"))return;
        if(!(activity instanceof de.dennisguse.opentracks.p0.app.P0Activity||activity instanceof P0HistoryActivity||activity instanceof P0SensorsActivity||activity instanceof P0SettingsActivity))return;
        var previous=navigationOrientations.get(activity.getClass());
        navigationOrientations.put(activity.getClass(),new NavigationOrientation(activity,previous==null?activity.getRequestedOrientation():previous.original()));
        if(activity.getRequestedOrientation()!=ActivityInfo.SCREEN_ORIENTATION_PORTRAIT)activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
    }
    private void traceRotation(String when,Activity activity){
        if(!"T16_recordingContinuesAcrossTabsAndRootBack".equals(navigationMethod))return;
        var context=getTargetContext();var resolver=context.getContentResolver();
        System.out.println("P08 T16 ROTATION "+when+" user="+Settings.System.getInt(resolver,"user_rotation",-1)+" auto="+Settings.System.getInt(resolver,"accelerometer_rotation",-1)+" display="+context.getSystemService(WindowManager.class).getDefaultDisplay().getRotation()+" context="+context.getResources().getConfiguration().orientation+(activity==null?"":" activity="+activity.getClass().getSimpleName()+" requested="+activity.getRequestedOrientation()+" actual="+activity.getResources().getConfiguration().orientation));
    }
    @Override public UiAutomation getUiAutomation(int flags){
        traceRotation("automation-before flags="+flags,null);
        UiAutomation result=super.getUiAutomation(flags);
        traceRotation("automation-after flags="+flags,null);return result;
    }
    @Override public void callActivityOnCreate(Activity activity,Bundle state){navigationViewport(activity);super.callActivityOnCreate(activity,state);traceRotation("created",activity);}
    @Override public void callActivityOnResume(Activity activity){navigationViewport(activity);super.callActivityOnResume(activity);traceRotation("resumed",activity);}
    @Override public void onCreate(Bundle arguments){
        String listeners=arguments.getString("listener","");
        arguments.putString("listener",(listeners.isEmpty()?"":listeners+",")+SettingsReturnListener.class.getName());
        super.onCreate(arguments);
    }
    private record ReturnState(Integer task,boolean ready,String observed){}
    private ReturnState inspect(Integer task){
        AtomicReference<ReturnState> result=new AtomicReference<>();
        runOnMainSync(()->{
            var activities=new ArrayList<Activity>();
            for(Stage stage:Stage.values())if(stage!=Stage.DESTROYED)activities.addAll(ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(stage));
            Integer target=task;
            if(target==null){
                for(Activity child:activities)if((child instanceof P0SensorsActivity||child instanceof P0HistoryActivity)&&child.isFinishing()){
                    for(Activity activity:activities)if(activity instanceof P0SettingsActivity settings&&!settings.isFinishing()&&!settings.isChangingConfigurations()&&settings.getTaskId()==child.getTaskId()&&settings.getSupportFragmentManager().getBackStackEntryCount()>0)target=settings.getTaskId();
                }
            }
            ReturnState state=new ReturnState(target,false,"No returning settings instance");
            if(target!=null)for(Activity activity:activities)if(activity instanceof P0SettingsActivity settings&&!settings.isFinishing()&&!settings.isChangingConfigurations()&&settings.getTaskId()==target){
                var lifecycle=settings.getLifecycle().getCurrentState();
                state=new ReturnState(target,lifecycle==Lifecycle.State.RESUMED&&settings.hasWindowFocus(),"lifecycle="+lifecycle+", focus="+settings.hasWindowFocus()+", stack="+settings.getSupportFragmentManager().getBackStackEntryCount());
            }
            result.set(state);
        });
        return result.get();
    }
    @Override public void waitForIdleSync(){
        super.waitForIdleSync();
        if(!settingsReturnTest)return;
        ReturnState state=inspect(null);
        if(state.task()==null||state.ready())return;
        System.out.println("P08 actual settings return waiting: "+state.observed());
        long deadline=SystemClock.uptimeMillis()+10000;
        while(!state.ready()&&SystemClock.uptimeMillis()<deadline){
            SystemClock.sleep(25);super.waitForIdleSync();state=inspect(state.task());
        }
        if(!state.ready())throw new AssertionError("Actual settings return did not resume with window focus: "+state.observed());
        System.out.println("P08 actual settings return ready: "+state.observed());
    }
}
