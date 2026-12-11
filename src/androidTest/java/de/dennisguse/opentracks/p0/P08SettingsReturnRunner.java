package de.dennisguse.opentracks.p0;

import android.app.Activity;
import android.os.Bundle;
import android.os.SystemClock;
import androidx.lifecycle.Lifecycle;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;
import de.dennisguse.opentracks.TestRunner;
import de.dennisguse.opentracks.p0.app.P0SettingsActivity;
import de.dennisguse.opentracks.p0.app.P0SensorsActivity;
import de.dennisguse.opentracks.p0.app.P0HistoryActivity;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.runner.Description;
import org.junit.runner.notification.RunListener;

/** Test-only synchronization for actual child-finish -> focused settings resume. */
public class P08SettingsReturnRunner extends TestRunner {
    private static volatile boolean settingsReturnTest;
    public static class SettingsReturnListener extends RunListener {
        @Override public void testStarted(Description description){
            settingsReturnTest=(description.getClassName().equals("de.dennisguse.opentracks.p0.P05SettingsHubTest")&&description.getMethodName().equals("sixCategoriesRestoreAndReturnToHubWithRealDeviceAndHistoryDestinations")) || description.getClassName().equals("de.dennisguse.opentracks.p0.P08SettingsReturnLifecycleTest");
        }
        @Override public void testFinished(Description description){settingsReturnTest=false;}
    }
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
