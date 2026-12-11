package de.dennisguse.opentracks.p0;

import static org.junit.Assert.*;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.hamcrest.Matchers.allOf;

import android.app.Activity;
import android.os.SystemClock;
import androidx.preference.PreferenceFragmentCompat;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.rule.GrantPermissionRule;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Rule;
import org.junit.Test;
import de.dennisguse.opentracks.R;
import de.dennisguse.opentracks.TestUtil;
import de.dennisguse.opentracks.p0.app.*;

/** Regression: a returned settings category must consume Back before the task root. */
public class P08SettingsReturnLifecycleTest {
    @Rule public final GrantPermissionRule permissions=TestUtil.createScanPermissionRule();
    private void main(Runnable action){InstrumentationRegistry.getInstrumentation().runOnMainSync(action);}
    private void trace(P0SettingsActivity activity,String when){
        System.out.println("P08 SETTINGS BACK "+when+" lifecycle="+activity.getLifecycle().getCurrentState()+" focus="+activity.hasWindowFocus()+" stack="+activity.getSupportFragmentManager().getBackStackEntryCount()+" page="+activity.getSupportFragmentManager().findFragmentById(R.id.gardenia_settings_container));
        Object dispatcher=activity.getOnBackPressedDispatcher();
        for(var field:dispatcher.getClass().getDeclaredFields()){
            try{
                field.setAccessible(true);Object value=field.get(dispatcher);
                if(value instanceof Iterable<?> callbacks){
                    for(Object callback:callbacks)System.out.println("P08 SETTINGS CALLBACK "+field.getName()+" "+callback+" enabled="+(callback instanceof androidx.activity.OnBackPressedCallback back?back.isEnabled():"unknown"));
                }else System.out.println("P08 SETTINGS DISPATCHER "+field.getName()+"="+value);
            }catch(ReflectiveOperationException error){throw new AssertionError("Native Back diagnostics unavailable",error);}
        }
    }
    @Test public void repeatedChildReturnsAndRecreationKeepCategoryBackAheadOfTaskRoot(){
        try(var scenario=ActivityScenario.launch(P0SettingsActivity.class)){
            for(int round=0;round<3;round++){
                for(String category:new String[]{"devices","history"}){
                    AtomicReference<String> title=new AtomicReference<>();
                    scenario.onActivity(activity->{
                        activity.openCategory(category);
                        activity.getSupportFragmentManager().executePendingTransactions();
                        var page=(PreferenceFragmentCompat)activity.getSupportFragmentManager().findFragmentById(R.id.gardenia_settings_container);
                        title.set(page.findPreference(category.equals("devices")?"p05_manage_devices":"p05_manage_history").getTitle().toString());
                    });
                    scenario.recreate();
                    onView(allOf(withText(title.get()),isDescendantOfA(isAssignableFrom(RecyclerView.class)))).perform(click());
                    Class<? extends Activity> destination=category.equals("devices")?P0SensorsActivity.class:P0HistoryActivity.class;
                    AtomicReference<Activity> child=new AtomicReference<>();
                    long deadline=SystemClock.uptimeMillis()+10000;
                    do{
                        main(()->{for(Activity activity:ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED))if(destination.isInstance(activity)&&activity.hasWindowFocus())child.set(activity);});
                        if(child.get()==null)SystemClock.sleep(50);
                    }while(child.get()==null&&SystemClock.uptimeMillis()<deadline);
                    assertNotNull("Actual child destination: "+category,child.get());
                    main(()->child.get().finish());
                    InstrumentationRegistry.getInstrumentation().waitForIdleSync();
                    scenario.onActivity(activity->{
                        trace(activity,"before category="+category);
                        assertEquals("Retained category stack before Back",1,activity.getSupportFragmentManager().getBackStackEntryCount());
                        activity.getOnBackPressedDispatcher().onBackPressed();
                        trace(activity,"after");
                        assertTrue("Category Back must return to settings hub",activity.getSupportFragmentManager().findFragmentById(R.id.gardenia_settings_container) instanceof P05SettingsHubFragment);
                        assertEquals(0,activity.getSupportFragmentManager().getBackStackEntryCount());
                    });
                }
            }
        }
    }
}
